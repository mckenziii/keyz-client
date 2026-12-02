package free.minced.framework.render;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

/** Camera position helper; Camera.getPos() became getCameraPos() in Yarn 1.21.11. */
public final class CameraCompat {
    private CameraCompat() {
    }

    public static Vec3 getPos(Object camera) {
        return camera instanceof Camera c ? c.position() : Vec3.ZERO;
    }
}
