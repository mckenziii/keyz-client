package free.minced.framework.render2;

import free.minced.compat.Vertex;

import java.util.ArrayList;
import java.util.List;
import free.minced.compat.DrawMode;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormats;
import free.minced.compat.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import free.minced.primary.IHolder;

public final class Render3D implements IHolder {
    public static final List<Line> LINE_DEPTH = new ArrayList<>();
    public static final List<Line> LINE = new ArrayList<>();
    public static final List<Quad> QUAD_DEPTH = new ArrayList<>();
    public static final List<Quad> QUAD = new ArrayList<>();
    public static final List<GradientQuad> GRADIENT_QUAD = new ArrayList<>();
    public static final List<GradientQuad> GRADIENT_QUAD_DEPTH = new ArrayList<>();
    public static final Matrix4f lastProjMat = new Matrix4f();
    public static final Matrix4f lastModMat = new Matrix4f();
    public static final Matrix4f lastWorldSpaceMatrix = new Matrix4f();
    public static Quaternionf lastCameraRotation = new Quaternionf();
    public static Vec3d lastCameraPos = new Vec3d(0, 0, 0);

    /** Draws the queued quads (positions relative to {@code cameraPos}, under the camera's GL matrix). */
    public static void renderQuads(MatrixStack matrices, Vec3d cameraPos) {
        if (QUAD.isEmpty() && QUAD_DEPTH.isEmpty()) return;
        BufferBuilder buffer = Vertex.begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (Quad quad : QUAD) drawQuadVertex(matrices, buffer, quad, cameraPos);
        for (Quad quad : QUAD_DEPTH) drawQuadVertex(matrices, buffer, quad, cameraPos);
        Vertex.draw();
        QUAD.clear(); QUAD_DEPTH.clear();
    }

    private static void drawQuadVertex(MatrixStack matrices, BufferBuilder buffer, Quad quad, Vec3d cameraPos) {
        MatrixStack.Entry entry = matrices.peek();
        Vertex.add(buffer, entry, (float)(quad.x.x - cameraPos.x), (float)(quad.x.y - cameraPos.y), (float)(quad.x.z - cameraPos.z), quad.color);
        Vertex.add(buffer, entry, (float)(quad.y.x - cameraPos.x), (float)(quad.y.y - cameraPos.y), (float)(quad.y.z - cameraPos.z), quad.color);
        Vertex.add(buffer, entry, (float)(quad.w.x - cameraPos.x), (float)(quad.w.y - cameraPos.y), (float)(quad.w.z - cameraPos.z), quad.color);
        Vertex.add(buffer, entry, (float)(quad.z.x - cameraPos.x), (float)(quad.z.y - cameraPos.y), (float)(quad.z.z - cameraPos.z), quad.color);
    }

    public static void drawQuad(Vec3d x, Vec3d y, Vec3d w, Vec3d z, int color, boolean depth) {
        Quad quad = new Quad(x, y, w, z, color);
        if (depth) QUAD_DEPTH.add(quad); else QUAD.add(quad);
    }

    public static void drawLine(Vec3d start, Vec3d end, int color, float width, boolean depth) {
        Line line = new Line(start, end, color, width);
        if (depth) LINE_DEPTH.add(line); else LINE.add(line);
    }

    @com.github.bsideup.jabel.Desugar

    public record Line(Vec3d start, Vec3d end, int color, float width) {}
    @com.github.bsideup.jabel.Desugar
    public record Quad(Vec3d x, Vec3d y, Vec3d w, Vec3d z, int color) {}
    @com.github.bsideup.jabel.Desugar
    public record GradientQuad(Vec3d p1, Vec3d p2, Vec3d p3, Vec3d p4, int c1, int c2, int c3, int c4) {}
}
