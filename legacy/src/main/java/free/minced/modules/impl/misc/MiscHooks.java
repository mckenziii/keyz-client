package free.minced.modules.impl.misc;

import free.minced.Minced;
import free.minced.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

/**
 * What the game hooks in free.minced.mixin.misc ask the misc modules. Mixin packages can't hold other classes, so
 * the logic lives here. Every lookup is safe before KeYZ has started (the game draws text and asks for its brand
 * while it's still loading) and for modules a version doesn't have.
 */
public final class MiscHooks {
    private static NameProtect nameProtect;
    private static FreeCam freeCam;
    private static Optimization optimization;
    private static NoPush noPush;

    private MiscHooks() {
    }

    /** The module, or null if KeYZ isn't up yet or the module doesn't exist on this version. */
    public static <T extends Module> T module(Class<T> type) {
        Minced minced = Minced.getInstance();
        if (minced == null || minced.getModuleHandler() == null) return null;
        try {
            return minced.getModuleHandler().get(type);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Is the module there and on? */
    public static boolean enabled(Class<? extends Module> type) {
        Module module = module(type);
        return module != null && module.isEnabled();
    }

    public static NameProtect nameProtect() {
        if (nameProtect == null) nameProtect = module(NameProtect.class);
        return nameProtect;
    }

    public static Optimization optimization() {
        if (optimization == null) optimization = module(Optimization.class);
        return optimization;
    }

    /** FreeCam's camera entity while the world is drawn from it, else null. */
    public static Entity freeCamera() {
        if (freeCam == null) freeCam = module(FreeCam.class);
        return freeCam == null ? null : freeCam.getCamera();
    }

    /** Is NoPush on with this source ("Blocks", "Water", "Entities") ticked? */
    public static boolean noPush(String source) {
        if (noPush == null) noPush = module(NoPush.class);
        return noPush != null && noPush.isEnabled() && noPush.getRemoveFrom().get(source).isEnabled();
    }

    /** NoPush for this entity: only you are kept from being pushed. */
    public static boolean noPush(Entity entity, String source) {
        return entity != null && entity == MinecraftClient.getInstance().player && noPush(source);
    }
}
