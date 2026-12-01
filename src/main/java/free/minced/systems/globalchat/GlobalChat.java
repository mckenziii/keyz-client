package free.minced.systems.globalchat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import free.minced.Minced;
import free.minced.platform.Platform;
import free.minced.primary.IHolder;
import free.minced.primary.chat.ChatHandler;
import net.minecraft.SharedConstants;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * KeYZ global chat: one chat room shared by every KeYZ client, on any server and any game version.
 * <p>
 * Talks JSON over a WebSocket to the KeYZ relay (global-chat/ in the repo, see PROTOCOL.md there):
 * hello -> challenge -> (Mojang joinServer, like joining a server) -> auth -> welcome -> chat.
 * Your access token only ever goes to Mojang; the relay checks with Mojang that you own the name.
 */
public final class GlobalChat implements IHolder {
    /** The deployed relay. Override with -Dkeyz.globalchat.url=... (tests use a local relay). */
    public static final String DEFAULT_URL = "wss://keyz-global-chat.keyz-global-chat.workers.dev/ws";
    private static final int MAX_LENGTH = 256;

    private static final GlobalChat INSTANCE = new GlobalChat();

    public static GlobalChat get() {
        return INSTANCE;
    }

    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "KeYZ global chat");
        t.setDaemon(true);
        return t;
    });
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private volatile boolean wanted;
    private volatile WebSocket socket;
    private volatile boolean verified;
    private volatile int online;
    private volatile String lastError;
    private int failures;
    private int generation; // bumps on stop(), so a late reconnect from an old session does nothing

    /** Messages received (read by the self-test). */
    public volatile int received;
    public volatile String lastText;

    private GlobalChat() {
    }

    public static String url() {
        return System.getProperty("keyz.globalchat.url", DEFAULT_URL);
    }

    public boolean isConnected() {
        return socket != null;
    }

    public boolean isVerified() {
        return verified;
    }

    // ---------------------------------------------------------------- lifecycle

    public synchronized void start() {
        if (wanted) return;
        wanted = true;
        failures = 0;
        int gen = generation;
        worker.schedule(() -> connect(gen), 3, TimeUnit.SECONDS); // let the game finish starting first
    }

    public synchronized void stop() {
        wanted = false;
        generation++;
        WebSocket s = socket;
        socket = null;
        verified = false;
        if (s != null) s.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
    }

    private void connect(int gen) {
        if (!wanted || gen != generation || socket != null) return;
        // self-test games only use a test relay (keyz.globalchat.url), never the real chat
        if (free.minced.selftest.SelfTest.ACTIVE && System.getProperty("keyz.globalchat.url") == null) return;
        Session session = mc.getSession();
        if (session == null) {
            retry(gen);
            return;
        }
        http.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .buildAsync(URI.create(url()), new Listener(gen))
                .whenComplete((ws, error) -> {
                    if (error != null) {
                        lastError = error.getClass().getSimpleName();
                        retry(gen);
                    }
                });
    }

    private void retry(int gen) {
        if (!wanted || gen != generation) return;
        failures = Math.min(failures + 1, 6);
        long delay = Math.min(60, 5L << (failures - 1)); // 5, 10, 20, 40, 60 s
        worker.schedule(() -> connect(gen), delay, TimeUnit.SECONDS);
    }

    // ---------------------------------------------------------------- sending

    /** A ",message" typed in chat. */
    public void sendFromChat(String text) {
        if (text.isEmpty()) {
            status();
            return;
        }
        WebSocket s = socket;
        if (!wanted) {
            ChatHandler.display(Formatting.RED + "Global chat is off. Turn on the GlobalChat module to use it." + Formatting.RESET);
        } else if (s == null) {
            ChatHandler.display(Formatting.RED + "Global chat isn't connected yet" + (lastError == null ? "" : " (" + lastError + ")") + ". Retrying in the background." + Formatting.RESET);
        } else if (!verified) {
            ChatHandler.display(Formatting.RED + "Only verified Minecraft accounts can send in global chat (yours couldn't be verified, e.g. offline/cracked)." + Formatting.RESET);
        } else {
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "chat");
            msg.addProperty("text", text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text);
            s.sendText(msg.toString(), true);
        }
    }

    public void status() {
        String state = !wanted ? "off" : socket == null ? "connecting..." : verified ? "connected (verified)" : "connected (read-only, not verified)";
        ChatHandler.display(Formatting.GRAY + "Global chat: " + Formatting.WHITE + state
                + (socket != null ? Formatting.GRAY + ", " + online + " online" : "") + Formatting.GRAY + ". Type " + Formatting.WHITE + ",message" + Formatting.GRAY + " to talk.");
    }

    private void send(WebSocket s, JsonObject json) {
        s.sendText(json.toString(), true);
    }

    // ---------------------------------------------------------------- receiving

    private void handle(WebSocket s, JsonObject msg) {
        String type = msg.has("type") ? msg.get("type").getAsString() : "";
        switch (type) {
            case "challenge" -> authenticate(s, msg.get("serverId").getAsString());
            case "welcome" -> {
                verified = msg.has("verified") && msg.get("verified").getAsBoolean();
                online = msg.has("online") ? msg.get("online").getAsInt() : 0;
                failures = 0;
                Minced.LOGGER.info("[GlobalChat] connected, verified={}, online={}", verified, online);
            }
            case "online" -> online = msg.get("online").getAsInt();
            case "chat" -> showChat(msg);
            case "system", "error" -> {
                String text = clean(msg.has("text") ? msg.get("text").getAsString() : "");
                ChatHandler.show(prefix().append(Text.literal(text).formatted("error".equals(type) ? Formatting.RED : Formatting.GRAY)));
            }
            default -> {
            }
        }
    }

    /** Proves to the relay that we own this account: the same Mojang check a server does when you join it. */
    private void authenticate(WebSocket s, String serverId) {
        worker.execute(() -> {
            Session session = mc.getSession();
            JsonObject auth = new JsonObject();
            auth.addProperty("type", "auth");
            auth.addProperty("name", session.getUsername());
            UUID id = session.getUuidOrNull();
            try {
                if (id == null) throw new IllegalStateException("no account id");
                mc.getApiServices().sessionService().joinServer(id, session.getAccessToken(), serverId);
            } catch (Exception e) {
                // offline/cracked or expired login: the relay will let us read but not send
                auth.addProperty("unverified", true);
            }
            send(s, auth);
        });
    }

    private void showChat(JsonObject msg) {
        String name = clean(msg.get("name").getAsString());
        String text = clean(msg.get("text").getAsString());
        String title = msg.has("title") && !msg.get("title").isJsonNull() ? clean(msg.get("title").getAsString()) : "";
        received++;
        lastText = text;

        Text line = prefix();
        if (!title.isEmpty()) {
            line = line.copy().append(Text.literal("[" + title + "] ").formatted(titleColor(title), Formatting.BOLD));
        }
        String from = msg.has("mc") ? msg.get("mc").getAsString() + (msg.has("loader") ? " " + msg.get("loader").getAsString() : "") : "";
        Text nameText = Text.literal(name).formatted(Formatting.WHITE);
        if (!from.isEmpty()) {
            nameText = nameText.copy().styled(style -> style.withHoverEvent(new net.minecraft.text.HoverEvent.ShowText(Text.literal("KeYZ on " + from))));
        }
        ChatHandler.show(line.copy().append(nameText).append(Text.literal(": ").formatted(Formatting.GRAY)).append(Text.literal(text).formatted(Formatting.WHITE)));
    }

    private static Formatting titleColor(String title) {
        return switch (title.toUpperCase()) {
            case "DEV" -> Formatting.RED;
            case "MOD", "STAFF" -> Formatting.GOLD;
            default -> Formatting.LIGHT_PURPLE;
        };
    }

    private static net.minecraft.text.MutableText prefix() {
        return Text.literal("[").formatted(Formatting.DARK_GRAY)
                .append(Text.literal("KeYZ").formatted(Formatting.AQUA))
                .append(Text.literal("] ").formatted(Formatting.DARK_GRAY));
    }

    /** No color codes or control characters from other people. */
    private static String clean(String s) {
        return s.replaceAll("§.?", "").replaceAll("\\p{Cntrl}", "");
    }

    private JsonObject hello() {
        JsonObject hello = new JsonObject();
        hello.addProperty("type", "hello");
        hello.addProperty("client", "KeYZ Client");
        hello.addProperty("version", Platform.modVersion());
        hello.addProperty("mc", SharedConstants.getGameVersion().name());
        hello.addProperty("loader", Platform.LOADER);
        return hello;
    }

    private final class Listener implements WebSocket.Listener {
        private final int gen;
        private final StringBuilder partial = new StringBuilder();

        Listener(int gen) {
            this.gen = gen;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            if (!wanted || gen != generation) {
                webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "not needed");
                return;
            }
            socket = webSocket;
            lastError = null;
            send(webSocket, hello());
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            partial.append(data);
            if (last) {
                String text = partial.toString();
                partial.setLength(0);
                try {
                    handle(webSocket, JsonParser.parseString(text).getAsJsonObject());
                } catch (Exception e) {
                    Minced.LOGGER.warn("[GlobalChat] bad message: {}", e.toString());
                }
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            dropped(webSocket, "closed " + statusCode);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            dropped(webSocket, error.getClass().getSimpleName());
        }

        private void dropped(WebSocket webSocket, String why) {
            if (socket == webSocket) {
                socket = null;
                verified = false;
            }
            lastError = why;
            retry(gen);
        }
    }
}
