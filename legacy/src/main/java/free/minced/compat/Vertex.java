package free.minced.compat;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Building and drawing vertices on old Minecraft, with the helper names KeYZ's modern code uses. Vertices are
 * transformed by KeYZ's matrix on the CPU and drawn with the Tessellator, under OpenGL's own matrices (for world
 * drawing: the camera's, relative to {@link Compat#cameraPos()}).
 * <p>
 * {@code begin} sets up blending and switches texturing off for colour-only formats; {@code draw} draws and puts
 * that back. Lines are as wide as {@link #lineWidth}.
 */
public final class Vertex {
    private static final Vector3f TMP = new Vector3f();
    private static boolean textured;

    private Vertex() {
    }

    /** Starts a batch in the Tessellator's buffer. */
    public static BufferBuilder begin(DrawMode mode, VertexFormat format) {
        textured = format == VertexFormats.POSITION_TEXTURE_COLOR || format == VertexFormats.POSITION_TEXTURE;
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        if (!textured) GlStateManager.disableTexture();
        GlStateManager.disableAlphaTest();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(mode.glMode, format);
        return buffer;
    }

    /** Draws the batch started by {@link #begin}. */
    public static void draw() {
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlphaTest();
        if (!textured) GlStateManager.enableTexture();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void lineWidth(float width) {
        GL11.glLineWidth(width);
    }

    private static Vector3f transform(Matrix4f m, float x, float y, float z) {
        return m == null ? TMP.set(x, y, z) : m.transformPosition(x, y, z, TMP);
    }

    public static void add(BufferBuilder c, Matrix4f m, float x, float y, float z, int argb) {
        add(c, m, x, y, z, argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
    }

    public static void add(BufferBuilder c, Matrix4f m, float x, float y, float z, int r, int g, int b, int a) {
        Vector3f p = transform(m, x, y, z);
        c.vertex(p.x, p.y, p.z).color(r, g, b, a).next();
    }

    public static void add(BufferBuilder c, MatrixStack.Entry e, float x, float y, float z, int argb) {
        add(c, e.getPositionMatrix(), x, y, z, argb);
    }

    public static void add(BufferBuilder c, MatrixStack.Entry e, float x, float y, float z, int r, int g, int b, int a) {
        add(c, e.getPositionMatrix(), x, y, z, r, g, b, a);
    }

    /** A textured vertex (format POSITION_TEXTURE_COLOR). */
    public static void addUv(BufferBuilder c, Matrix4f m, float x, float y, float z, float u, float v, int argb) {
        Vector3f p = transform(m, x, y, z);
        c.vertex(p.x, p.y, p.z).texture(u, v).color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).next();
    }

    /** A line vertex (format POSITION_COLOR, mode LINES); the normal is unused and the width is the GL line width. */
    public static void addLine(BufferBuilder c, MatrixStack.Entry e, float x, float y, float z, int argb, MatrixStack.Entry normalPose, float nx, float ny, float nz, float width) {
        add(c, e.getPositionMatrix(), x, y, z, argb);
    }

    public static void addLine(BufferBuilder c, MatrixStack.Entry e, float x, float y, float z, int r, int g, int b, int a, MatrixStack.Entry normalPose, float nx, float ny, float nz, float width) {
        add(c, e.getPositionMatrix(), x, y, z, r, g, b, a);
    }
}
