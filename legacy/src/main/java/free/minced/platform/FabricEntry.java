package free.minced.platform;

import free.minced.Minced;
import net.fabricmc.api.ModInitializer;

/** Fabric entrypoint (fabric.mod.json "main"): starts KeYZ Client. */
public class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        Minced.getInstance().onInitialize();
    }
}
