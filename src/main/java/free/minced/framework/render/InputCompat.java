package free.minced.framework.render;

import free.minced.mixin.accesors.IInput;
import free.minced.primary.IHolder;
import net.minecraft.world.phys.Vec2;

/**
 * Player movement input. Since 1.21.5 the input is one vector (before, two fields): x = sideways (left positive),
 * y = forward. "X"/"Sideways" and "Y"/"Forward" are the same values under the names callers use.
 */
public final class InputCompat implements IHolder {
    private InputCompat() {
    }

    private static Vec2 get() {
        if (mc.player == null || mc.player.input == null) return Vec2.ZERO;
        //? if >=1.21.5 {
        return mc.player.input.getMoveVector();
        //?} else
        /*return new Vec2(mc.player.input.leftImpulse, mc.player.input.forwardImpulse);*/
    }

    private static void set(float x, float y) {
        if (mc.player == null || mc.player.input == null) return;
        //? if >=1.21.5 {
        ((IInput) mc.player.input).setMovementVector(new Vec2(x, y));
        //?} else {
        /*mc.player.input.leftImpulse = x;
        mc.player.input.forwardImpulse = y;
        *///?}
    }

    public static float getMovementForward() {
        return get().y;
    }

    public static float getMovementSideways() {
        return get().x;
    }

    public static float getMovementX() {
        return get().x;
    }

    public static float getMovementY() {
        return get().y;
    }

    public static void setMovementX(float v) {
        set(v, get().y);
    }

    public static void setMovementY(float v) {
        set(get().x, v);
    }

    public static void setMovementForward(float v) {
        setMovementY(v);
    }

    public static void setMovementSideways(float v) {
        setMovementX(v);
    }
}
