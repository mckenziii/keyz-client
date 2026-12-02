package dev.keyz.globalchat.platform;

import dev.keyz.globalchat.GlobalChatMod;
import java.nio.file.Path;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge version of the loader layer (same methods as the Fabric one in ../src/main/java). */
public final class Loader {
   public static final String NAME = "Forge";
   public static final String MOD_ID = "keyz_global_chat";

   private Loader() {
   }

   public static boolean isModLoaded(String id) {
      ModList list = ModList.get();
      return list != null && list.isLoaded(id);
   }

   public static String modName(String id) {
      ModList list = ModList.get();
      return list == null ? id : list.getModContainerById(id).map((c) -> c.getModInfo().getDisplayName()).orElse(id);
   }

   public static Path configDir() {
      return FMLPaths.CONFIGDIR.get();
   }

   public static String modVersion() {
      ModList list = ModList.get();
      return list == null ? "1.0.1" : list.getModContainerById(MOD_ID).map((c) -> c.getModInfo().getVersion().toString()).orElse("1.0.1");
   }

   /** End of the game's startup (ClientInitMixin): Forge has no Fabric-style client entrypoint, so Global Chat starts here. */
   public static void onClientConstructed() {
      GlobalChatMod.init();
   }
}
