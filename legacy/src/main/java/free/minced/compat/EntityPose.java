package free.minced.compat;

/** Modern Minecraft's entity poses; old versions only have standing, sneaking, sleeping and (1.9+) elytra flying. */
public enum EntityPose {
    STANDING,
    FALL_FLYING,
    SLEEPING,
    SWIMMING,
    SPIN_ATTACK,
    CROUCHING,
    LONG_JUMPING,
    DYING
}
