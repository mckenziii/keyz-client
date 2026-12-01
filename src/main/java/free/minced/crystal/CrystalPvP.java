package free.minced.crystal;

import free.minced.Minced;
import free.minced.modules.Module;
import net.minecraft.client.MinecraftClient;

/** Shared bits the ported Respect crystal PvP code expects (it used Respect.mc / Respect.INSTANCE). */
public final class CrystalPvP {
    public static final MinecraftClient mc = MinecraftClient.getInstance();

    private CrystalPvP() {
    }

    public static <T extends Module> T module(Class<T> type) {
        return Minced.getInstance().getModuleHandler().get(type);
    }
}
