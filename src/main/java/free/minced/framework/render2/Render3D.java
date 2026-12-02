package free.minced.framework.render2;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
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
    public static Vec3d lastCameraPos = Vec3d.ZERO;

    public static void renderQuads(MatrixStack matrices, VertexConsumerProvider.Immediate immediate, Vec3d cameraPos) {
        if (QUAD.isEmpty() && QUAD_DEPTH.isEmpty()) return;
        VertexConsumer buffer = immediate.getBuffer(RenderLayers.debugFilledBox());
        for (Quad quad : QUAD) drawQuadVertex(matrices, buffer, quad, cameraPos);
        for (Quad quad : QUAD_DEPTH) drawQuadVertex(matrices, buffer, quad, cameraPos);
        QUAD.clear(); QUAD_DEPTH.clear();
    }

    private static void drawQuadVertex(MatrixStack matrices, VertexConsumer buffer, Quad quad, Vec3d cameraPos) {
        MatrixStack.Entry entry = matrices.peek();
        buffer.vertex(entry, (float)(quad.x.x - cameraPos.x), (float)(quad.x.y - cameraPos.y), (float)(quad.x.z - cameraPos.z)).color(quad.color);
        buffer.vertex(entry, (float)(quad.y.x - cameraPos.x), (float)(quad.y.y - cameraPos.y), (float)(quad.y.z - cameraPos.z)).color(quad.color);
        buffer.vertex(entry, (float)(quad.w.x - cameraPos.x), (float)(quad.w.y - cameraPos.y), (float)(quad.w.z - cameraPos.z)).color(quad.color);
        buffer.vertex(entry, (float)(quad.z.x - cameraPos.x), (float)(quad.z.y - cameraPos.y), (float)(quad.z.z - cameraPos.z)).color(quad.color);
    }

    public static void drawQuad(Vec3d x, Vec3d y, Vec3d w, Vec3d z, int color, boolean depth) {
        Quad quad = new Quad(x, y, w, z, color);
        if (depth) QUAD_DEPTH.add(quad); else QUAD.add(quad);
    }

    public static void drawLine(Vec3d start, Vec3d end, int color, float width, boolean depth) {
        Line line = new Line(start, end, color, width);
        if (depth) LINE_DEPTH.add(line); else LINE.add(line);
    }

    public record Line(Vec3d start, Vec3d end, int color, float width) {}
    public record Quad(Vec3d x, Vec3d y, Vec3d w, Vec3d z, int color) {}
    public record GradientQuad(Vec3d p1, Vec3d p2, Vec3d p3, Vec3d p4, int c1, int c2, int c3, int c4) {}
}
