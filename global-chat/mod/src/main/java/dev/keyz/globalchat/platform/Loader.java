package dev.keyz.globalchat.platform;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric version of the loader layer. Forge and NeoForge have their own (loaders/forge, loaders/neoforge). */
public final class Loader {
   public static final String NAME = "Fabric";

   private Loader() {
   }

   public static boolean isModLoaded(String id) {
      return FabricLoader.getInstance().isModLoaded(id);
   }

   public static String modName(String id) {
      return FabricLoader.getInstance().getModContainer(id).map((c) -> c.getMetadata().getName()).orElse(id);
   }

   public static Path configDir() {
      return FabricLoader.getInstance().getConfigDir();
   }

   public static String modVersion() {
      return FabricLoader.getInstance().getModContainer("keyz-global-chat")
         .map((c) -> c.getMetadata().getVersion().getFriendlyString()).orElse("1.0.1");
   }

   /** End of the game's startup (ClientInitMixin). Fabric starts Global Chat from FabricEntry instead. */
   public static void onClientConstructed() {
   }
}
