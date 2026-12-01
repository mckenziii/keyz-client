package dev.keyz.globalchat.platform;

import dev.keyz.globalchat.GlobalChatMod;
import net.fabricmc.api.ClientModInitializer;

/** Fabric entrypoint (fabric.mod.json "client"). */
public class FabricEntry implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      GlobalChatMod.init();
   }
}
