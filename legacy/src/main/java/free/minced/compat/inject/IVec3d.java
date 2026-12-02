package free.minced.compat.inject;

import net.minecraft.util.math.Vec3d;

/** Modern Minecraft's Vec3d methods on old Minecraft (see {@link IEntity}). */
public interface IVec3d {
    default Vec3d keyz$vec() {
        return (Vec3d) (Object) this;
    }

    default double getX() { return keyz$vec().x; }
    default double getY() { return keyz$vec().y; }
    default double getZ() { return keyz$vec().z; }
    default Vec3d negate() { return new Vec3d(-keyz$vec().x, -keyz$vec().y, -keyz$vec().z); }
    default double lengthSquared() { return keyz$vec().x * keyz$vec().x + keyz$vec().y * keyz$vec().y + keyz$vec().z * keyz$vec().z; }
    default double horizontalLength() { return Math.sqrt(keyz$vec().x * keyz$vec().x + keyz$vec().z * keyz$vec().z); }
    default double horizontalLengthSquared() { return keyz$vec().x * keyz$vec().x + keyz$vec().z * keyz$vec().z; }
    default Vec3d multiply(double x, double y, double z) { return new Vec3d(keyz$vec().x * x, keyz$vec().y * y, keyz$vec().z * z); }
    //? if <1.12 {
    /*default Vec3d multiply(double value) { return new Vec3d(keyz$vec().x * value, keyz$vec().y * value, keyz$vec().z * value); }
    *///?}
    default Vec3d withY(double y) { return new Vec3d(keyz$vec().x, y, keyz$vec().z); }
    default Vec3d lerp(Vec3d to, double delta) {
        return new Vec3d(keyz$vec().x + (to.x - keyz$vec().x) * delta, keyz$vec().y + (to.y - keyz$vec().y) * delta, keyz$vec().z + (to.z - keyz$vec().z) * delta);
    }
}
