package free.minced.framework.render;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import java.lang.reflect.Field;

/**
 * Compatibility shim for accessing Camera position in Yarn 1.21.11+.
 * Camera.getPos() was removed; the pos field is private.
 */
public final class CameraCompat {
    private static Field posField;

    static {
        try {
            posField = Camera.class.getDeclaredField("pos");
            posField.setAccessible(true);
        } catch (Throwable ignored) {
            posField = null;
        }
    }

    public static Vec3d getPos(Object camera) {
        if (posField != null) {
            try {
                return (Vec3d) posField.get(camera);
            } catch (Throwable ignored) {}
        }
        return Vec3d.ZERO;
    }
}
