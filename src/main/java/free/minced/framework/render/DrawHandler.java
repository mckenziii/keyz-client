package free.minced.framework.render;

import free.minced.compat.Vertex;

import free.minced.compat.GuiMatrix;

import free.minced.compat.Compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import free.minced.Minced;
import free.minced.framework.color.ClientColors;
import free.minced.framework.color.ColorHandler;
import free.minced.framework.color.CustomColor;
import free.minced.framework.font.Fonts;
import free.minced.modules.impl.display.hud.HUD;
import free.minced.systems.SharedClass;
import free.minced.systems.theme.Theme;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import free.minced.framework.font.Texture;
import free.minced.framework.render.shaders.ShaderHandler;
import free.minced.primary.IHolder;
import free.minced.framework.render.MatrixCompat;
import free.minced.framework.render2.Render2D;
import org.apache.commons.lang3.RandomStringUtils;
import org.jetbrains.annotations.NotNull;
import org.joml.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.lang.Math;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


public class DrawHandler implements IHolder {
    public static final HashMap<Integer, BlurredShadow> shadowCache = new HashMap<>();

    public static final List<FillAction> FILLED_QUEUE = new ArrayList<>();
    public static final List<OutlineAction> OUTLINE_QUEUE = new ArrayList<>();
    public static final List<FadeAction> FADE_QUEUE = new ArrayList<>();
    public static final List<FillSideAction> FILLED_SIDE_QUEUE = new ArrayList<>();
    public static final List<OutlineSideAction> OUTLINE_SIDE_QUEUE = new ArrayList<>();
    public static final List<DebugLineAction> DEBUG_LINE_QUEUE = new ArrayList<>();
    public static final List<LineAction> LINE_QUEUE = new ArrayList<>();

    public static final Matrix4f lastProjMat = new Matrix4f();
    public static final Matrix4f lastModMat = new Matrix4f();
    public static final Matrix4f lastWorldSpaceMatrix = new Matrix4f();
    private static float prevCircleStep;
    private static float circleStep;

    public static void onRender3D(PoseStack stack) {
        RenderSystemCompat.reset();
        if (!FILLED_QUEUE.isEmpty() || !FADE_QUEUE.isEmpty() || !FILLED_SIDE_QUEUE.isEmpty()) {
            BufferBuilder BUILDER = Compat.beginQuads(DefaultVertexFormat.POSITION_COLOR);

            FILLED_QUEUE.forEach(action -> setFilledBoxVertexes(BUILDER, stack.last().pose(), action.box(), action.color()));

            FADE_QUEUE.forEach(action -> setFilledFadePoints(action.box(), BUILDER, stack.last().pose(), action.color(), action.color2()));

            FILLED_SIDE_QUEUE.forEach(action -> setFilledSidePoints(BUILDER, stack.last().pose(), action.box, action.color(), action.side()));

            free.minced.framework.render.RendererCompat.draw(Compat.build(BUILDER));

            FADE_QUEUE.clear();
            FILLED_SIDE_QUEUE.clear();
            FILLED_QUEUE.clear();
        }

        // Lines go through Minecraft's line shader (thick, LINE_WIDTH pixels) without a depth test.
        // (Plain DEBUG_LINES were 1px wide and nearly invisible, e.g. Trajectories' arc.)
        if (!OUTLINE_QUEUE.isEmpty() || !OUTLINE_SIDE_QUEUE.isEmpty() || !DEBUG_LINE_QUEUE.isEmpty() || !LINE_QUEUE.isEmpty()) {
            VertexConsumer lines = RendererCompat.beginLines();

            OUTLINE_QUEUE.forEach(action -> setOutlinePoints(action.box(), matrixFrom(action.box().minX, action.box().minY, action.box().minZ), lines, action.color()));
            OUTLINE_SIDE_QUEUE.forEach(action -> setSideOutlinePoints(action.box, matrixFrom(action.box().minX, action.box().minY, action.box().minZ), lines, action.color(), action.side()));
            DEBUG_LINE_QUEUE.forEach(action -> {
                PoseStack matrices = matrixFrom(action.start.x(), action.start.y(), action.start.z());
                vertexLine(matrices, lines, 0f, 0f, 0f, (float) (action.end.x() - action.start.x()), (float) (action.end.y() - action.start.y()), (float) (action.end.z() - action.start.z()), action.color);
            });
            LINE_QUEUE.forEach(action -> {
                PoseStack matrices = matrixFrom(action.start.x(), action.start.y(), action.start.z());
                vertexLine(matrices, lines, 0f, 0f, 0f, (float) (action.end.x() - action.start.x()), (float) (action.end.y() - action.start.y()), (float) (action.end.z() - action.start.z()), action.color);
            });

            RendererCompat.endLines();
            OUTLINE_QUEUE.clear();
            OUTLINE_SIDE_QUEUE.clear();
            DEBUG_LINE_QUEUE.clear();
            LINE_QUEUE.clear();
        }
    }

    /** Width in pixels of the 3D lines drawn by DrawHandler (trajectory arcs, ESP and block outlines). */
    static final float LINE_WIDTH = 2.5f;

    public static void setOutlinePoints(AABB box, PoseStack matrices, VertexConsumer buffer, Color color) {
        box = box.move(new Vec3(box.minX, box.minY, box.minZ).reverse());

        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        vertexLine(matrices, buffer, x1, y1, z1, x2, y1, z1, color);
        vertexLine(matrices, buffer, x2, y1, z1, x2, y1, z2, color);
        vertexLine(matrices, buffer, x2, y1, z2, x1, y1, z2, color);
        vertexLine(matrices, buffer, x1, y1, z2, x1, y1, z1, color);
        vertexLine(matrices, buffer, x1, y1, z2, x1, y2, z2, color);
        vertexLine(matrices, buffer, x1, y1, z1, x1, y2, z1, color);
        vertexLine(matrices, buffer, x2, y1, z2, x2, y2, z2, color);
        vertexLine(matrices, buffer, x2, y1, z1, x2, y2, z1, color);
        vertexLine(matrices, buffer, x1, y2, z1, x2, y2, z1, color);
        vertexLine(matrices, buffer, x2, y2, z1, x2, y2, z2, color);
        vertexLine(matrices, buffer, x2, y2, z2, x1, y2, z2, color);
        vertexLine(matrices, buffer, x1, y2, z2, x1, y2, z1, color);
    }
    /** The entity's hitbox at its smoothed (render) position this frame, so ESP boxes don't jitter. */
    public static AABB interpolatedBox(Entity e) {
        float delta = Compat.partialTick(false);
        double x = e.xOld + (e.getX() - e.xOld) * delta;
        double y = e.yOld + (e.getY() - e.yOld) * delta;
        double z = e.zOld + (e.getZ() - e.zOld) * delta;
        return e.getBoundingBox().move(x - e.getX(), y - e.getY(), z - e.getZ());
    }

    public static void drawLine(@NotNull Vec3 start, @NotNull Vec3 end, @NotNull Color color) {
        LINE_QUEUE.add(new LineAction(start, end, color));
    }

    public static void setSideOutlinePoints(AABB box, PoseStack matrices, VertexConsumer buffer, Color color, Direction dir) {
        box = box.move(new Vec3(box.minX, box.minY, box.minZ).reverse());

        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        switch (dir) {
            case UP -> {
                vertexLine(matrices, buffer, x1, y2, z1, x2, y2, z1, color);
                vertexLine(matrices, buffer, x2, y2, z1, x2, y2, z2, color);
                vertexLine(matrices, buffer, x2, y2, z2, x1, y2, z2, color);
                vertexLine(matrices, buffer, x1, y2, z2, x1, y2, z1, color);
            }
            case DOWN -> {
                vertexLine(matrices, buffer, x1, y1, z1, x2, y1, z1, color);
                vertexLine(matrices, buffer, x2, y1, z1, x2, y1, z2, color);
                vertexLine(matrices, buffer, x2, y1, z2, x1, y1, z2, color);
                vertexLine(matrices, buffer, x1, y1, z2, x1, y1, z1, color);
            }
            case EAST -> {
                vertexLine(matrices, buffer, x2, y1, z1, x2, y2, z1, color);
                vertexLine(matrices, buffer, x2, y1, z2, x2, y2, z2, color);
                vertexLine(matrices, buffer, x2, y2, z2, x2, y2, z1, color);
                vertexLine(matrices, buffer, x2, y1, z2, x2, y1, z1, color);
            }
            case WEST -> {
                vertexLine(matrices, buffer, x1, y1, z1, x1, y2, z1, color);
                vertexLine(matrices, buffer, x1, y1, z2, x1, y2, z2, color);
                vertexLine(matrices, buffer, x1, y2, z2, x1, y2, z1, color);
                vertexLine(matrices, buffer, x1, y1, z2, x1, y1, z1, color);
            }
            case NORTH -> {
                vertexLine(matrices, buffer, x2, y1, z1, x2, y2, z1, color);
                vertexLine(matrices, buffer, x1, y1, z1, x1, y2, z1, color);
                vertexLine(matrices, buffer, x2, y1, z1, x1, y1, z1, color);
                vertexLine(matrices, buffer, x2, y2, z1, x1, y2, z1, color);
            }
            case SOUTH -> {
                vertexLine(matrices, buffer, x1, y1, z2, x1, y2, z2, color);
                vertexLine(matrices, buffer, x2, y1, z2, x2, y2, z2, color);
                vertexLine(matrices, buffer, x1, y1, z2, x2, y1, z2, color);
                vertexLine(matrices, buffer, x1, y2, z2, x2, y2, z2, color);
            }
        }
    }

    public static void setFilledSidePoints(BufferBuilder buffer, Matrix4f matrix, AABB box, Color c, Direction dir) {
        Object cam = mc.getEntityRenderDispatcher().camera;
        float minX = (float) (box.minX - CameraCompat.getPos(cam).x());
        float minY = (float) (box.minY - CameraCompat.getPos(cam).y());
        float minZ = (float) (box.minZ - CameraCompat.getPos(cam).z());
        float maxX = (float) (box.maxX - CameraCompat.getPos(cam).x());
        float maxY = (float) (box.maxY - CameraCompat.getPos(cam).y());
        float maxZ = (float) (box.maxZ - CameraCompat.getPos(cam).z());

        if (dir == Direction.DOWN) {
            Vertex.add(buffer, matrix, minX, minY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, minY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, minY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, minX, minY, maxZ, c.getRGB());
        }

        if (dir == Direction.NORTH) {
            Vertex.add(buffer, matrix, minX, minY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, minX, maxY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, maxY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, minY, minZ, c.getRGB());
        }

        if (dir == Direction.EAST) {
            Vertex.add(buffer, matrix, maxX, minY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, maxY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, maxY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, minY, maxZ, c.getRGB());
        }
        if (dir == Direction.SOUTH) {
            Vertex.add(buffer, matrix, minX, minY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, minY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, maxY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, minX, maxY, maxZ, c.getRGB());
        }

        if (dir == Direction.WEST) {
            Vertex.add(buffer, matrix, minX, minY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, minX, minY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, minX, maxY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, minX, maxY, minZ, c.getRGB());
        }

        if (dir == Direction.UP) {
            Vertex.add(buffer, matrix, minX, maxY, minZ, c.getRGB());
            Vertex.add(buffer, matrix, minX, maxY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, maxY, maxZ, c.getRGB());
            Vertex.add(buffer, matrix, maxX, maxY, minZ, c.getRGB());
        }
    }


    public static void setFilledBoxVertexes(@NotNull BufferBuilder bufferBuilder, Matrix4f m, @NotNull AABB box, @NotNull Color c) {
        Object cam = mc.getEntityRenderDispatcher().camera;
        float minX = (float) (box.minX - CameraCompat.getPos(cam).x());
        float minY = (float) (box.minY - CameraCompat.getPos(cam).y());
        float minZ = (float) (box.minZ - CameraCompat.getPos(cam).z());
        float maxX = (float) (box.maxX - CameraCompat.getPos(cam).x());
        float maxY = (float) (box.maxY - CameraCompat.getPos(cam).y());
        float maxZ = (float) (box.maxZ - CameraCompat.getPos(cam).z());

        Vertex.add(bufferBuilder, m, minX, minY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, minY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, minY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, minX, minY, maxZ, c.getRGB());

        Vertex.add(bufferBuilder, m, minX, minY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, minX, maxY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, maxY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, minY, minZ, c.getRGB());

        Vertex.add(bufferBuilder, m, maxX, minY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, maxY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, maxY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, minY, maxZ, c.getRGB());

        Vertex.add(bufferBuilder, m, minX, minY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, minY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, maxY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, minX, maxY, maxZ, c.getRGB());

        Vertex.add(bufferBuilder, m, minX, minY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, minX, minY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, minX, maxY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, minX, maxY, minZ, c.getRGB());

        Vertex.add(bufferBuilder, m, minX, maxY, minZ, c.getRGB());
        Vertex.add(bufferBuilder, m, minX, maxY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, maxY, maxZ, c.getRGB());
        Vertex.add(bufferBuilder, m, maxX, maxY, minZ, c.getRGB());
    }

    public static void setFilledFadePoints(AABB box, BufferBuilder buffer, Matrix4f posMatrix, Color c, Color c1) {
        Object cam = mc.getEntityRenderDispatcher().camera;
        float minX = (float) (box.minX - CameraCompat.getPos(cam).x());
        float minY = (float) (box.minY - CameraCompat.getPos(cam).y());
        float minZ = (float) (box.minZ - CameraCompat.getPos(cam).z());
        float maxX = (float) (box.maxX - CameraCompat.getPos(cam).x());
        float maxY = (float) (box.maxY - CameraCompat.getPos(cam).y());
        float maxZ = (float) (box.maxZ - CameraCompat.getPos(cam).z());

        free.minced.framework.render.RenderSystemCompat.enableCull();

        Vertex.add(buffer, posMatrix, minX, minY, minZ, c.getRGB());
        Vertex.add(buffer, posMatrix, minX, maxY, minZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, maxX, maxY, minZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, maxX, minY, minZ, c.getRGB());

        Vertex.add(buffer, posMatrix, maxX, minY, minZ, c.getRGB());
        Vertex.add(buffer, posMatrix, maxX, maxY, minZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, maxX, maxY, maxZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, maxX, minY, maxZ, c.getRGB());

        Vertex.add(buffer, posMatrix, minX, minY, maxZ, c.getRGB());
        Vertex.add(buffer, posMatrix, maxX, minY, maxZ, c.getRGB());
        Vertex.add(buffer, posMatrix, maxX, maxY, maxZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, minX, maxY, maxZ, c1.getRGB());

        Vertex.add(buffer, posMatrix, minX, minY, minZ, c.getRGB());
        Vertex.add(buffer, posMatrix, minX, minY, maxZ, c.getRGB());
        Vertex.add(buffer, posMatrix, minX, maxY, maxZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, minX, maxY, minZ, c1.getRGB());

        Vertex.add(buffer, posMatrix, minX, maxY, minZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, minX, maxY, maxZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, maxX, maxY, maxZ, c1.getRGB());
        Vertex.add(buffer, posMatrix, maxX, maxY, minZ, c1.getRGB());

        free.minced.framework.render.RenderSystemCompat.disableCull();
    }

    /** One line segment for the line shader: position, colour, direction (normal) and width. */
    public static void vertexLine(@NotNull PoseStack matrices, @NotNull VertexConsumer buffer, float x1, float y1, float z1, float x2, float y2, float z2, @NotNull Color lineColor) {
        PoseStack.Pose entry = matrices.last();
        Vector3f normalVec = getNormal(x1, y1, z1, x2, y2, z2);
        Vertex.addLine(buffer, entry, x1, y1, z1, lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), lineColor.getAlpha(), entry, normalVec.x(), normalVec.y(), normalVec.z(), LINE_WIDTH);
        Vertex.addLine(buffer, entry, x2, y2, z2, lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), lineColor.getAlpha(), entry, normalVec.x(), normalVec.y(), normalVec.z(), LINE_WIDTH);
    }

    public static @NotNull Vector3f getNormal(float x1, float y1, float z1, float x2, float y2, float z2) {
        float xNormal = x2 - x1;
        float yNormal = y2 - y1;
        float zNormal = z2 - z1;
        float normalSqrt = Mth.sqrt(xNormal * xNormal + yNormal * yNormal + zNormal * zNormal);

        return new Vector3f(xNormal / normalSqrt, yNormal / normalSqrt, zNormal / normalSqrt);
    }
    public static @NotNull PoseStack matrixFrom(double x, double y, double z) {
        PoseStack matrices = new PoseStack();

        net.minecraft.client.Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        matrices.mulPose(Axis.XP.rotationDegrees(Compat.pitch(camera)));
        matrices.mulPose(Axis.YP.rotationDegrees(Compat.yaw(camera) + 180.0F));

        Vec3 cameraPos = CameraCompat.getPos(camera);
        matrices.translate(x - cameraPos.x, y - cameraPos.y, z - cameraPos.z);

        return matrices;
    }
    public static void setupRender() {
    }

    public static void endRender() {
    }
    public static double getScaleFactor() {
        return mc.getWindow().getGuiScale();
    }
    public static double interpolate(double oldValue, double newValue, double interpolationValue) {
        return (oldValue + (newValue - oldValue) * interpolationValue);
    }
    public static float interpolateFloat(float oldValue, float newValue, double interpolationValue) {
        return (float) interpolate(oldValue, newValue, (float) interpolationValue);
    }

    public static void drawRect(Object matrices, float x, float y, float width, float height, Color c) {
        Render2D.rect(x, y, width, height, c.getRGB());
    }

    public static void drawGPS(GuiGraphics poseStack) {

        if (SharedClass.GPS_POSITION != null) {
            float dst = getDistance(SharedClass.GPS_POSITION);
            float xOffset = mc.getWindow().getGuiScaledWidth() / 2f;
            float yOffset = mc.getWindow().getGuiScaledHeight() / 2f;
            float yaw = getRotations(new Vec2(SharedClass.GPS_POSITION.getX(), SharedClass.GPS_POSITION.getZ())) - mc.player.getYRot();
            GuiMatrix.of(poseStack).translate(xOffset, yOffset);
            GuiMatrix.of(poseStack).rotate(yaw * (float) Math.PI / 180.0F);
            GuiMatrix.of(poseStack).translate(-xOffset, -yOffset);
            drawTracerPointer(poseStack, xOffset, yOffset - 50, 0.5F, Minced.getInstance().getThemeHandler().getTheme().getFirstColor().getRGB());
            GuiMatrix.of(poseStack).translate(xOffset, yOffset);
            GuiMatrix.of(poseStack).rotate(-yaw * (float) Math.PI / 180.0F);
            GuiMatrix.of(poseStack).translate(-xOffset, -yOffset);

            Fonts.SEMI_15.drawCenteredString(GuiMatrix.of(poseStack), "GPS (" + (int) dst + " blocks)", (float) (Math.sin(Math.toRadians(yaw)) * 50f) + xOffset, (float) (yOffset - (Math.cos(Math.toRadians(yaw)) * 50f)) - 23, -1);

            if (dst < 10)
                SharedClass.GPS_POSITION = null;
        }
    }
    public static void drawTracerPointer(GuiGraphics matrices, float x, float y, float size, int color) {
        drawArrow(matrices, x, y, size + 8, new Color(color));
    }
    public static double absSinAnimation(double input) {
        return Math.abs(1 + Math.sin(input)) / 2;
    }
    // from 26.1 KeYZ draws its lines itself (RendererCompat.beginLines), so there's no line layer
    //? if >=1.21.11 <26.1 {
    private static net.minecraft.client.renderer.rendertype.RenderType linesThroughWalls;
    //?} else if <1.21.11 {
    /*private static net.minecraft.client.renderer.RenderType linesThroughWalls;
    *///?}

    //? if <26.1 {
    /**
     * Vanilla's line layer (normals + line width) without the depth test, so rings show through walls.
     * The RenderSystemCompat depth calls don't affect vanilla layers, which is why this needs its own pipeline.
     */
    //? if >=1.21.11 {
    public static net.minecraft.client.renderer.rendertype.RenderType linesThroughWalls() {
    //?} else
    /*public static net.minecraft.client.renderer.RenderType linesThroughWalls() {*/
        if (linesThroughWalls == null) {
            //? if >=1.21.5 {
            com.mojang.blaze3d.pipeline.RenderPipeline pipeline = net.minecraft.client.renderer.RenderPipelines.register(
                    com.mojang.blaze3d.pipeline.RenderPipeline.builder(net.minecraft.client.renderer.RenderPipelines.LINES_SNIPPET)
                            .withLocation(Compat.id("minced", "pipeline/lines_through_walls"))
                            .withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST)
                            .withDepthWrite(false)
                            .build());
            //?}
            //? if >=1.21.11 {
            linesThroughWalls = net.minecraft.client.renderer.rendertype.RenderType.create("minced_lines_through_walls",
                    net.minecraft.client.renderer.rendertype.RenderSetup.builder(pipeline).createRenderSetup());
            //?} else if >=1.21.5 {
            /*linesThroughWalls = net.minecraft.client.renderer.RenderType.create("minced_lines_through_walls", 1536, pipeline,
                    net.minecraft.client.renderer.RenderType.CompositeState.builder().createCompositeState(false));
            *///?} else {
            /*// before 1.21.5: vanilla's lines layer with the depth test switched off around it
            net.minecraft.client.renderer.RenderType lines = net.minecraft.client.renderer.RenderType.lines();
            linesThroughWalls = new net.minecraft.client.renderer.RenderType("minced_lines_through_walls",
                    DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, false, false,
                    () -> {
                        lines.setupRenderState();
                        RenderSystem.disableDepthTest();
                        RenderSystem.depthMask(false);
                    },
                    () -> {
                        RenderSystem.depthMask(true);
                        RenderSystem.enableDepthTest();
                        lines.clearRenderState();
                    }) {
            };
            *///?}
        }
        return linesThroughWalls;
    }
    //?}

    public static void drawTargetEsp(PoseStack stack, Entity target) {
        float tickDelta = Compat.partialTick(false);
        double cs = prevCircleStep + (circleStep - prevCircleStep) * tickDelta;
        double prevX = getEntityPrevX(target);
        double prevY = getEntityPrevY(target);
        double prevZ = getEntityPrevZ(target);
        Object cam = mc.getEntityRenderDispatcher().camera;
        Vec3 camPos = CameraCompat.getPos(cam);
        double x = prevX + (target.getX() - prevX) * tickDelta - camPos.x();
        double y = prevY + (target.getY() - prevY) * tickDelta - camPos.y();
        double z = prevZ + (target.getZ() - prevZ) * tickDelta - camPos.z();

        double radius = Math.max(target.getBbWidth() * 0.8, 0.65);
        double baseY = y + 0.06;
        double wave = Math.sin(cs) * 0.03;
        double ringY = baseY + wave;

        Color ringColor = ColorHandler.applyOpacity(ClientColors.getTheme().getAccentColor(), 190);
        int points = 64;
        VertexConsumer buffer = RendererCompat.beginLines();
        PoseStack.Pose entry = stack.last();

        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;
            double nextAngle = Math.PI * 2.0 * (i + 1) / points;
            float x1 = (float) (x + Math.cos(angle) * radius);
            float z1 = (float) (z + Math.sin(angle) * radius);
            float x2 = (float) (x + Math.cos(nextAngle) * radius);
            float z2 = (float) (z + Math.sin(nextAngle) * radius);
            Vector3f normal = getNormal(x1, (float) ringY, z1, x2, (float) ringY, z2);

            Vertex.addLine(buffer, entry, x1, (float) ringY, z1, ringColor.getRGB(), entry, normal.x(), normal.y(), normal.z(), 2.0f);
            Vertex.addLine(buffer, entry, x2, (float) ringY, z2, ringColor.getRGB(), entry, normal.x(), normal.y(), normal.z(), 2.0f);
        }

        RendererCompat.endLines();
    }
    public static void updateTargetESP() {
        prevCircleStep = circleStep;
        circleStep += 0.15f;
    }
    /**
     * Arrow texture centred under (x, y + size/2), turned by the rotation on the caller's matrix stack.
     * (Render2D ignores the matrix stack, so this applies position and angle itself; it used to draw a plain,
     * unrotated square at the same spot for every target.)
     */
    public static void drawArrow(GuiGraphics matrices, float x, float y, float size1, Color color) {
        GuiMatrix m = GuiMatrix.of(matrices);
        float py = y + size1 / 2f;
        org.joml.Vector2f center = new org.joml.Vector2f(m.m00() * x + m.m10() * py + m.m20(), m.m01() * x + m.m11() * py + m.m21());
        float degrees = (float) Math.toDegrees(Math.atan2(m.m01(), m.m00()));
        Minced.getInstance().getRenderCore().getTexturePipeline().drawTexture(SharedClass.ARROW_LOCATION,
                center.x - size1 / 2f, center.y - size1 / 2f, size1, size1, 0f, 0f, 1f, 1f,
                free.minced.framework.render2.ColorUtil.textureColors(color.getRGB()), new float[4], 1f, degrees);
    }
    public static float getRotations(Vec2 vec) {
        if (mc.player == null) return 0;
        double x = vec.x - mc.player.getX();
        double z = vec.y - mc.player.getZ();
        return (float) -(Math.atan2(x, z) * (180 / Math.PI));
    }

    public static int getDistance(BlockPos bp) {
        double d0 = mc.player.getX() - bp.getX();
        double d2 = mc.player.getZ() - bp.getZ();
        return (int) (Mth.sqrt((float) (d0 * d0 + d2 * d2)));
    }
    public static void drawRound(Object matrices, float x, float y, float width, float height, float radius, Color color) {
        ShaderHandler.drawRound(matrices, x, y, width, height, radius, color);
    }
    public static void drawRoundGradient(Object matrices, float x, float y, float width, float height, float radius, Color c1, Color c2) {
        ShaderHandler.drawRoundGradient(matrices, x, y, width, height, radius, c1, c2);
    }

    public static void drawRoundGradient(Object matrices, float x, float y, float width, float height, float radius, Color c1, Color c2, Color c3, Color c4) {
        ShaderHandler.drawRoundGradient(matrices, x, y, width, height, radius, c1, c2, c3, c4);
    }

    public static void drawStyledRect(Object matrixStack, float x, float y, float width, float height) {
        HUD hud = Minced.getInstance().getModuleHandler().get(HUD.class);
        DrawHandler.drawBlurredShadow(matrixStack,  x, y, width, height, 5, ClientColors.getSecondaryBackgroundColor().withAlpha(255));
        int radius = hud.getCustomHud().isEnabled() ? hud.getRoundness().getValue().intValue() : 3;
        if (hud.getCustomHud().isEnabled()) {
            Color firstColor = Minced.getInstance().getThemeHandler().getTheme().getFirstColor();
            Color secondColor = Minced.getInstance().getThemeHandler().getTheme().getSecondColor();
            Color transparent = new Color(0, 0, 0, 255);

            if (hud.getGlow().isEnabled()) {
                DrawHandler.drawBlurredShadow(matrixStack, x - 0.5f, y - 0.5f, width + 0.5f, height + 0.5f, 6,
                        firstColor);
            }
            switch (hud.getRoundSide().getCurrentMode()) {

                case "Up" ->
                        DrawHandler.drawRoundGradient(matrixStack, x - 0.5f, y - 0.5f, width + 1, height + 1, radius,
                                firstColor, transparent, secondColor, transparent);
                case "Left" ->
                        DrawHandler.drawRoundGradient(matrixStack, x - 0.5f, y - 0.5f, width + 1, height + 1, radius,
                                firstColor, secondColor, transparent, transparent);
                case "Right" ->
                        DrawHandler.drawRoundGradient(matrixStack, x - 0.5f, y - 0.5f, width + 1, height + 1, radius,
                                transparent, transparent, firstColor, secondColor);
                case "Down" ->
                        DrawHandler.drawRoundGradient(matrixStack, x - 0.5f, y - 0.5f, width + 1, height + 1, radius,
                                transparent, firstColor, transparent, secondColor);
                case "Full" ->
                        DrawHandler.drawRoundGradient(matrixStack, x - 0.5f, y - 0.5f, width + 1, height + 1, radius,
                                firstColor, firstColor, secondColor, secondColor);
            }
        }
        DrawHandler.drawRound(matrixStack,  x, y, width, height, radius,
                ClientColors.getBackgroundColor().darker(0.85F));

    }




    public static void drawBlurredShadow(Object matrices, float x, float y, float width, float height, int blurRadius, Color color) {
        if (!Minced.getInstance().getModuleHandler().get(HUD.class).getEnableGlow().isEnabled()) return;
        width = width + blurRadius * 2;
        height = height + blurRadius * 2;
        x = x - blurRadius;
        y = y - blurRadius;

        int identifier = (int) (width * height + width * blurRadius);
        BlurredShadow shadow = shadowCache.get(identifier);
        if (shadow == null) {
            BufferedImage original = new BufferedImage((int) width, (int) height, BufferedImage.TYPE_INT_ARGB);
            Graphics g = original.getGraphics();
            g.setColor(new Color(-1));
            g.fillRect(blurRadius, blurRadius, (int) (width - blurRadius * 2), (int) (height - blurRadius * 2));
            g.dispose();
            GaussianFilter op = new GaussianFilter(blurRadius);
            BufferedImage blurred = op.filter(original, null);
            shadowCache.put(identifier, new BlurredShadow(blurred));
            return;
        }

        // the blurred white texture tinted with the shadow colour (it used to draw a flat, hard-edged box instead)
        Render2D.texture(shadow.id, x, y, width, height, color.getRGB());
    }

    /** Draws part of the texture last passed to RenderSystemCompat.setShaderTexture(0, ...). */
    public static void renderTexture(Object matrices, double x0, double y0, double width, double height, float u, float v, double regionWidth, double regionHeight, double textureWidth, double textureHeight) {
        Identifier texture = RenderSystemCompat.getShaderTexture();
        if (texture == null) return;
        Render2D.drawTexture(null, texture, (float) x0, (float) y0, (float) width, (float) height, u, v, (float) regionWidth, (float) regionHeight, (float) textureWidth, (float) textureHeight, -1);
    }

    public static void registerBufferedImageTexture(Identifier i, BufferedImage bi) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(bi, "png", baos);
            byte[] bytes = baos.toByteArray();
            registerTexture(i, bytes);
        } catch (Exception ignored) {
        }
    }
    public static void registerTexture(Identifier i, byte[] content) {
        try {
            ByteBuffer data = BufferUtils.createByteBuffer(content.length).put(content);
            data.flip();
            DynamicTexture tex = Compat.dynamicTexture("texture", NativeImage.read(data));
            // register right away on the render thread, so the next draw doesn't load a missing texture under this id
            if (RenderSystem.isOnRenderThread()) mc.getTextureManager().register(i, tex);
            else mc.execute(() -> mc.getTextureManager().register(i, tex));
        } catch (Exception ignored) {
        }
    }

    public static void verticalGradient(Object pPoseStack, float x, float y, float width, float height, Color startColor, Color endColor) {
        drawRoundGradient(pPoseStack, x, y, width, height, 1, endColor, startColor, endColor, startColor);


    }
    public static void horizontalGradient(Object pPoseStack, float x, float y, float width, float height, Color startColor, Color endColor) {

        drawRoundGradient(pPoseStack, x, y, width, height, 1, startColor, startColor, endColor, endColor);
    }

    public static @NotNull Vec3 projectCoordinates(@NotNull Vec3 pos) {
        Object camera = mc.getEntityRenderDispatcher().camera;
        if (camera == null) return new Vec3(0, 0, 0);
        int displayHeight = mc.getWindow().getScreenHeight();
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        Vector3f target = new Vector3f();

        Vec3 cameraPos = CameraCompat.getPos(camera);
        double deltaX = pos.x - cameraPos.x;
        double deltaY = pos.y - cameraPos.y;
        double deltaZ = pos.z - cameraPos.z;

        Vector4f transformedCoordinates = new Vector4f((float) deltaX, (float) deltaY, (float) deltaZ, 1.f).mul(lastWorldSpaceMatrix);
        // 26.x: the depth range changed (reversed from 26.2), so whether the point is in front of the camera comes from
        // the clip-space w instead of the projected depth; z is 0.5 in front of the camera, -1 behind it
        //? if >=26.1 {
        /*Vector4f clip = new Matrix4f(lastProjMat).mul(lastModMat).transform(new Vector4f(transformedCoordinates.x(), transformedCoordinates.y(), transformedCoordinates.z(), 1.0f));
        if (clip.w <= 0.01f) return new Vec3(0, 0, -1);
        double screenX = (clip.x / clip.w * 0.5 + 0.5) * mc.getWindow().getWidth();
        double screenY = (0.5 - clip.y / clip.w * 0.5) * mc.getWindow().getHeight();
        return new Vec3(screenX / mc.getWindow().getGuiScale(), screenY / mc.getWindow().getGuiScale(), 0.5);
        *///?} else {
        Matrix4f matrixProj = new Matrix4f(lastProjMat);
        Matrix4f matrixModel = new Matrix4f(lastModMat);
        matrixProj.mul(matrixModel).project(transformedCoordinates.x(), transformedCoordinates.y(), transformedCoordinates.z(), viewport, target);

        return new Vec3(target.x / mc.getWindow().getGuiScale(), (displayHeight - target.y) / mc.getWindow().getGuiScale(), target.z);
        //?}
    }
    public static void drawLineDebug(Vec3 start, Vec3 end, Color color) {
        DEBUG_LINE_QUEUE.add(new DebugLineAction(start, end, color));
    }

    private static double getEntityPrevX(Entity entity) {
        return entity.xOld;
    }
    private static double getEntityPrevY(Entity entity) {
        return entity.yOld;
    }
    private static double getEntityPrevZ(Entity entity) {
        return entity.zOld;
    }

    public record FillAction(AABB box, Color color) {
    }

    public record OutlineAction(AABB box, Color color, float lineWidth) {
    }

    public record FadeAction(AABB box, Color color, Color color2) {
    }

    public record FillSideAction(AABB box, Color color, Direction side) {
    }

    public record OutlineSideAction(AABB box, Color color, float lineWidth, Direction side) {
    }

    public record DebugLineAction(Vec3 start, Vec3 end, Color color) {
    }

    public record LineAction(Vec3 start, Vec3 end, Color color) {
    }

    public static class BlurredShadow {
        final Identifier id;

        public BlurredShadow(BufferedImage bufferedImage) {
            this.id = Texture.of("texture/remote/" + RandomStringUtils.randomAlphanumeric(16));
            registerBufferedImageTexture(id, bufferedImage);
        }

        public void bind() {
            free.minced.framework.render.RenderSystemCompat.setShaderTexture(0, id);
        }
    }

}
