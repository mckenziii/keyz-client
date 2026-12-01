package free.minced.platform;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** Lets NeoForge find the mod (client only). KeYZ itself starts from Platform.onClientConstructed (end of game startup). */
@Mod(value = Platform.MOD_ID, dist = Dist.CLIENT)
public class NeoForgeEntry {
    public NeoForgeEntry() {
    }
}
