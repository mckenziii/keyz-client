package dev.keyz.globalchat.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The KeYZ global chat room for the stand-alone Global Chat mod and its plugins. Plain Java (no Minecraft classes), so
 * the Fabric mod (Yarn names) and the RusherHack plugin (Mojang names) share it; each gives it a {@link Platform}.
 * <p>
 * Same room as KeYZ Client, KeYZCPvP, BseFndr and the BseFndr plugins. The relay tags people by the client name in
 * hello: "Global Chat" -> [Global Chat], "Global Chat (Meteor Client)" -> [Meteor], "Global Chat (RusherHack)" -> [RshHack].
 * Protocol: global-chat/PROTOCOL.md (hello -> challenge -> auth -> welcome -> chat).
 */
public final class ChatCore {
   /** The deployed relay. -Dglobalchat.url=ws://127.0.0.1:8787/ws for a local test relay (wrangler dev). */
   public static final String DEFAULT_URL = "wss://keyz-global-chat.keyz-global-chat.workers.dev/ws";
   private static final int MAX_LENGTH = 256;

   // Minecraft's chat colors, as RGB
   public static final int GRAY = 0xAAAAAA;
   public static final int DARK_GRAY = 0x555555;
   public static final int RED = 0xFF5555;
   public static final int GREEN = 0x55FF55;
   public static final int YELLOW = 0xFFFF55;
   public static final int GOLD = 0xFFAA00;
   public static final int AQUA = 0x55FFFF;
   public static final int WHITE = 0xFFFFFF;
   public static final int LIGHT_PURPLE = 0xFF55FF;
   private static final int[] NAME_COLORS = {AQUA, GREEN, YELLOW, LIGHT_PURPLE, GOLD, 0x5555FF, 0x00AAAA, 0x00AA00};

   /** What the core needs from the game it runs in. */
   public interface Platform {
      /** "Global Chat", or "Global Chat (Meteor Client)" / "Global Chat (RusherHack)" inside those. */
      String clientName();

      String modVersion();

      String minecraftVersion();

      String loader();

      /** The player's name (null while the game is still starting). */
      String username();

      /**
       * Fills in the auth message: uuid, publicKey, keyExpiresAt, keySignature, challengeSignature, textures
       * (see PROTOCOL.md). Throws if the account can't be proven (offline account, Mojang unreachable).
       */
      void signIn(JsonObject auth, String serverId) throws Exception;

      /** Adds a line to the chat box (called from any thread). */
      void show(List<Segment> line);

      /** Remembers on/off for next time. */
      void saveEnabled(boolean enabled);

      void log(String message);
   }

   /** A piece of a chat line. hover may be null. */
   public record Segment(String text, int color, boolean bold, String hover) {
      public static Segment of(String text, int color) {
         return new Segment(text, color, false, null);
      }
   }

   private final Platform platform;
   private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor((r) -> {
      Thread t = new Thread(r, "Global Chat");
      t.setDaemon(true);
      return t;
   });
   private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
   private volatile boolean wanted;
   private volatile WebSocket socket;
   private volatile boolean verified;
   private volatile int online;
   private volatile String lastError;
   private volatile String unverifiedReason;
   private int failures;
   private int generation; // bumps on stop(), so a late reconnect from an old session does nothing
   private boolean welcomed;
   /** Background re-checks done after an unverified sign-in (in big modpacks the chat key can show up late). */
   private int rechecks;
   private static final long[] RECHECK_SECONDS = {15L, 60L, 180L};
   /** A ",message" typed while unverified: sent if the re-check it starts verifies us. */
   private volatile String pending;

   /** Messages received and the tag of the last one (read by the self-tests). */
   public volatile int received;
   public volatile String lastTag;

   public ChatCore(Platform platform) {
      this.platform = platform;
   }

   public static String url() {
      return System.getProperty("globalchat.url", DEFAULT_URL);
   }

   /** The tag our own messages get: Meteor / RshHack inside those clients, Global Chat otherwise. */
   public String ownTag() {
      String name = this.platform.clientName().toLowerCase();
      return name.contains("meteor") ? "Meteor" : name.contains("rusher") ? "RshHack" : "Global Chat";
   }

   public boolean isWanted() {
      return this.wanted;
   }

   public boolean isConnected() {
      return this.socket != null;
   }

   public boolean isVerified() {
      return this.verified;
   }

   // ---------------------------------------------------------------- lifecycle

   public synchronized void start() {
      if (this.wanted) {
         return;
      }
      this.wanted = true;
      this.failures = 0;
      int gen = this.generation;
      this.worker.schedule(() -> this.connect(gen), 3L, TimeUnit.SECONDS); // let the game finish starting first
   }

   public synchronized void stop() {
      this.wanted = false;
      ++this.generation;
      WebSocket s = this.socket;
      this.socket = null;
      this.verified = false;
      if (s != null) {
         s.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
      }
   }

   /** On or off, remembered for next time (",on" / ",off", or a host client's GUI). */
   public void setEnabled(boolean enabled) {
      this.platform.saveEnabled(enabled);
      if (enabled) {
         this.start();
      } else {
         this.stop();
      }
   }

   private void connect(int gen) {
      if (!this.wanted || gen != this.generation || this.socket != null) {
         return;
      }
      if (this.platform.username() == null) {
         this.retry(gen);
         return;
      }
      this.http.newWebSocketBuilder()
         .connectTimeout(Duration.ofSeconds(10L))
         .buildAsync(URI.create(url()), new Listener(gen))
         .whenComplete((ws, error) -> {
            if (error != null) {
               this.lastError = error.getClass().getSimpleName();
               this.retry(gen);
            }
         });
   }

   private void retry(int gen) {
      if (this.wanted && gen == this.generation) {
         this.failures = Math.min(this.failures + 1, 6);
         long delay = Math.min(60L, 5L << (this.failures - 1)); // 5, 10, 20, 40, 60 s
         this.worker.schedule(() -> this.connect(gen), delay, TimeUnit.SECONDS);
      }
   }

   /** Signs in again on a new connection (the relay checks the account once per connection). */
   private void recheck() {
      WebSocket old = this.socket;
      if (old == null || !this.wanted || this.verified) {
         return;
      }
      int gen = this.generation;
      this.socket = null;
      old.sendClose(WebSocket.NORMAL_CLOSURE, "checking the account again");
      this.connect(gen);
   }

   /**
    * Live test: once connected and verified, sends ",text" through {@code sender} (the same path as typing it in chat)
    * so someone on another client can watch it arrive. The text comes from -Dglobalchat.say=text, or from a one-time
    * file config/global-chat-say.txt (deleted once read). Does nothing otherwise.
    */
   public void sayWhenReady(java.nio.file.Path configDir, java.util.function.Consumer<String> sender) {
      String text = System.getProperty("globalchat.say");
      java.nio.file.Path file = configDir.resolve("global-chat-say.txt");
      if ((text == null || text.isBlank()) && java.nio.file.Files.exists(file)) {
         try {
            text = java.nio.file.Files.readString(file).trim();
            java.nio.file.Files.delete(file);
         } catch (Exception e) {
            this.platform.log("couldn't read " + file + ": " + e);
         }
      }
      if (text == null || text.isBlank()) {
         return;
      }
      String say = text;
      this.worker.scheduleWithFixedDelay(new Runnable() {
         boolean done;

         public void run() {
            if (!this.done && ChatCore.this.socket != null && ChatCore.this.verified) {
               this.done = true;
               ChatCore.this.platform.log("live test: sending ," + say);
               sender.accept("," + say);
            }
         }
      }, 5L, 2L, TimeUnit.SECONDS);
   }

   // ---------------------------------------------------------------- chat input

   /** True for chat text this mod handles: ",message", "," alone, ",on", ",off" (",," is normal chat). */
   public static boolean isGlobalChatInput(String chat) {
      return chat.startsWith(",") && !chat.startsWith(",,");
   }

   /** Chat text starting with ",": "," status, ",off" / ",on" switch it, anything else is a message. */
   public void onChatInput(String chat) {
      String t = chat.substring(1).trim();
      if (t.isEmpty()) {
         this.status();
      } else if (t.equalsIgnoreCase("off")) {
         this.setEnabled(false);
         this.show(Segment.of("Global chat off. Type ", GRAY), Segment.of(",on", AQUA), Segment.of(" to turn it back on.", GRAY));
      } else if (t.equalsIgnoreCase("on")) {
         this.setEnabled(true);
         this.show(Segment.of("Global chat on, connecting...", GREEN));
      } else {
         this.send(t);
      }
   }

   private void send(String text) {
      WebSocket s = this.socket;
      if (!this.wanted) {
         this.show(Segment.of("Global chat is off. Type ", RED), Segment.of(",on", AQUA), Segment.of(" to turn it on.", RED));
      } else if (s == null) {
         this.show(Segment.of("Not connected yet" + (this.lastError == null ? "" : " (" + this.lastError + ")") + ". ", RED),
            Segment.of("Retrying in the background.", GRAY));
      } else if (!this.verified && this.pending == null) {
         // check the account again first (its chat key may have shown up by now); sent if that verifies us
         this.pending = text;
         this.show(Segment.of("Verifying your account...", GRAY));
         this.worker.execute(this::recheck);
      } else if (!this.verified) {
         this.showUnverified();
      } else {
         JsonObject msg = new JsonObject();
         msg.addProperty("type", "chat");
         msg.addProperty("text", text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text);
         s.sendText(msg.toString(), true);
      }
   }

   private void showUnverified() {
      this.show(Segment.of("Only verified Minecraft accounts can send in global chat. Yours wasn't verified"
         + (this.unverifiedReason == null ? "" : ": " + this.unverifiedReason) + ".", RED));
   }

   public void status() {
      String state = !this.wanted ? "off" : this.socket == null ? "connecting..." : this.verified ? "connected" : "connected (read-only: account not verified)";
      int color = !this.wanted ? RED : this.socket == null ? YELLOW : this.verified ? GREEN : GOLD;
      List<Segment> line = new ArrayList();
      line.add(Segment.of("Global chat: ", GRAY));
      line.add(Segment.of(state, color));
      if (this.socket != null) {
         line.add(Segment.of(", " + this.online + " online", GRAY));
      }
      line.add(Segment.of(". ", GRAY));
      line.add(Segment.of(",message", AQUA));
      line.add(Segment.of(" to talk, ", GRAY));
      line.add(Segment.of(",off", AQUA));
      line.add(Segment.of(" / ", GRAY));
      line.add(Segment.of(",on", AQUA));
      line.add(Segment.of(" to switch it.", GRAY));
      this.show(line.toArray(new Segment[0]));
   }

   /** Call every tick: the first time you're in a world, one line on how to use it. */
   public void onTick(boolean inWorld) {
      if (!this.welcomed && inWorld) {
         this.welcomed = true;
         if (this.wanted) {
            this.show(Segment.of("Type ", GRAY), Segment.of(",message", AQUA),
               Segment.of(" to talk with everyone on Global Chat, KeYZ Client and BseFndr, on any server"
                  + (this.socket != null ? " (" + this.online + " online)." : "."), GRAY));
         }
      }
   }

   // ---------------------------------------------------------------- receiving

   private void handle(WebSocket s, JsonObject msg) {
      String type = msg.has("type") ? msg.get("type").getAsString() : "";
      switch (type) {
         case "challenge" -> this.signIn(s, msg.get("serverId").getAsString());
         case "welcome" -> {
            this.verified = msg.has("verified") && msg.get("verified").getAsBoolean();
            this.online = msg.has("online") ? msg.get("online").getAsInt() : 0;
            this.unverifiedReason = msg.has("reason") && !msg.get("reason").isJsonNull() ? clean(msg.get("reason").getAsString()) : null;
            this.failures = 0;
            this.platform.log("connected as " + this.platform.clientName() + ", verified=" + this.verified + ", online=" + this.online
               + (this.unverifiedReason == null ? "" : ", reason: " + this.unverifiedReason));
            String typed = this.pending;
            this.pending = null;
            if (typed != null && this.verified) {
               this.send(typed);
            } else if (typed != null) {
               this.showUnverified();
            }
            if (this.verified) {
               this.rechecks = 0;
            } else if (this.rechecks < RECHECK_SECONDS.length) {
               int gen = this.generation;
               this.worker.schedule(() -> {
                  if (gen == this.generation) {
                     this.recheck();
                  }
               }, RECHECK_SECONDS[this.rechecks++], TimeUnit.SECONDS);
            }
         }
         case "online" -> this.online = msg.get("online").getAsInt();
         case "chat" -> this.showChat(msg);
         case "system", "error" -> this.show(Segment.of(clean(msg.has("text") ? msg.get("text").getAsString() : ""), "error".equals(type) ? RED : GRAY));
         default -> {
         }
      }
   }

   private void signIn(WebSocket s, String serverId) {
      this.worker.execute(() -> {
         JsonObject auth = new JsonObject();
         auth.addProperty("type", "auth");
         auth.addProperty("name", this.platform.username());
         try {
            this.platform.signIn(auth, serverId);
         } catch (Exception e) {
            // offline/cracked account or Mojang unreachable: the relay lets us read but not send
            this.platform.log("couldn't prove the account: " + e);
            auth.addProperty("unverified", true);
            auth.addProperty("error", e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
         }
         s.sendText(auth.toString(), true);
      });
   }

   private void showChat(JsonObject msg) {
      String name = clean(msg.get("name").getAsString());
      String text = clean(msg.get("text").getAsString());
      String title = msg.has("title") && !msg.get("title").isJsonNull() ? clean(msg.get("title").getAsString()) : "";
      String tag = msg.has("tag") && !msg.get("tag").isJsonNull() ? clean(msg.get("tag").getAsString()) : "KeYZ";
      String client = msg.has("client") && !msg.get("client").isJsonNull() ? clean(msg.get("client").getAsString()) : "KeYZ Client";
      ++this.received;
      this.lastTag = tag;
      List<Segment> line = new ArrayList(prefix(tag));
      if (!title.isEmpty()) {
         line.add(new Segment("[" + title + "] ", titleColor(title), true, null));
      }
      String from = "";
      if (msg.has("mc") && !msg.get("mc").isJsonNull()) {
         from = msg.get("mc").getAsString();
         if (msg.has("loader") && !msg.get("loader").isJsonNull()) {
            from = from + " " + msg.get("loader").getAsString();
         }
      }
      line.add(new Segment(name, NAME_COLORS[Math.floorMod(name.toLowerCase().hashCode(), NAME_COLORS.length)], false,
         from.isEmpty() ? null : client + " on " + from));
      line.add(Segment.of(" » ", DARK_GRAY));
      line.add(Segment.of(text, WHITE));
      this.platform.show(line);
   }

   private static int titleColor(String title) {
      return switch (title.toUpperCase()) {
         case "DEV" -> RED;
         case "MOD", "STAFF" -> GOLD;
         default -> LIGHT_PURPLE;
      };
   }

   /** "[Tag] " in the tag's color: Global Chat, KeYZ, CPvP (KeYZCPvP), BFndr (BseFndr), Meteor, RshHack. */
   public static List<Segment> prefix(String tag) {
      int color = switch (tag.toUpperCase()) {
         case "GLOBAL CHAT" -> 0xF2C94C;
         case "KEYZ" -> 0x5BC8FF;
         case "CPVP" -> 0xA77BFF;
         case "BFNDR" -> 0x4CE38A;
         case "METEOR" -> 0x913DE2;
         case "RSHHACK" -> 0xFF5050;
         default -> GRAY;
      };
      return List.of(Segment.of("[", DARK_GRAY), new Segment(tag, color, true, null), Segment.of("] ", DARK_GRAY));
   }

   /** A line from global chat itself (status, errors), with our own tag in front. */
   private void show(Segment... parts) {
      List<Segment> line = new ArrayList(prefix(this.ownTag()));
      line.addAll(List.of(parts));
      this.platform.show(line);
   }

   /** No color codes or control characters from other people. */
   private static String clean(String s) {
      return s.replaceAll("§.?", "").replaceAll("\\p{Cntrl}", "");
   }

   private JsonObject hello() {
      JsonObject hello = new JsonObject();
      hello.addProperty("type", "hello");
      hello.addProperty("client", this.platform.clientName());
      hello.addProperty("version", this.platform.modVersion());
      hello.addProperty("mc", this.platform.minecraftVersion());
      hello.addProperty("loader", this.platform.loader());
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
         if (ChatCore.this.wanted && this.gen == ChatCore.this.generation) {
            ChatCore.this.socket = webSocket;
            ChatCore.this.lastError = null;
            webSocket.sendText(ChatCore.this.hello().toString(), true);
            webSocket.request(1L);
         } else {
            webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "not needed");
         }
      }

      @Override
      public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
         this.partial.append(data);
         if (last) {
            String text = this.partial.toString();
            this.partial.setLength(0);
            try {
               ChatCore.this.handle(webSocket, JsonParser.parseString(text).getAsJsonObject());
            } catch (Exception e) {
               ChatCore.this.platform.log("bad message: " + e);
            }
         }
         webSocket.request(1L);
         return null;
      }

      @Override
      public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
         this.dropped(webSocket, "closed " + statusCode);
         return null;
      }

      @Override
      public void onError(WebSocket webSocket, Throwable error) {
         this.dropped(webSocket, error.getClass().getSimpleName());
      }

      private void dropped(WebSocket webSocket, String why) {
         if (ChatCore.this.socket == webSocket) {
            ChatCore.this.socket = null;
            ChatCore.this.verified = false;
         }
         ChatCore.this.lastError = why;
         ChatCore.this.retry(this.gen);
      }
   }
}
