package dev.keyz.globalchat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.keyz.globalchat.core.ChatCore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import dev.keyz.globalchat.platform.Loader;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Global Chat on Fabric: KeYZ global chat for anyone, on its own or next to any client. ",message" talks, "," shows
 * who's online, ",off" / ",on" switch it (remembered in config/global-chat.json).
 * <p>
 * With Meteor it's also a Meteor addon (dev.keyz.globalchat.meteor: a global-chat module) and you show as [Meteor];
 * with RusherHack you show as [RshHack]. With KeYZ Client, KeYZCPvP or BseFndr installed it does nothing: those
 * already run this chat and handle "," themselves.
 */
public final class GlobalChatMod {
   public static final Logger LOGGER = LoggerFactory.getLogger("Global Chat");
   private static ChatCore core;
   private static boolean coreMade;
   /** Set by the Meteor addon part once its module is in Meteor (read by ChatTest). */
   public static volatile boolean meteorModuleAdded;
   /** Whether that module is on (read by ChatTest, which mustn't touch Meteor's classes itself). */
   public static volatile java.util.function.BooleanSupplier meteorModuleActive;

   private static boolean started;

   /** Starts Global Chat: Fabric's entrypoint, or the end of game startup on Forge/NeoForge (platform.Loader). */
   public static synchronized void init() {
      if (started) {
         return;
      }
      started = true;
      ChatCore chat = core();
      if (chat != null && loadEnabled()) {
         chat.start();
         // live test (-Dglobalchat.say or config/global-chat-say.txt): typed for you once connected
         chat.sayWhenReady(Loader.configDir(), (text) -> MinecraftClient.getInstance().execute(() -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
               mc.player.networkHandler.sendChatMessage(text);
            } else {
               chat.onChatInput(text);
            }
         }));
      }
   }

   /**
    * The chat, made on first use (this entrypoint or Meteor's, whichever runs first). Null when a client that already
    * runs global chat is installed.
    */
   public static synchronized ChatCore core() {
      if (!coreMade) {
         coreMade = true;
         String host = hostClient();
         if (host != null) {
            LOGGER.info("{} is installed and runs global chat itself, so Global Chat stays out of the way.", host);
         } else {
            core = new ChatCore(new FabricPlatform());
         }
      }
      return core;
   }

   /** KeYZ Client, KeYZCPvP or BseFndr (also inside the BseFndr plugins) already run this chat. */
   public static String hostClient() {
      for (String id : new String[]{"keyz-client", "keyz_client", "keyzcpvp", "bsefndr"}) {
         if (Loader.isModLoaded(id)) {
            return Loader.modName(id);
         }
      }
      return null;
   }

   /** "Global Chat", or with the client it's used in: the relay tags those [Meteor] / [RshHack]. */
   public static String clientName() {
      if (Loader.isModLoaded("meteor-client")) {
         return "Global Chat (Meteor Client)";
      }
      if (Loader.isModLoaded("rusherhack")) {
         return "Global Chat (RusherHack)";
      }
      return "Global Chat";
   }

   private static Path configFile() {
      return Loader.configDir().resolve("global-chat.json");
   }

   static boolean loadEnabled() {
      try {
         Path file = configFile();
         if (Files.exists(file)) {
            JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            return !json.has("enabled") || json.get("enabled").getAsBoolean();
         }
      } catch (Exception e) {
         LOGGER.warn("couldn't read {}: {}", configFile(), e.toString());
      }
      return true; // on unless switched off
   }

   static void saveEnabled(boolean enabled) {
      try {
         JsonObject json = new JsonObject();
         json.addProperty("enabled", enabled);
         Files.createDirectories(configFile().getParent());
         Files.writeString(configFile(), json.toString());
      } catch (Exception e) {
         LOGGER.warn("couldn't save {}: {}", configFile(), e.toString());
      }
   }

   /** The game side of the chat, with Minecraft's (Yarn) names (remapped for Forge/NeoForge). */
   private static final class FabricPlatform implements ChatCore.Platform {
      private final MinecraftClient mc = MinecraftClient.getInstance();

      public String clientName() {
         return GlobalChatMod.clientName();
      }

      public String modVersion() {
         return Loader.modVersion();
      }

      public String minecraftVersion() {
         return SharedConstants.getGameVersion().name();
      }

      public String loader() {
         return Loader.NAME;
      }

      public String username() {
         Session session = this.mc.getSession();
         return session == null ? null : session.getUsername();
      }

      /** Signs the relay's challenge with our Mojang chat key and adds our Mojang-signed profile. The key stays here. */
      public void signIn(JsonObject auth, String serverId) throws Exception {
         Session session = this.mc.getSession();
         UUID id = session.getUuidOrNull();
         if (id == null) {
            throw new IllegalStateException("no account id");
         }
         var profileKeys = this.mc.getProfileKeys(); // null for offline accounts
         if (profileKeys == null) {
            throw new IllegalStateException("no Mojang chat key (offline account?)");
         }
         net.minecraft.network.encryption.PlayerKeyPair keys = profileKeys.fetchKeyPair().get(15L, TimeUnit.SECONDS)
            .orElseThrow(() -> new IllegalStateException("no Mojang chat key (offline account?)"));
         var certificate = keys.publicKey().data();
         java.security.Signature signer = java.security.Signature.getInstance("SHA256withRSA");
         signer.initSign(keys.privateKey());
         signer.update(serverId.getBytes(java.nio.charset.StandardCharsets.UTF_8));
         var profile = this.mc.getApiServices().sessionService().fetchProfile(id, true);
         if (profile == null) {
            throw new IllegalStateException("couldn't fetch your signed profile");
         }
         com.mojang.authlib.properties.Property textures = profile.profile().properties().get("textures").stream()
            .filter((p) -> p.signature() != null).findFirst()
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
      }

      public void show(List<ChatCore.Segment> line) {
         MutableText out = Text.empty();
         for (ChatCore.Segment s : line) {
            out.append(Text.literal(s.text()).styled((style) -> {
               style = style.withColor(s.color()).withBold(s.bold());
               return s.hover() == null ? style : style.withHoverEvent(new HoverEvent.ShowText(Text.literal(s.hover())));
            }));
         }
         this.mc.execute(() -> {
            if (this.mc.inGameHud != null) {
               this.mc.inGameHud.getChatHud().addMessage(out);
            }
         });
      }

      public void saveEnabled(boolean enabled) {
         GlobalChatMod.saveEnabled(enabled);
      }

      public void log(String message) {
         LOGGER.info(message);
      }
   }
}
