package free.minced.modules.impl.render;

import free.minced.Minced;
import free.minced.compat.Compat;
import free.minced.modules.Module;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * What the render mixins (free.minced.mixin.render) ask the render modules. Kept outside the mixin package, which
 * may only hold mixin classes. Every query is false/vanilla until KeYZ has loaded its modules.
 */
public final class RenderHooks {
    private RenderHooks() {
    }

    private static <T extends Module> T module(Class<T> type) {
        try {
            return Minced.getInstance().getModuleHandler().get(type);
        } catch (RuntimeException notLoadedYet) {
            return null;
        }
    }

    private static boolean on(Class<? extends Module> type) {
        Module module = module(type);
        return module != null && module.isEnabled();
    }

    // ---- first-person items (SwingAnimations, ViewModel) ----

    /** Does KeYZ draw this first-person item itself (maps stay vanilla)? */
    public static boolean customFirstPerson(ItemStack item) {
        if (Compat.isEmpty(item) || item.getItem() == Items.FILLED_MAP) return false;
        return on(SwingAnimations.class) || on(ViewModel.class);
    }

    public static SwingAnimations swingAnimations() {
        return module(SwingAnimations.class);
    }

    /** Swing duration in ticks, or -1 for vanilla's. */
    public static int swingDuration() {
        SwingAnimations swing = module(SwingAnimations.class);
        return swing == null ? -1 : swing.swingDuration();
    }

    // ---- ItemPhysic, FullBright ----

    public static boolean itemPhysic() {
        return on(ItemPhysic.class);
    }

    /** The gamma the lightmap is computed with: FullBright raises it past the slider's maximum of 1. */
    public static float gamma(float vanilla) {
        FullBright fullBright = module(FullBright.class);
        if (fullBright == null || !fullBright.isEnabled()) return vanilla;
        return Math.max(vanilla, fullBright.brightness.getValue().floatValue());
    }

    // ---- NoRender ----

    private static NoRender noRender() {
        return module(NoRender.class);
    }

    public static boolean noFireOverlay() {
        NoRender n = noRender();
        return n != null && n.canRemoveFireOverlay();
    }

    public static boolean noWaterOverlay() {
        NoRender n = noRender();
        return n != null && n.canRemoveWaterOverlay();
    }

    public static boolean noBlockOverlay() {
        NoRender n = noRender();
        return n != null && n.canRemoveBlockOverlay();
    }

    public static boolean noScoreboard() {
        NoRender n = noRender();
        return n != null && n.canRemoveScoreBoard();
    }

    public static boolean noHurtCam() {
        NoRender n = noRender();
        return n != null && n.canRemoveHurtCam();
    }
}
