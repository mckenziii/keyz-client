package free.minced.crystal.util;

import free.minced.compat.Compat;

import free.minced.crystal.CrystalPvP;

/** The parts of Respect's RenderUtils the crystal modules use. */
public final class RenderUtils {
    private RenderUtils() {
    }

    public static float tickProgress() {
        return Compat.partialTick(true);
    }
}
