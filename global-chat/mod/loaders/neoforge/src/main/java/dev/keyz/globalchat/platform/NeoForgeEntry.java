package dev.keyz.globalchat.platform;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** Lets NeoForge find the mod (client only). Global Chat itself starts from Loader.onClientConstructed. */
@Mod(value = Loader.MOD_ID, dist = Dist.CLIENT)
public class NeoForgeEntry {
   public NeoForgeEntry() {
   }
}
