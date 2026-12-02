package free.minced.systems.globalchat;

import free.minced.compat.Compat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import free.minced.Minced;
import free.minced.platform.Platform;
import free.minced.primary.IHolder;
import free.minced.primary.chat.ChatHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.User;
import net.minecraft.network.chat.Component;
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
 * Talks JSON over a WebSocket to the KeYZ relay:
 * hello -> challenge -> auth (signed with your Mojang chat key + Mojang-signed profile) -> welcome -> chat.
 * Nothing secret leaves your PC: the relay checks Mojang's signatures itself.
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
    private volatile String unverifiedReason;
    private int failures;
    private int generation; // bumps on stop(), so a late reconnect from an old session does nothing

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
        WebSocket s = socket;
        socket = null;
        verified = false;
        if (s != null) s.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
    }

    private void connect(int gen) {
        if (!wanted || gen != generation || socket != null) return;
        // self-test games only use a test relay (keyz.globalchat.url), never the real chat
        if (free.minced.selftest.SelfTest.ACTIVE && System.getProperty("keyz.globalchat.url") == null) return;
        User session = mc.getUser();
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
            s.sendText(msg.toString(), true);
        }
    }

    public void status() {
        String state = !wanted ? "off" : socket == null ? "connecting..." : verified ? "connected (verified)" : "connected (read-only, not verified)";
        ChatFormatting stateColor = !wanted ? ChatFormatting.RED : socket == null ? ChatFormatting.YELLOW : verified ? ChatFormatting.GREEN : ChatFormatting.GOLD;
        net.minecraft.network.chat.MutableComponent line = ChatHandler.line(ChatHandler.ACCENT, "Global chat", ChatHandler.NOTE, ": ", stateColor, state);
        if (socket != null) line.append(ChatHandler.line(ChatHandler.NOTE, ", ", ChatHandler.VALUE, online + " online"));
        ChatHandler.display(line.append(ChatHandler.line(ChatHandler.NOTE, ". Type ", ChatHandler.CMD, ",message", ChatHandler.NOTE, " to talk.")));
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
                unverifiedReason = msg.has("reason") && !msg.get("reason").isJsonNull() ? clean(msg.get("reason").getAsString()) : null;
                failures = 0;
                Minced.LOGGER.info("[GlobalChat] connected, verified={}, online={}{}", verified, online,
                        unverifiedReason == null ? "" : ", reason: " + unverifiedReason);
            }
            case "online" -> online = msg.get("online").getAsInt();
            case "chat" -> showChat(msg);
            case "system", "error" -> {
                String text = clean(msg.has("text") ? msg.get("text").getAsString() : "");
                ChatHandler.show(prefix().append(Component.literal(text).withStyle("error".equals(type) ? ChatFormatting.RED : ChatFormatting.GRAY)));
            }
            default -> {
            }
        }
    }

    /**
     * The game's own chat-key manager. The game only makes it near the end of its startup (later than we connect,
     * especially in bigger instances), so this waits for it, up to 2 minutes; before, it was null and looked like an
     * offline account. Read from MinecraftClient's field (found by type, so any mappings) instead of getProfileKeys(),
     * which No Chat Reports makes return an empty manager off servers that want signed chat. Only signs the relay's
     * challenge, never server chat, so No Chat Reports keeps doing its job.
     */
    private static net.minecraft.client.multiplayer.ProfileKeyPairManager profileKeys() throws InterruptedException {
        for (java.lang.reflect.Field field : net.minecraft.client.Minecraft.class.getDeclaredFields()) {
            if (net.minecraft.client.multiplayer.ProfileKeyPairManager.class.isAssignableFrom(field.getType())
                    && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                try {
                    field.setAccessible(true);
                    for (int i = 0; i < 480; i++) {
                        if (field.get(mc) instanceof net.minecraft.client.multiplayer.ProfileKeyPairManager keys) return keys;
                        Thread.sleep(250L);
                    }
                } catch (ReflectiveOperationException | RuntimeException e) {
                    Minced.LOGGER.warn("[GlobalChat] couldn't read the chat key field: {}", e.toString());
                }
                break;
            }
        }
        return mc.getProfileKeyPairManager();
    }

    /**
     * Our Mojang chat key: from the game's own key manager, or, when that has none, straight from Mojang with this
     * game's login. That's the same request the game makes at startup, and the login and key only ever go to Mojang.
     * Needed because in big modpacks the game's own manager can be the empty one even on a real account.
     */
    private static net.minecraft.world.entity.player.ProfileKeyPair chatKey(User session, UUID id) throws Exception {
        net.minecraft.client.multiplayer.ProfileKeyPairManager game = profileKeys();
        if (game != null) {
            var pair = game.prepareKeyPair().get(15, TimeUnit.SECONDS);
            if (pair.isPresent()) return pair.get();
        }
        String token = session.getAccessToken();
        if (token == null || token.isBlank()) throw new IllegalStateException("no Mojang chat key (offline account?)");
        Minced.LOGGER.info("[GlobalChat] the game's chat key manager ({}) had no key, asking Mojang directly",
                game == null ? "none" : game.getClass().getName());
        var api = new com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService(mc.getProxy()).createUserApiService(token);
        return new net.minecraft.client.multiplayer.AccountProfileKeyPairManager(api, id, mc.gameDirectory.toPath()).prepareKeyPair()
                .get(15, TimeUnit.SECONDS)
                .orElseThrow(() -> new IllegalStateException("no Mojang chat key (offline account?)"));
    }

    /**
     * Proves to the relay who we are without it asking Mojang (Mojang blocks Cloudflare): we sign its challenge
     * with our Mojang chat key and send the key's Mojang certificate plus our Mojang-signed profile (for the name).
     * The private key never leaves this PC.
     */
    private void authenticate(WebSocket s, String serverId) {
        worker.execute(() -> {
            User session = mc.getUser();
            JsonObject auth = new JsonObject();
            auth.addProperty("type", "auth");
            auth.addProperty("name", session.getName());
            try {
                UUID id = session.getProfileId();
                if (id == null) throw new IllegalStateException("no account id");
                net.minecraft.world.entity.player.ProfileKeyPair keys = chatKey(session, id);
                var certificate = keys.publicKey().data();
                java.security.Signature signer = java.security.Signature.getInstance("SHA256withRSA");
                signer.initSign(keys.privateKey());
                signer.update(serverId.getBytes(java.nio.charset.StandardCharsets.UTF_8));

                var profile = Compat.sessionService().fetchProfile(id, true);
                if (profile == null) throw new IllegalStateException("couldn't fetch your signed profile");
                com.mojang.authlib.properties.Property textures = Compat.profileProperties(profile.profile()).get("textures").stream()
                        .filter(p -> p.signature() != null).findFirst()
                        .orElseThrow(() -> new IllegalStateException("profile has no Mojang signature"));

                java.util.Base64.Encoder b64 = java.util.Base64.getEncoder();
                auth.addProperty("uuid", id.toString().replace("-", ""));
                auth.addProperty("publicKey", b64.encodeToString(certificate.key().getEncoded()));
                auth.addProperty("keyExpiresAt", certificate.expiresAt().toEpochMilli());
                auth.addProperty("keySignature", b64.encodeToString(certificate.keySignature()));
                auth.addProperty("challengeSignature", b64.encodeToString(signer.sign()));
                JsonObject tex = new JsonObject();
                tex.addProperty("value", textures.value());
                tex.addProperty("signature", textures.signature());
                auth.add("textures", tex);
            } catch (Exception e) {
                // offline/cracked account or Mojang unreachable: the relay lets us read but not send
                Minced.LOGGER.warn("[GlobalChat] couldn't prove the account: {}", e.toString());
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

        Component line = prefix(tag);
        if (!title.isEmpty()) {
            line = line.copy().append(Component.literal("[" + title + "] ").withStyle(titleColor(title), ChatFormatting.BOLD));
        }
        String from = msg.has("mc") ? msg.get("mc").getAsString() + (msg.has("loader") ? " " + msg.get("loader").getAsString() : "") : "";
        Component nameText = Component.literal(name).withStyle(nameColor(name));
        if (!from.isEmpty()) {
            String hover = client + " on " + from;
            nameText = nameText.copy().withStyle(style -> style.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal(hover))));
        }
        ChatHandler.show(line.copy().append(nameText).append(Component.literal(" » ").withStyle(ChatFormatting.DARK_GRAY)).append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
    }

    private static final ChatFormatting[] NAME_COLORS = {ChatFormatting.AQUA, ChatFormatting.GREEN, ChatFormatting.YELLOW, ChatFormatting.LIGHT_PURPLE,
            ChatFormatting.GOLD, ChatFormatting.BLUE, ChatFormatting.DARK_AQUA, ChatFormatting.DARK_GREEN};

    /** Each player's name always gets the same color, picked from their name. */
    private static ChatFormatting nameColor(String name) {
        return NAME_COLORS[Math.floorMod(name.toLowerCase().hashCode(), NAME_COLORS.length)];
    }

    private static ChatFormatting titleColor(String title) {
        return switch (title.toUpperCase()) {
            case "DEV" -> ChatFormatting.RED;
            case "MOD", "STAFF" -> ChatFormatting.GOLD;
            default -> ChatFormatting.LIGHT_PURPLE;
        };
    }

    /** "[KeYZ] " for global chat lines, KeYZ in the theme gradient. */
    private static net.minecraft.network.chat.MutableComponent prefix() {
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

    private static net.minecraft.network.chat.MutableComponent prefix(String tag) {
        int color = switch (tag.toUpperCase()) {
            case "BFNDR" -> BFNDR_COLOR;
            case "METEOR" -> METEOR_COLOR;
            case "RSHHACK" -> RSHHACK_COLOR;
            case "GLOBAL CHAT" -> GLOBAL_CHAT_COLOR;
            default -> CPVP_COLOR;
        };
        Component name = "KeYZ".equalsIgnoreCase(tag)
                ? ChatHandler.themeGradient("KeYZ")
                : Component.literal(tag).withStyle(style -> style.withColor(color));
        return Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
                .append(name)
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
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
        hello.addProperty("mc", SharedConstants.getCurrentVersion().name());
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
