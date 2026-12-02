package free.minced.compat;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Modern Minecraft's MathHelper/Vec3d/BlockPos helpers that old versions lack. */
public final class MathUtil {
    private MathUtil() {
    }

    public static final float RADIANS_PER_DEGREE = (float) (Math.PI / 180.0);
    public static final float DEGREES_PER_RADIAN = (float) (180.0 / Math.PI);

    public static double lerp(double delta, double start, double end) {
        return start + delta * (end - start);
    }

    public static float lerp(float delta, float start, float end) {
        return start + delta * (end - start);
    }

    public static float lerpAngleDegrees(float delta, float start, float end) {
        return start + delta * MathHelper.wrapDegrees(end - start);
    }

    public static Vec3d ofCenter(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    public static Vec3d ofBottomCenter(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
    }

    public static BlockPos ofFloored(double x, double y, double z) {
        return new BlockPos(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z));
    }

    public static BlockPos ofFloored(Vec3d pos) {
        return ofFloored(pos.x, pos.y, pos.z);
    }
}
