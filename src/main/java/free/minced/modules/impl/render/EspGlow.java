package free.minced.modules.impl.render;

import free.minced.Minced;
import net.minecraft.world.entity.Entity;

/**
 * Glow outlines for PlayerESP and MobESP. Minecraft draws its glowing-effect outline around any entity
 * {@code MinecraftClient.hasOutline} says yes to, in the colour {@code Entity.getTeamColorValue} gives;
 * MixinMinecraftClient and MixinEntityRenderer ask this class for both.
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
