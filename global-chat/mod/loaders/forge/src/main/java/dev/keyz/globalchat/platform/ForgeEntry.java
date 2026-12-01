package dev.keyz.globalchat.platform;

import net.minecraftforge.fml.common.Mod;

/** Lets Forge find the mod. Global Chat itself starts from Loader.onClientConstructed (end of game startup). */
@Mod(Loader.MOD_ID)
public class ForgeEntry {
   public ForgeEntry() {
   }
}
