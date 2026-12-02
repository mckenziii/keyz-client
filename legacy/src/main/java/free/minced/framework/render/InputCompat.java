package free.minced.framework.render;

import free.minced.primary.IHolder;
import free.minced.compat.Vec2f;

/**
 * Player movement input. Since 1.21.5 the input is one vector (before, two fields): x = sideways (left positive),
 * y = forward. "X"/"Sideways" and "Y"/"Forward" are the same values under the names callers use.
 */
public final class InputCompat implements IHolder {
    private InputCompat() {
    }

    private static Vec2f get() {
        if (mc.player == null || mc.player.input == null) return Vec2f.ZERO;
        return new Vec2f(mc.player.input.movementSideways, mc.player.input.movementForward);
    }

    private static void set(float x, float y) {
        if (mc.player == null || mc.player.input == null) return;
        mc.player.input.movementSideways = x;
        mc.player.input.movementForward = y;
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
