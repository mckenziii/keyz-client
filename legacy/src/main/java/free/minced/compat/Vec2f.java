package free.minced.compat;

/** A pair of floats (modern Minecraft's Vec2f; 1.8 has none). */
public final class Vec2f {
    public static final Vec2f ZERO = new Vec2f(0.0F, 0.0F);
    public final float x;
    public final float y;

    public Vec2f(float x, float y) {
        this.x = x;
        this.y = y;
    }
}
