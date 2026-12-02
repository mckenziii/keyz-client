package free.minced.systems.globalchat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import free.minced.Minced;
import free.minced.compat.Compat;
import free.minced.platform.Platform;
import free.minced.primary.IHolder;
import free.minced.primary.chat.ChatHandler;
import free.minced.systems.command.api.LegacyText;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.util.Session;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * KeYZ global chat: one chat room shared by every KeYZ client, on any server and any game version.
 * <p>
 * Talks JSON over a WebSocket to the KeYZ relay:
 * hello -> challenge -> auth (signed with your Mojang chat key + Mojang-signed profile) -> welcome -> chat.
 * Nothing secret leaves your PC: the relay checks Mojang's signatures itself.
 * <p>
 * 1.8.9 and 1.12.2 run on Java 8 (no java.net.http) and have no chat keys of their own, so this uses the Global Chat
 * mod's Java 8 {@link WebSocketClient}, and {@link MojangAccount} gets the chat key from Mojang with the game's login,
 * like the legacy Global Chat mods do.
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

    private volatile boolean wanted;
    private volatile WebSocketClient socket;
    private volatile boolean verified;
    private volatile int online;
    private volatile String lastError;
    private volatile String unverifiedReason;
    private int failures;
    private volatile int generation; // bumps on stop(), so a late reconnect from an old session does nothing

    /** Messages received (read by the self-test). */
    public volatile int received;
    public volatile String lastText;
    /** Client tag of the last message received, "KeYZ", "CPvP" or "BFndr" (read by the self-test). */
    public volatile String lastTag;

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

    /** KeYZ users connected to global chat (as of the last update from the relay). */
    public int online() {
        return online;
    }

    // ---------------------------------------------------------------- lifecycle

    public synchronized void start() {
        if (wanted) return;
        wanted = true;
        failures = 0;
        int gen = generation;
        // at game startup, let the game finish starting first; turned on in game (.gc on), connect right away
        worker.schedule(() -> connect(gen), mc.player == null ? 3 : 0, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        wanted = false;
        generation++;
        WebSocketClient s = socket;
        socket = null;
        verified = false;
        if (s != null) s.sendClose(WebSocketClient.NORMAL_CLOSURE, "bye");
    }

    private void connect(int gen) {
        if (!wanted || gen != generation || socket != null) return;
        // self-test games only use a test relay (keyz.globalchat.url), never the real chat
        if (selfTestActive() && System.getProperty("keyz.globalchat.url") == null) return;
        Session session = mc.getSession();
        if (session == null) {
            retry(gen);
            return;
        }
        WebSocketClient.open(url(), "KeYZ global chat connection", new Listener(gen));
    }

    private void retry(int gen) {
        if (!wanted || gen != generation) return;
        failures = Math.min(failures + 1, 6);
        long delay = Math.min(60, 5L << (failures - 1)); // 5, 10, 20, 40, 60 s
        worker.schedule(() -> connect(gen), delay, TimeUnit.SECONDS);
    }

    /** The self-test (free.minced.selftest.SelfTest.ACTIVE) if it's in this build; it isn't always. */
    private static boolean selfTestActive() {
        try {
            return Class.forName("free.minced.selftest.SelfTest").getField("ACTIVE").getBoolean(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- sending

    /** A ",message" typed in chat. */
    public void sendFromChat(String text) {
        if (text.isEmpty()) {
            status();
            return;
        }
        WebSocketClient s = socket;
        if (!wanted) {
            ChatHandler.display(ChatHandler.line(ChatHandler.ACCENT, "Global chat", ChatHandler.ERR, " is off. Turn it on with ", ChatHandler.CMD, ".gc on"));
        } else if (s == null) {
            ChatHandler.display(ChatHandler.line(ChatHandler.ACCENT, "Global chat", ChatHandler.ERR, " isn't connected yet"
                    + (lastError == null ? "" : " (" + lastError + ")") + ". ", ChatHandler.NOTE, "Retrying in the background."));
        } else if (!verified) {
            ChatHandler.display(ChatHandler.line(ChatHandler.ERR, "Only verified Minecraft accounts can send in global chat. Yours wasn't verified",
                    ChatHandler.KEY, unverifiedReason == null ? "" : ": " + unverifiedReason, ChatHandler.ERR, "."));
        } else {
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "chat");
            msg.addProperty("text", text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text);
            s.sendText(msg.toString());
        }
    }

    public void status() {
        String state = !wanted ? "off" : socket == null ? "connecting..." : verified ? "connected (verified)" : "connected (read-only, not verified)";
        Formatting stateColor = !wanted ? Formatting.RED : socket == null ? Formatting.YELLOW : verified ? Formatting.GREEN : Formatting.GOLD;
        Text line = ChatHandler.line(ChatHandler.ACCENT, "Global chat", ChatHandler.NOTE, ": ", stateColor, state);
        if (socket != null) line.append(ChatHandler.line(ChatHandler.NOTE, ", ", ChatHandler.VALUE, online + " online"));
        ChatHandler.display(line.append(ChatHandler.line(ChatHandler.NOTE, ". Type ", ChatHandler.CMD, ",message", ChatHandler.NOTE, " to talk.")));
    }

    private void send(WebSocketClient s, JsonObject json) {
        s.sendText(json.toString());
    }

    // ---------------------------------------------------------------- receiving

    private void handle(WebSocketClient s, JsonObject msg) {
        String type = msg.has("type") ? msg.get("type").getAsString() : "";
        switch (type) {
            case "challenge" -> authenticate(s, msg.get("serverId").getAsString());
            case "welcome" -> {
                verified = msg.has("verified") && msg.get("verified").getAsBoolean();
                online = msg.has("online") ? msg.get("online").getAsInt() : 0;
                unverifiedReason = msg.has("reason") && !msg.get("reason").isJsonNull() ? clean(msg.get("reason").getAsString()) : null;
                failures = 0;
                Minced.LOGGER.info("[GlobalChat] connected, verified={}, online={}{}", verified, online,
                        unverifiedReason == null ? "" : ", reason: " + unverifiedReason);
            }
            case "online" -> online = msg.get("online").getAsInt();
            case "chat" -> showChat(msg);
            case "system", "error" -> {
                String text = clean(msg.has("text") ? msg.get("text").getAsString() : "");
                ChatHandler.show(prefix().append(LegacyText.literal(text, "error".equals(type) ? Formatting.RED : Formatting.GRAY)));
            }
            default -> {
            }
        }
    }

    /**
     * Proves to the relay who we are without it asking Mojang (Mojang blocks Cloudflare): we sign its challenge
     * with our Mojang chat key and send the key's Mojang certificate plus our Mojang-signed profile (for the name).
     * 1.8.9 / 1.12.2 have no chat key of their own, so {@link MojangAccount} asks Mojang for it with the game's login
     * (the same request newer games make at startup). The login and the private key only ever go to Mojang.
     */
    private void authenticate(WebSocketClient s, String serverId) {
        worker.execute(() -> {
            Session session = mc.getSession();
            String name = session == null ? null : session.getUsername();
            JsonObject auth = new JsonObject();
            auth.addProperty("type", "auth");
            auth.addProperty("name", name);
            try {
                if (session == null) throw new IllegalStateException("no account");
                MojangAccount.signIn(auth, serverId, session.getUuid(), session.getAccessToken());
            } catch (Exception e) {
                // offline/cracked account or Mojang unreachable: the relay lets us read but not send
                Minced.LOGGER.warn("[GlobalChat] couldn't prove the account: {}", e.toString());
                auth = new JsonObject();
                auth.addProperty("type", "auth");
                auth.addProperty("name", name);
                auth.addProperty("unverified", true);
                auth.addProperty("error", e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
            }
            send(s, auth);
        });
    }

    private void showChat(JsonObject msg) {
        String name = clean(msg.get("name").getAsString());
        String text = clean(msg.get("text").getAsString());
        String title = msg.has("title") && !msg.get("title").isJsonNull() ? clean(msg.get("title").getAsString()) : "";
        // which client they're on, before their name: [KeYZ] or [CPvP] (relays without tags = KeYZ)
        String tag = msg.has("tag") && !msg.get("tag").isJsonNull() ? clean(msg.get("tag").getAsString()) : "KeYZ";
        String client = msg.has("client") && !msg.get("client").isJsonNull() ? clean(msg.get("client").getAsString()) : "KeYZ";
        received++;
        lastText = text;
        lastTag = tag;

        Text line = prefix(tag);
        if (!title.isEmpty()) {
            line.append(LegacyText.literal("[" + title + "] ", titleColor(title), Formatting.BOLD));
        }
        String from = msg.has("mc") ? msg.get("mc").getAsString() + (msg.has("loader") ? " " + msg.get("loader").getAsString() : "") : "";
        Text nameText = LegacyText.literal(name, nameColor(name));
        if (!from.isEmpty()) {
            LegacyText.withHover(nameText, client + " on " + from);
        }
        ChatHandler.show(line.append(nameText).append(LegacyText.literal(" » ", Formatting.DARK_GRAY)).append(LegacyText.literal(text, Formatting.WHITE)));
    }

    private static final Formatting[] NAME_COLORS = {Formatting.AQUA, Formatting.GREEN, Formatting.YELLOW, Formatting.LIGHT_PURPLE,
            Formatting.GOLD, Formatting.BLUE, Formatting.DARK_AQUA, Formatting.DARK_GREEN};

    /** Each player's name always gets the same color, picked from their name. */
    private static Formatting nameColor(String name) {
        return NAME_COLORS[Math.floorMod(name.toLowerCase().hashCode(), NAME_COLORS.length)];
    }

    private static Formatting titleColor(String title) {
        return switch (title.toUpperCase()) {
            case "DEV" -> Formatting.RED;
            case "MOD", "STAFF" -> Formatting.GOLD;
            default -> Formatting.LIGHT_PURPLE;
        };
    }

    /** "[KeYZ] " for global chat lines, KeYZ in the theme gradient. */
    private static Text prefix() {
        return prefix("KeYZ");
    }

    /** CPvP = someone on KeYZCPvP (the crystal PvP client), BFndr = BseFndr (the base finding client), KeYZ = KeYZ Client. */
    public static final int CPVP_COLOR = 0xA77BFF;
    public static final int BFNDR_COLOR = 0x4CE38A;
    /** The BseFndr plugin inside Meteor Client / RusherHack. */
    public static final int METEOR_COLOR = 0x913DE2;
    public static final int RSHHACK_COLOR = 0xFF5050;
    /** The stand-alone Global Chat mod. */
    public static final int GLOBAL_CHAT_COLOR = 0xF2C94C;

    /** "[tag] ", the tag in its client's color (the nearest chat color: there are no RGB chat colors before 1.16). */
    private static Text prefix(String tag) {
        int color = switch (tag.toUpperCase(Locale.ROOT)) {
            case "BFNDR" -> BFNDR_COLOR;
            case "METEOR" -> METEOR_COLOR;
            case "RSHHACK" -> RSHHACK_COLOR;
            case "GLOBAL CHAT" -> GLOBAL_CHAT_COLOR;
            default -> CPVP_COLOR;
        };
        Text name;
        if ("KeYZ".equalsIgnoreCase(tag)) {
            name = ChatHandler.themeGradient("KeYZ");
        } else {
            name = LegacyText.colored(tag, color);
        }
        Text out = new LiteralText("");
        out.append(LegacyText.literal("[", Formatting.DARK_GRAY));
        out.append(name);
        out.append(LegacyText.literal("] ", Formatting.DARK_GRAY));
        return out;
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
        hello.addProperty("mc", Compat.minecraftVersion());
        hello.addProperty("loader", Platform.LOADER);
        return hello;
    }

    private final class Listener implements WebSocketClient.Listener {
        private final int gen;

        Listener(int gen) {
            this.gen = gen;
        }

        @Override
        public void onOpen(WebSocketClient webSocket) {
            if (!wanted || gen != generation || socket != null) {
                webSocket.sendClose(WebSocketClient.NORMAL_CLOSURE, "not needed");
                return;
            }
            socket = webSocket;
            lastError = null;
            send(webSocket, hello());
        }

        @Override
        public void onText(WebSocketClient webSocket, String text) {
            try {
                handle(webSocket, new JsonParser().parse(text).getAsJsonObject());
            } catch (Exception e) {
                Minced.LOGGER.warn("[GlobalChat] bad message: {}", e.toString());
            }
        }

        @Override
        public void onClose(WebSocketClient webSocket, int statusCode, String reason) {
            dropped(webSocket, "closed " + statusCode);
        }

        @Override
        public void onError(WebSocketClient webSocket, Throwable error) {
            dropped(webSocket, error.getClass().getSimpleName());
        }

        private void dropped(WebSocketClient webSocket, String why) {
            if (socket == webSocket) {
                socket = null;
                verified = false;
            }
            lastError = why;
            retry(gen);
        }
    }
}
