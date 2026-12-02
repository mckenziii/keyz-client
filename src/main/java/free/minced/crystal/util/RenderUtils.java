package free.minced.crystal.util;

import free.minced.crystal.CrystalPvP;

/** The parts of Respect's RenderUtils the crystal modules use. */
public final class RenderUtils {
    private RenderUtils() {
    }

    public static float tickProgress() {
        return CrystalPvP.mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }
}
