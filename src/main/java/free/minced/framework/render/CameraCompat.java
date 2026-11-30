package free.minced.framework.render;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/** Camera position helper; Camera.getPos() became getCameraPos() in Yarn 1.21.11. */
public final class CameraCompat {
    private CameraCompat() {
    }

    public static Vec3d getPos(Object camera) {
        return camera instanceof Camera c ? c.getCameraPos() : Vec3d.ZERO;
    }
}
