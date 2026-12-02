package free.minced.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * One vertex per call. From 1.21 vertices are built with addVertex/setColor/setUv/setNormal and finish themselves;
 * before 1.21 the methods are vertex/color/uv/normal and each vertex has to be closed with endVertex().
 */
public final class Vertex {
    private Vertex() {
    }

    /** Position + colour (ARGB). */
    public static void add(VertexConsumer c, Matrix4f m, float x, float y, float z, int argb) {
        //? if >=1.21 {
        c.addVertex(m, x, y, z).setColor(argb);
        //?} else
        /*c.vertex(m, x, y, z).color(argb).endVertex();*/
    }

    /** Position + colour (0-255 components). */
    public static void add(VertexConsumer c, Matrix4f m, float x, float y, float z, int r, int g, int b, int a) {
        //? if >=1.21 {
        c.addVertex(m, x, y, z).setColor(r, g, b, a);
        //?} else
        /*c.vertex(m, x, y, z).color(r, g, b, a).endVertex();*/
    }

    public static void add(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, int argb) {
        add(c, p.pose(), x, y, z, argb);
    }

    public static void add(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, int r, int g, int b, int a) {
        add(c, p.pose(), x, y, z, r, g, b, a);
    }

    /** Position + texture + colour (ARGB). */
    public static void addUv(VertexConsumer c, Matrix4f m, float x, float y, float z, float u, float v, int argb) {
        //? if >=1.21 {
        c.addVertex(m, x, y, z).setUv(u, v).setColor(argb);
        //?} else
        /*c.vertex(m, x, y, z).uv(u, v).color(argb).endVertex();*/
    }

    /** A line vertex: position + colour (ARGB) + normal, and the line width (per vertex from 1.21.11). */
    public static void addLine(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, int argb, PoseStack.Pose normalPose, float nx, float ny, float nz, float width) {
        // from 26.1 KeYZ draws lines itself (RendererCompat.beginLines): only position and colour, the width is fixed
        //? if >=26.1 {
        /*c.addVertex(p, x, y, z).setColor(argb);
        *///?} else if >=1.21 {
        Compat.lineWidth(c.addVertex(p, x, y, z).setColor(argb).setNormal(normalPose, nx, ny, nz), width);
        //?} else if >=1.20.5 {
        /*c.vertex(p.pose(), x, y, z).color(argb).normal(normalPose, nx, ny, nz).endVertex();
        *///?} else
        /*c.vertex(p.pose(), x, y, z).color(argb).normal(normalPose.normal(), nx, ny, nz).endVertex();*/
    }

    public static void addLine(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, int r, int g, int b, int a, PoseStack.Pose normalPose, float nx, float ny, float nz, float width) {
        addLine(c, p, x, y, z, (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF), normalPose, nx, ny, nz, width);
    }
}
