package dev.keyz.globalchat.rusherhack;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.keyz.globalchat.core.ChatCore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.events.client.EventUpdate;
import org.rusherhack.client.api.events.client.chat.EventChatMessage;
import org.rusherhack.client.api.feature.module.ModuleCategory;
import org.rusherhack.client.api.feature.module.ToggleableModule;
import org.rusherhack.client.api.plugin.Plugin;
import org.rusherhack.core.event.listener.EventListener;
import org.rusherhack.core.event.subscribe.Subscribe;

/**
 * Global Chat as a RusherHack plugin: ",message" talks in KeYZ global chat (you show as [RshHack]), "," shows who's
 * online, ",off" / ",on" switch it; also a GlobalChat module in RusherHack's Chat category.
 * <p>
 * Steps aside when KeYZ Client, KeYZCPvP, BseFndr (with its RusherHack plugin) or the Global Chat mod is installed:
 * those run the chat already, and two of them would show and send everything twice.
 */
public class GlobalChatPlugin extends Plugin {
   private ChatCore chat;
   private GlobalChatModule module;

   @Override
   public void onLoad() {
      FabricLoader loader = FabricLoader.getInstance();
      for (String id : new String[]{"keyz-client", "keyz_client", "keyzcpvp", "bsefndr", "keyz-global-chat"}) {
         if (loader.isModLoaded(id)) {
            this.getLogger().info(id + " is installed and runs global chat, so the Global Chat plugin stays out of the way.");
            return;
         }
      }
      this.chat = new ChatCore(new RusherPlatform());
      this.module = new GlobalChatModule(this.chat);
      RusherHackAPI.getModuleManager().registerFeature(this.module);
      RusherHackAPI.getEventBus().subscribe(new Listener());
      if (loadEnabled()) {
         this.chat.start();
         // live test (-Dglobalchat.say or config/global-chat-say.txt): through RusherHack's own chat event, like typing it
         this.chat.sayWhenReady(FabricLoader.getInstance().getConfigDir(), (text) -> Minecraft.getInstance().execute(() -> {
            EventChatMessage event = new EventChatMessage(text);
            RusherHackAPI.getEventBus().post(event);
            this.getLogger().info("live test: chat event " + (event.isCancelled() ? "handled by Global Chat" : "NOT handled"));
         }));
      }
      this.getLogger().info("Global Chat loaded");
   }

   @Override
   public void onUnload() {
      if (this.chat != null) {
         this.chat.stop();
      }
   }

   /** ",..." typed in chat (before the game signs and sends it) and the once-a-tick bits. */
   public final class Listener implements EventListener {
      @Subscribe
      public void onChat(EventChatMessage event) {
         String message = event.getMessage();
         if (message != null && ChatCore.isGlobalChatInput(message)) {
            GlobalChatPlugin.this.chat.onChatInput(message);
            event.setCancelled(true);
         }
      }

      @Subscribe
      public void onUpdate(EventUpdate event) {
         Minecraft mc = Minecraft.getInstance();
         GlobalChatPlugin.this.chat.onTick(mc.player != null);
         GlobalChatPlugin.this.module.follow();
      }

      @Override
      public boolean isListening() {
         return true;
      }
   }

   /** On = connected and ",message" working; follows ",on" / ",off" typed in chat. */
   public static final class GlobalChatModule extends ToggleableModule {
      private final ChatCore chat;

      GlobalChatModule(ChatCore chat) {
         super("GlobalChat", "KeYZ global chat: type ,message to talk with everyone on Global Chat, KeYZ Client and BseFndr, on any server. You show as [RshHack].",
            ModuleCategory.CHAT);
         this.chat = chat;
      }

      @Override
      public void onEnable() {
         if (!this.chat.isWanted()) {
            this.chat.setEnabled(true);
         }
      }

      @Override
      public void onDisable() {
         if (this.chat.isWanted()) {
            this.chat.setEnabled(false);
         }
      }

      void follow() {
         if (this.isToggled() != this.chat.isWanted()) {
            this.setToggled(this.chat.isWanted());
         }
      }
   }

   // ---------------------------------------------------------------- settings file (shared with the Fabric mod)

   private static Path configFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("global-chat.json");
   }

   static boolean loadEnabled() {
      try {
         if (Files.exists(configFile())) {
            JsonObject json = JsonParser.parseString(Files.readString(configFile())).getAsJsonObject();
            return !json.has("enabled") || json.get("enabled").getAsBoolean();
         }
      } catch (Exception ignored) {
      }
      return true;
   }

   /** The game side of the chat, with Minecraft's (Mojang) names. */
   private final class RusherPlatform implements ChatCore.Platform {
      public String clientName() {
         return "Global Chat (RusherHack)";
      }

      public String modVersion() {
         return "1.0";
      }

      public String minecraftVersion() {
         return SharedConstants.getCurrentVersion().name();
      }

      public String loader() {
         return "Fabric";
      }

      public String username() {
         User user = Minecraft.getInstance().getUser();
         return user == null ? null : user.getName();
      }

      /**
       * The game's own chat-key manager, read from Minecraft's field instead of getProfileKeyPairManager(): No Chat
       * Reports makes that getter return an empty manager whenever you're not on a server that wants signed chat, which
       * looked like an offline account. Found by type, so it works with any mappings. Only signs the relay's challenge,
       * never server chat, so No Chat Reports keeps doing its job.
       */
      private static net.minecraft.client.multiplayer.ProfileKeyPairManager profileKeys(Minecraft mc) {
         for (java.lang.reflect.Field field : Minecraft.class.getDeclaredFields()) {
            if (net.minecraft.client.multiplayer.ProfileKeyPairManager.class.isAssignableFrom(field.getType())
               && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
               try {
                  field.setAccessible(true);
                  if (field.get(mc) instanceof net.minecraft.client.multiplayer.ProfileKeyPairManager keys) {
                     return keys;
                  }
               } catch (ReflectiveOperationException | RuntimeException ignored) {
                  // fall back to the getter
               }
            }
         }
         return mc.getProfileKeyPairManager();
      }

      /**
       * Our Mojang chat key: from the game's own key manager, or, when that has none, straight from Mojang with this
       * game's login. That's the same request the game makes at startup, and the login and key only ever go to
       * Mojang. Needed because in big modpacks the game's own manager can be the empty one even on a real account.
       */
      private static net.minecraft.world.entity.player.ProfileKeyPair chatKey(Minecraft mc, UUID id) throws Exception {
         var game = profileKeys(mc);
         if (game != null) {
            var pair = game.prepareKeyPair().get(15L, TimeUnit.SECONDS);
            if (pair.isPresent()) {
               return pair.get();
            }
         }
         String token = mc.getUser().getAccessToken();
         if (token == null || token.isBlank()) {
            throw new IllegalStateException("no Mojang chat key (offline account?)");
         }
         var api = new com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService(mc.getProxy()).createUserApiService(token);
         return new net.minecraft.client.multiplayer.AccountProfileKeyPairManager(api, id, mc.gameDirectory.toPath()).prepareKeyPair()
            .get(15L, TimeUnit.SECONDS)
            .orElseThrow(() -> new IllegalStateException("no Mojang chat key (offline account?)"));
      }

      /** Signs the relay's challenge with our Mojang chat key and adds our Mojang-signed profile. The key stays here. */
      public void signIn(JsonObject auth, String serverId) throws Exception {
         Minecraft mc = Minecraft.getInstance();
         UUID id = mc.getUser().getProfileId();
         if (id == null) {
            throw new IllegalStateException("no account id");
         }
         var keys = chatKey(mc, id);
         var certificate = keys.publicKey().data();
         java.security.Signature signer = java.security.Signature.getInstance("SHA256withRSA");
         signer.initSign(keys.privateKey());
         signer.update(serverId.getBytes(java.nio.charset.StandardCharsets.UTF_8));
         var profile = mc.services().sessionService().fetchProfile(id, true);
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
         MutableComponent out = Component.empty();
         for (ChatCore.Segment s : line) {
            out.append(Component.literal(s.text()).withStyle((style) -> {
               style = style.withColor(s.color()).withBold(s.bold());
               return s.hover() == null ? style : style.withHoverEvent(new HoverEvent.ShowText(Component.literal(s.hover())));
            }));
         }
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> {
            if (mc.gui != null) {
               mc.gui.getChat().addMessage(out);
            }
         });
      }

      public void saveEnabled(boolean enabled) {
         try {
            JsonObject json = new JsonObject();
            json.addProperty("enabled", enabled);
            Files.createDirectories(configFile().getParent());
            Files.writeString(configFile(), json.toString());
         } catch (Exception e) {
            GlobalChatPlugin.this.getLogger().warn("couldn't save " + configFile() + ": " + e);
         }
      }

      public void log(String message) {
         GlobalChatPlugin.this.getLogger().info(message);
      }
   }
}
