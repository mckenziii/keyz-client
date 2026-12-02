package free.minced.framework.render2;

import free.minced.compat.Vertex;

import java.util.ArrayList;
import java.util.List;
//? if >=1.21.11 <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else if <1.21.11 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
    public static Vec3 lastCameraPos = Vec3.ZERO;

    // (draws the queued quads into a vanilla buffer source; there's none from 26.1)
    //? if <26.1 {
    public static void renderQuads(PoseStack matrices, MultiBufferSource.BufferSource immediate, Vec3 cameraPos) {
        if (QUAD.isEmpty() && QUAD_DEPTH.isEmpty()) return;
        //? if >=1.21.11 {
        VertexConsumer buffer = immediate.getBuffer(RenderTypes.debugFilledBox());
        //?} else
        /*VertexConsumer buffer = immediate.getBuffer(RenderType.debugFilledBox());*/
        for (Quad quad : QUAD) drawQuadVertex(matrices, buffer, quad, cameraPos);
        for (Quad quad : QUAD_DEPTH) drawQuadVertex(matrices, buffer, quad, cameraPos);
        QUAD.clear(); QUAD_DEPTH.clear();
    }
    //?}

    private static void drawQuadVertex(PoseStack matrices, VertexConsumer buffer, Quad quad, Vec3 cameraPos) {
        PoseStack.Pose entry = matrices.last();
        Vertex.add(buffer, entry, (float)(quad.x.x - cameraPos.x), (float)(quad.x.y - cameraPos.y), (float)(quad.x.z - cameraPos.z), quad.color);
        Vertex.add(buffer, entry, (float)(quad.y.x - cameraPos.x), (float)(quad.y.y - cameraPos.y), (float)(quad.y.z - cameraPos.z), quad.color);
        Vertex.add(buffer, entry, (float)(quad.w.x - cameraPos.x), (float)(quad.w.y - cameraPos.y), (float)(quad.w.z - cameraPos.z), quad.color);
        Vertex.add(buffer, entry, (float)(quad.z.x - cameraPos.x), (float)(quad.z.y - cameraPos.y), (float)(quad.z.z - cameraPos.z), quad.color);
    }

    public static void drawQuad(Vec3 x, Vec3 y, Vec3 w, Vec3 z, int color, boolean depth) {
        Quad quad = new Quad(x, y, w, z, color);
        if (depth) QUAD_DEPTH.add(quad); else QUAD.add(quad);
    }

    public static void drawLine(Vec3 start, Vec3 end, int color, float width, boolean depth) {
        Line line = new Line(start, end, color, width);
        if (depth) LINE_DEPTH.add(line); else LINE.add(line);
    }

    public record Line(Vec3 start, Vec3 end, int color, float width) {}
    public record Quad(Vec3 x, Vec3 y, Vec3 w, Vec3 z, int color) {}
    public record GradientQuad(Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int c1, int c2, int c3, int c4) {}
}
