package free.minced.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
//? if <1.21.5 {
/*import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
*///?}

/**
 * How far an entity has fallen. In Minecraft 1.21.2-1.21.4 the game only counts this on the server for players, so
 * the client's own value stays 0; there KeYZ counts the local player's fall itself (crit timing, Fall totem, Flight).
 */
public final class FallDistance {
    //? if <1.21.5 {
    /*private static double tracked;

    /^* Called at the end of every local player tick. ^/
    public static void update(LocalPlayer player) {
        if (player.onGround() || player.getAbilities().flying || player.isInWater() || player.onClimbable() || player.isPassenger()
                || player.hasEffect(MobEffects.SLOW_FALLING) || player.hasEffect(MobEffects.LEVITATION)) {
            tracked = 0;
        } else if (player.getY() < player.yo) {
            tracked += player.yo - player.getY();
        }
    }
    *///?}

    private FallDistance() {
    }

    public static double of(Entity entity) {
        //? if >=1.21.5 {
        return entity.fallDistance;
        //?} else
        /*return entity == Minecraft.getInstance().player ? Math.max(entity.fallDistance, tracked) : entity.fallDistance;*/
    }
}
