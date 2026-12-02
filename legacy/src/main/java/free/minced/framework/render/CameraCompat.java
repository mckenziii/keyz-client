package free.minced.framework.render;

import free.minced.compat.Compat;
import net.minecraft.util.math.Vec3d;

/** The camera position world drawing is relative to (old Minecraft: the camera entity's drawn feet position). */
public final class CameraCompat {
    private CameraCompat() {
    }

    public static Vec3d getPos(Object camera) {
        return Compat.cameraPos();
    }

    public static Vec3d getPos() {
        return Compat.cameraPos();
    }
}
