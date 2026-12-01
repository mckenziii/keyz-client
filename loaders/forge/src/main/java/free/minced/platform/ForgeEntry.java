package free.minced.platform;

import net.minecraftforge.fml.common.Mod;

/** Lets Forge find the mod. KeYZ itself starts from Platform.onClientConstructed (end of game startup). */
@Mod(Platform.MOD_ID)
public class ForgeEntry {
    public ForgeEntry() {
    }
}
