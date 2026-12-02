package free.minced.compat;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * Modern Minecraft's transform stack, which KeYZ draws with. Old Minecraft transforms with OpenGL's own matrix
 * stack instead; {@link #applyToGl()} multiplies this stack's top onto it, for drawing with vanilla renderers.
 */
public final class MatrixStack {
    private final Deque<Entry> stack = new ArrayDeque<>();
    private static final FloatBuffer GL_BUFFER = BufferUtils.createFloatBuffer(16);

    public MatrixStack() {
        this.stack.addLast(new Entry(new Matrix4f(), new Matrix3f()));
    }

    public static final class Entry {
        private final Matrix4f position;
        private final Matrix3f normal;

        Entry(Matrix4f position, Matrix3f normal) {
            this.position = position;
            this.normal = normal;
        }

        public Matrix4f getPositionMatrix() {
            return this.position;
        }

        public Matrix3f getNormalMatrix() {
            return this.normal;
        }
    }

    public void push() {
        Entry top = this.stack.getLast();
        this.stack.addLast(new Entry(new Matrix4f(top.position), new Matrix3f(top.normal)));
    }

    public void pop() {
        this.stack.removeLast();
    }

    public Entry peek() {
        return this.stack.getLast();
    }

    public boolean isEmpty() {
        return this.stack.size() == 1;
    }

    public void translate(double x, double y, double z) {
        this.peek().position.translate((float) x, (float) y, (float) z);
    }

    public void translate(float x, float y, float z) {
        this.peek().position.translate(x, y, z);
    }

    public void scale(float x, float y, float z) {
        Entry top = this.peek();
        top.position.scale(x, y, z);
        if (x == y && y == z) {
            if (x < 0) top.normal.scale(-1.0F);
        } else {
            top.normal.scale(1.0F / x, 1.0F / y, 1.0F / z);
        }
    }

    public void multiply(Quaternionf rotation) {
        Entry top = this.peek();
        top.position.rotate(rotation);
        top.normal.rotate(rotation);
    }

    public void multiply(Quaternionf rotation, float originX, float originY, float originZ) {
        Entry top = this.peek();
        top.position.rotateAround(rotation, originX, originY, originZ);
        top.normal.rotate(rotation);
    }

    public void multiplyPositionMatrix(Matrix4f matrix) {
        this.peek().position.mul(matrix);
    }

    public void loadIdentity() {
        Entry top = this.peek();
        top.position.identity();
        top.normal.identity();
    }

    /** Pushes OpenGL's model-view matrix and multiplies this stack's top onto it; undo with {@link #restoreGl()}. */
    public void applyToGl() {
        GL11.glPushMatrix();
        GL_BUFFER.clear();
        this.peek().position.get(GL_BUFFER);
        GL11.glMultMatrix(GL_BUFFER);
    }

    public void restoreGl() {
        GL11.glPopMatrix();
    }
}
