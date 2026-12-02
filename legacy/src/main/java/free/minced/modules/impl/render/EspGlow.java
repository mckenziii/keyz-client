package free.minced.modules.impl.render;

import free.minced.Minced;
import net.minecraft.entity.Entity;

/**
 * Glow outlines for PlayerESP and MobESP: Minecraft's entity outline (the glowing effect on 1.12.2, the spectator
 * outline pass on 1.8.9) drawn around the entities this class picks, in its colour. MixinWorldRendererGlow and
 * MixinEntityRendererGlow (free.minced.mixin.render) ask this class for both.
 */
public final class EspGlow {
    private static PlayerESP playerESP;
    private static MobESP mobESP;

    private EspGlow() {
    }

    /** RGB outline colour for this entity, or -1 if no ESP outlines it. */
    public static int color(Entity entity) {
        if (playerESP == null) {
            try {
                mobESP = Minced.getInstance().getModuleHandler().get(MobESP.class);
                playerESP = Minced.getInstance().getModuleHandler().get(PlayerESP.class);
            } catch (RuntimeException notLoadedYet) {
                return -1;
            }
        }
        if (playerESP.isEnabled()) {
            int c = playerESP.glowColor(entity);
            if (c != -1) return c;
        }
        if (mobESP.isEnabled()) return mobESP.glowColor(entity);
        return -1;
    }
}
