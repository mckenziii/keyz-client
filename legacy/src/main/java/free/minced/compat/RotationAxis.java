package free.minced.compat;

import org.joml.Quaternionf;

/** Modern Minecraft's rotation helpers: a rotation around one axis as a quaternion. */
@FunctionalInterface
public interface RotationAxis {
    RotationAxis NEGATIVE_X = rad -> new Quaternionf().rotationX(-rad);
    RotationAxis POSITIVE_X = rad -> new Quaternionf().rotationX(rad);
    RotationAxis NEGATIVE_Y = rad -> new Quaternionf().rotationY(-rad);
    RotationAxis POSITIVE_Y = rad -> new Quaternionf().rotationY(rad);
    RotationAxis NEGATIVE_Z = rad -> new Quaternionf().rotationZ(-rad);
    RotationAxis POSITIVE_Z = rad -> new Quaternionf().rotationZ(rad);

    Quaternionf rotation(float radians);

    default Quaternionf rotationDegrees(float degrees) {
        return this.rotation((float) Math.toRadians(degrees));
    }
}
