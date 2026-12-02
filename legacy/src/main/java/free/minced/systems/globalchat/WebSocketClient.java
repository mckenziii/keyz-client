package free.minced.systems.globalchat;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Collections;
import java.util.Locale;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * A small WebSocket client (RFC 6455, text messages) that runs on Java 8, so global chat works on every Minecraft
 * version (1.8 and 1.12 run on Java 8, which has no java.net.http). One daemon thread per connection reads; sending
 * is thread-safe. wss:// checks the server's certificate and host name like a browser.
 * <p>
 * Same as the stand-alone Global Chat mod's; keep them in step.
 */
public final class WebSocketClient {
    /** Called on the connection's own thread. */
    public interface Listener {
        void onOpen(WebSocketClient ws);

        void onText(WebSocketClient ws, String text);

        /** The server closed the connection (or answered our close). */
        void onClose(WebSocketClient ws, int code, String reason);

        /** Couldn't connect, or the connection broke. */
        void onError(WebSocketClient ws, Throwable error);
    }

    public static final int NORMAL_CLOSURE = 1000;
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int MAX_MESSAGE = 1 << 20;
    private static final String ACCEPT_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final URI uri;
    private final Listener listener;
    private final Object writeLock = new Object();
    private volatile Socket socket;
    private volatile OutputStream out;
    private volatile boolean closeSent;
    private volatile boolean finished;

    private WebSocketClient(URI uri, Listener listener) {
        this.uri = uri;
        this.listener = listener;
    }

    /** Starts connecting in the background; the listener hears onOpen, or onError if it can't connect. */
    public static WebSocketClient open(String url, String threadName, Listener listener) {
        final WebSocketClient ws = new WebSocketClient(URI.create(url), listener);
        Thread t = new Thread(new Runnable() {
            public void run() {
                ws.run();
            }
        }, threadName);
        t.setDaemon(true);
        t.start();
        return ws;
    }

    public void sendText(String text) {
        if (!this.closeSent) {
            try {
                this.sendFrame(0x1, text.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                this.fail(e);
            }
        }
    }

    /** Says goodbye; the connection ends when the server answers (or after 3 seconds). */
    public void sendClose(int code, String reason) {
        if (this.closeSent) {
            return;
        }
        this.closeSent = true;
        byte[] why = reason.getBytes(StandardCharsets.UTF_8);
        byte[] payload = new byte[2 + Math.min(why.length, 120)];
        payload[0] = (byte)(code >> 8);
        payload[1] = (byte)code;
        System.arraycopy(why, 0, payload, 2, payload.length - 2);
        try {
            this.sendFrame(0x8, payload);
            Socket s = this.socket;
            if (s != null) {
                s.setSoTimeout(3000);
            }
        } catch (IOException e) {
            this.closeSocket();
        }
    }

    // ---------------------------------------------------------------- connection thread

    private void run() {
        try {
            InputStream in = this.connect();
            this.listener.onOpen(this);
            this.readLoop(new DataInputStream(in));
        } catch (Throwable e) {
            this.fail(e);
        } finally {
            this.closeSocket();
        }
    }

    private InputStream connect() throws IOException {
        String scheme = this.uri.getScheme() == null ? "" : this.uri.getScheme().toLowerCase(Locale.ROOT);
        boolean secure = scheme.equals("wss") || scheme.equals("https");
        String host = this.uri.getHost();
        int port = this.uri.getPort() != -1 ? this.uri.getPort() : secure ? 443 : 80;
        Socket raw = new Socket();
        raw.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
        Socket s = raw;
        if (secure) {
            SSLSocket ssl = (SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(raw, host, port, true);
            SSLParameters params = ssl.getSSLParameters();
            params.setEndpointIdentificationAlgorithm("HTTPS"); // check the certificate is for this host
            params.setServerNames(Collections.singletonList(new SNIHostName(host)));
            ssl.setSSLParameters(params);
            ssl.setSoTimeout(CONNECT_TIMEOUT_MS);
            ssl.startHandshake();
            s = ssl;
        }
        this.socket = s;
        s.setSoTimeout(CONNECT_TIMEOUT_MS);
        s.setTcpNoDelay(true);
        this.out = s.getOutputStream();

        byte[] nonce = new byte[16];
        RANDOM.nextBytes(nonce);
        String key = Base64.getEncoder().encodeToString(nonce);
        String path = this.uri.getRawPath() == null || this.uri.getRawPath().isEmpty() ? "/" : this.uri.getRawPath();
        if (this.uri.getRawQuery() != null) {
            path = path + "?" + this.uri.getRawQuery();
        }
        boolean defaultPort = this.uri.getPort() == -1;
        String request = "GET " + path + " HTTP/1.1\r\n"
            + "Host: " + host + (defaultPort ? "" : ":" + port) + "\r\n"
            + "Upgrade: websocket\r\n"
            + "Connection: Upgrade\r\n"
            + "Sec-WebSocket-Key: " + key + "\r\n"
            + "Sec-WebSocket-Version: 13\r\n"
            + "User-Agent: KeYZ-Global-Chat\r\n\r\n";
        synchronized (this.writeLock) {
            this.out.write(request.getBytes(StandardCharsets.US_ASCII));
            this.out.flush();
        }

        InputStream in = new BufferedInputStream(s.getInputStream());
        String status = readLine(in);
        if (status == null || !status.matches("HTTP/1\\.[01] 101.*")) {
            throw new IOException("relay answered " + (status == null ? "nothing" : status));
        }
        String accept = null;
        String line;
        while ((line = readLine(in)) != null && !line.isEmpty()) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim().equalsIgnoreCase("Sec-WebSocket-Accept")) {
                accept = line.substring(colon + 1).trim();
            }
        }
        String expected;
        try {
            expected = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1")
                .digest((key + ACCEPT_GUID).getBytes(StandardCharsets.US_ASCII)));
        } catch (Exception e) {
            throw new IOException(e);
        }
        if (!expected.equals(accept)) {
            throw new IOException("relay's handshake didn't match");
        }
        s.setSoTimeout(0); // the chat can be quiet for a long time
        return in;
    }

    private void readLoop(DataInputStream in) throws IOException {
        ByteArrayOutputStream message = new ByteArrayOutputStream();
        int messageType = -1;
        while (true) {
            int b0 = in.read();
            if (b0 < 0) {
                throw new EOFException("connection lost");
            }
            int b1 = in.readUnsignedByte();
            boolean fin = (b0 & 0x80) != 0;
            int opcode = b0 & 0x0F;
            long length = b1 & 0x7F;
            if (length == 126) {
                length = in.readUnsignedShort();
            } else if (length == 127) {
                length = in.readLong();
            }
            if (length < 0 || length > MAX_MESSAGE) {
                throw new IOException("message too big");
            }
            byte[] mask = null;
            if ((b1 & 0x80) != 0) {
                mask = new byte[4];
                in.readFully(mask);
            }
            byte[] data = new byte[(int)length];
            in.readFully(data);
            if (mask != null) {
                for (int i = 0; i < data.length; i++) {
                    data[i] ^= mask[i & 3];
                }
            }
            switch (opcode) {
                case 0x9: // ping
                    this.sendFrame(0xA, data);
                    break;
                case 0xA: // pong
                    break;
                case 0x8: { // close
                    int code = data.length >= 2 ? ((data[0] & 0xFF) << 8) | (data[1] & 0xFF) : 1005;
                    String reason = data.length > 2 ? new String(data, 2, data.length - 2, StandardCharsets.UTF_8) : "";
                    if (!this.closeSent) {
                        this.closeSent = true;
                        this.sendFrame(0x8, data.length >= 2 ? new byte[]{data[0], data[1]} : new byte[0]);
                    }
                    if (this.finish()) {
                        this.listener.onClose(this, code, reason);
                    }
                    return;
                }
                case 0x1:
                case 0x2:
                    messageType = opcode;
                    message.reset();
                    // fall through
                case 0x0:
                    if (message.size() + data.length > MAX_MESSAGE) {
                        throw new IOException("message too big");
                    }
                    message.write(data);
                    if (fin) {
                        if (messageType == 0x1) {
                            this.listener.onText(this, new String(message.toByteArray(), StandardCharsets.UTF_8));
                        }
                        message.reset();
                    }
                    break;
                default:
                    throw new IOException("unknown frame " + opcode);
            }
        }
    }

    private void sendFrame(int opcode, byte[] payload) throws IOException {
        OutputStream o = this.out;
        if (o == null) {
            throw new IOException("not connected");
        }
        ByteArrayOutputStream frame = new ByteArrayOutputStream(payload.length + 14);
        frame.write(0x80 | opcode);
        if (payload.length < 126) {
            frame.write(0x80 | payload.length);
        } else if (payload.length < 65536) {
            frame.write(0x80 | 126);
            frame.write(payload.length >> 8);
            frame.write(payload.length);
        } else {
            frame.write(0x80 | 127);
            for (int i = 7; i >= 0; i--) {
                frame.write((int)((long)payload.length >> (8 * i)));
            }
        }
        byte[] mask = new byte[4];
        RANDOM.nextBytes(mask);
        frame.write(mask);
        for (int i = 0; i < payload.length; i++) {
            frame.write(payload[i] ^ mask[i & 3]);
        }
        synchronized (this.writeLock) {
            o.write(frame.toByteArray());
            o.flush();
        }
    }

    private static String readLine(InputStream in) throws IOException {
        StringBuilder line = new StringBuilder();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') {
                int end = line.length();
                if (end > 0 && line.charAt(end - 1) == '\r') {
                    line.setLength(end - 1);
                }
                return line.toString();
            }
            if (line.length() > 8192) {
                throw new IOException("header too long");
            }
            line.append((char)c);
        }
        return line.length() == 0 ? null : line.toString();
    }

    private void fail(Throwable error) {
        if (!this.finish()) {
            return;
        }
        this.closeSocket();
        if (this.closeSent && error instanceof IOException) {
            this.listener.onClose(this, NORMAL_CLOSURE, "closed");
        } else {
            this.listener.onError(this, error);
        }
    }

    /** True the first time: each connection reports its end exactly once. */
    private synchronized boolean finish() {
        if (this.finished) {
            return false;
        }
        this.finished = true;
        return true;
    }

    private void closeSocket() {
        Socket s = this.socket;
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }
}
