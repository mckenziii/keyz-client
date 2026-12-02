package free.minced.compat;

import org.joml.Matrix4f;

/**
 * The GUI transform stack KeYZ draws with, with modern Minecraft's 2D method names (see the modern builds). On old
 * Minecraft it wraps KeYZ's own {@link MatrixStack} from the {@link DrawContext}.
 */
public final class GuiMatrix {
    private final MatrixStack stack;

    private GuiMatrix(MatrixStack stack) {
        this.stack = stack;
    }

    /** The GUI transform stack of a draw context. */
    public static GuiMatrix of(DrawContext graphics) {
        return new GuiMatrix(graphics.getMatrices());
    }

    public GuiMatrix pushMatrix() {
        this.stack.push();
        return this;
    }

    public GuiMatrix popMatrix() {
        this.stack.pop();
        return this;
    }

    public GuiMatrix translate(float x, float y) {
        this.stack.translate(x, y, 0.0F);
        return this;
    }

    public GuiMatrix scale(float x, float y) {
        this.stack.scale(x, y, 1.0F);
        return this;
    }

    /** Turns by {@code radians} around the screen's z axis. */
    public GuiMatrix rotate(float radians) {
        this.stack.multiply(RotationAxis.POSITIVE_Z.rotation(radians));
        return this;
    }

    // The current transform as a 2D affine matrix: x' = m00*x + m10*y + m20, y' = m01*x + m11*y + m21.

    private Matrix4f top() { return this.stack.peek().getPositionMatrix(); }
    public float m00() { return this.top().m00(); }
    public float m01() { return this.top().m01(); }
    public float m10() { return this.top().m10(); }
    public float m11() { return this.top().m11(); }
    public float m20() { return this.top().m30(); }
    public float m21() { return this.top().m31(); }
}
