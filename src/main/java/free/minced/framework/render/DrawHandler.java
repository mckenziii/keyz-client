package free.minced.framework.render;


import com.mojang.blaze3d.systems.RenderSystem;
import free.minced.Minced;
import free.minced.framework.color.ClientColors;
import free.minced.framework.color.ColorHandler;
import free.minced.framework.color.CustomColor;
import free.minced.framework.font.Fonts;
import free.minced.modules.impl.display.hud.HUD;
import free.minced.systems.SharedClass;
import free.minced.systems.theme.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.RotationAxis;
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

    public static void onRender3D(MatrixStack stack) {
        RenderSystemCompat.reset();
        if (!FILLED_QUEUE.isEmpty() || !FADE_QUEUE.isEmpty() || !FILLED_SIDE_QUEUE.isEmpty()) {
            BufferBuilder BUILDER = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

            FILLED_QUEUE.forEach(action -> setFilledBoxVertexes(BUILDER, stack.peek().getPositionMatrix(), action.box(), action.color()));

            FADE_QUEUE.forEach(action -> setFilledFadePoints(action.box(), BUILDER, stack.peek().getPositionMatrix(), action.color(), action.color2()));

            FILLED_SIDE_QUEUE.forEach(action -> setFilledSidePoints(BUILDER, stack.peek().getPositionMatrix(), action.box, action.color(), action.side()));

            free.minced.framework.render.RendererCompat.draw(BUILDER.end());

            FADE_QUEUE.clear();
            FILLED_SIDE_QUEUE.clear();
            FILLED_QUEUE.clear();
        }

        // Lines go through Minecraft's line shader (thick, LINE_WIDTH pixels) without a depth test.
        // (Plain DEBUG_LINES were 1px wide and nearly invisible, e.g. Trajectories' arc.)
        if (!OUTLINE_QUEUE.isEmpty() || !OUTLINE_SIDE_QUEUE.isEmpty() || !DEBUG_LINE_QUEUE.isEmpty() || !LINE_QUEUE.isEmpty()) {
            VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
            VertexConsumer lines = immediate.getBuffer(linesThroughWalls());

            OUTLINE_QUEUE.forEach(action -> setOutlinePoints(action.box(), matrixFrom(action.box().minX, action.box().minY, action.box().minZ), lines, action.color()));
            OUTLINE_SIDE_QUEUE.forEach(action -> setSideOutlinePoints(action.box, matrixFrom(action.box().minX, action.box().minY, action.box().minZ), lines, action.color(), action.side()));
            DEBUG_LINE_QUEUE.forEach(action -> {
                MatrixStack matrices = matrixFrom(action.start.getX(), action.start.getY(), action.start.getZ());
                vertexLine(matrices, lines, 0f, 0f, 0f, (float) (action.end.getX() - action.start.getX()), (float) (action.end.getY() - action.start.getY()), (float) (action.end.getZ() - action.start.getZ()), action.color);
            });
            LINE_QUEUE.forEach(action -> {
                MatrixStack matrices = matrixFrom(action.start.getX(), action.start.getY(), action.start.getZ());
                vertexLine(matrices, lines, 0f, 0f, 0f, (float) (action.end.getX() - action.start.getX()), (float) (action.end.getY() - action.start.getY()), (float) (action.end.getZ() - action.start.getZ()), action.color);
            });

            immediate.draw();
            OUTLINE_QUEUE.clear();
            OUTLINE_SIDE_QUEUE.clear();
            DEBUG_LINE_QUEUE.clear();
            LINE_QUEUE.clear();
        }
    }

    /** Width in pixels of the 3D lines drawn by DrawHandler (trajectory arcs, ESP and block outlines). */
    private static final float LINE_WIDTH = 2.5f;

    public static void setOutlinePoints(Box box, MatrixStack matrices, VertexConsumer buffer, Color color) {
        box = box.offset(new Vec3d(box.minX, box.minY, box.minZ).negate());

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
    public static Box interpolatedBox(Entity e) {
        float delta = mc.getRenderTickCounter().getTickProgress(false);
        double x = e.lastRenderX + (e.getX() - e.lastRenderX) * delta;
        double y = e.lastRenderY + (e.getY() - e.lastRenderY) * delta;
        double z = e.lastRenderZ + (e.getZ() - e.lastRenderZ) * delta;
        return e.getBoundingBox().offset(x - e.getX(), y - e.getY(), z - e.getZ());
    }

    public static void drawLine(@NotNull Vec3d start, @NotNull Vec3d end, @NotNull Color color) {
        LINE_QUEUE.add(new LineAction(start, end, color));
    }

    public static void setSideOutlinePoints(Box box, MatrixStack matrices, VertexConsumer buffer, Color color, Direction dir) {
        box = box.offset(new Vec3d(box.minX, box.minY, box.minZ).negate());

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

    public static void setFilledSidePoints(BufferBuilder buffer, Matrix4f matrix, Box box, Color c, Direction dir) {
        Object cam = mc.getEntityRenderDispatcher().camera;
        float minX = (float) (box.minX - CameraCompat.getPos(cam).getX());
        float minY = (float) (box.minY - CameraCompat.getPos(cam).getY());
        float minZ = (float) (box.minZ - CameraCompat.getPos(cam).getZ());
        float maxX = (float) (box.maxX - CameraCompat.getPos(cam).getX());
        float maxY = (float) (box.maxY - CameraCompat.getPos(cam).getY());
        float maxZ = (float) (box.maxZ - CameraCompat.getPos(cam).getZ());

        if (dir == Direction.DOWN) {
            buffer.vertex(matrix, minX, minY, minZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, minY, minZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, minY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, minX, minY, maxZ).color(c.getRGB());
        }

        if (dir == Direction.NORTH) {
            buffer.vertex(matrix, minX, minY, minZ).color(c.getRGB());
            buffer.vertex(matrix, minX, maxY, minZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, maxY, minZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, minY, minZ).color(c.getRGB());
        }

        if (dir == Direction.EAST) {
            buffer.vertex(matrix, maxX, minY, minZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, maxY, minZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, maxY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, minY, maxZ).color(c.getRGB());
        }
        if (dir == Direction.SOUTH) {
            buffer.vertex(matrix, minX, minY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, minY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, maxY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, minX, maxY, maxZ).color(c.getRGB());
        }

        if (dir == Direction.WEST) {
            buffer.vertex(matrix, minX, minY, minZ).color(c.getRGB());
            buffer.vertex(matrix, minX, minY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, minX, maxY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, minX, maxY, minZ).color(c.getRGB());
        }

        if (dir == Direction.UP) {
            buffer.vertex(matrix, minX, maxY, minZ).color(c.getRGB());
            buffer.vertex(matrix, minX, maxY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, maxY, maxZ).color(c.getRGB());
            buffer.vertex(matrix, maxX, maxY, minZ).color(c.getRGB());
        }
    }


    public static void setFilledBoxVertexes(@NotNull BufferBuilder bufferBuilder, Matrix4f m, @NotNull Box box, @NotNull Color c) {
        Object cam = mc.getEntityRenderDispatcher().camera;
        float minX = (float) (box.minX - CameraCompat.getPos(cam).getX());
        float minY = (float) (box.minY - CameraCompat.getPos(cam).getY());
        float minZ = (float) (box.minZ - CameraCompat.getPos(cam).getZ());
        float maxX = (float) (box.maxX - CameraCompat.getPos(cam).getX());
        float maxY = (float) (box.maxY - CameraCompat.getPos(cam).getY());
        float maxZ = (float) (box.maxZ - CameraCompat.getPos(cam).getZ());

        bufferBuilder.vertex(m, minX, minY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, minY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, minY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, minX, minY, maxZ).color(c.getRGB());

        bufferBuilder.vertex(m, minX, minY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, minX, maxY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, maxY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, minY, minZ).color(c.getRGB());

        bufferBuilder.vertex(m, maxX, minY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, maxY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, maxY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, minY, maxZ).color(c.getRGB());

        bufferBuilder.vertex(m, minX, minY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, minY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, maxY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, minX, maxY, maxZ).color(c.getRGB());

        bufferBuilder.vertex(m, minX, minY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, minX, minY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, minX, maxY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, minX, maxY, minZ).color(c.getRGB());

        bufferBuilder.vertex(m, minX, maxY, minZ).color(c.getRGB());
        bufferBuilder.vertex(m, minX, maxY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, maxY, maxZ).color(c.getRGB());
        bufferBuilder.vertex(m, maxX, maxY, minZ).color(c.getRGB());
    }

    public static void setFilledFadePoints(Box box, BufferBuilder buffer, Matrix4f posMatrix, Color c, Color c1) {
        Object cam = mc.getEntityRenderDispatcher().camera;
        float minX = (float) (box.minX - CameraCompat.getPos(cam).getX());
        float minY = (float) (box.minY - CameraCompat.getPos(cam).getY());
        float minZ = (float) (box.minZ - CameraCompat.getPos(cam).getZ());
        float maxX = (float) (box.maxX - CameraCompat.getPos(cam).getX());
        float maxY = (float) (box.maxY - CameraCompat.getPos(cam).getY());
        float maxZ = (float) (box.maxZ - CameraCompat.getPos(cam).getZ());

        free.minced.framework.render.RenderSystemCompat.enableCull();

        buffer.vertex(posMatrix, minX, minY, minZ).color(c.getRGB());
        buffer.vertex(posMatrix, minX, maxY, minZ).color(c1.getRGB());
        buffer.vertex(posMatrix, maxX, maxY, minZ).color(c1.getRGB());
        buffer.vertex(posMatrix, maxX, minY, minZ).color(c.getRGB());

        buffer.vertex(posMatrix, maxX, minY, minZ).color(c.getRGB());
        buffer.vertex(posMatrix, maxX, maxY, minZ).color(c1.getRGB());
        buffer.vertex(posMatrix, maxX, maxY, maxZ).color(c1.getRGB());
        buffer.vertex(posMatrix, maxX, minY, maxZ).color(c.getRGB());

        buffer.vertex(posMatrix, minX, minY, maxZ).color(c.getRGB());
        buffer.vertex(posMatrix, maxX, minY, maxZ).color(c.getRGB());
        buffer.vertex(posMatrix, maxX, maxY, maxZ).color(c1.getRGB());
        buffer.vertex(posMatrix, minX, maxY, maxZ).color(c1.getRGB());

        buffer.vertex(posMatrix, minX, minY, minZ).color(c.getRGB());
        buffer.vertex(posMatrix, minX, minY, maxZ).color(c.getRGB());
        buffer.vertex(posMatrix, minX, maxY, maxZ).color(c1.getRGB());
        buffer.vertex(posMatrix, minX, maxY, minZ).color(c1.getRGB());

        buffer.vertex(posMatrix, minX, maxY, minZ).color(c1.getRGB());
        buffer.vertex(posMatrix, minX, maxY, maxZ).color(c1.getRGB());
        buffer.vertex(posMatrix, maxX, maxY, maxZ).color(c1.getRGB());
        buffer.vertex(posMatrix, maxX, maxY, minZ).color(c1.getRGB());

        free.minced.framework.render.RenderSystemCompat.disableCull();
    }

    /** One line segment for the line shader: position, colour, direction (normal) and width. */
    public static void vertexLine(@NotNull MatrixStack matrices, @NotNull VertexConsumer buffer, float x1, float y1, float z1, float x2, float y2, float z2, @NotNull Color lineColor) {
        MatrixStack.Entry entry = matrices.peek();
        Vector3f normalVec = getNormal(x1, y1, z1, x2, y2, z2);
        buffer.vertex(entry, x1, y1, z1).color(lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), lineColor.getAlpha()).normal(entry, normalVec).lineWidth(LINE_WIDTH);
        buffer.vertex(entry, x2, y2, z2).color(lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), lineColor.getAlpha()).normal(entry, normalVec).lineWidth(LINE_WIDTH);
    }

    public static @NotNull Vector3f getNormal(float x1, float y1, float z1, float x2, float y2, float z2) {
        float xNormal = x2 - x1;
        float yNormal = y2 - y1;
        float zNormal = z2 - z1;
        float normalSqrt = MathHelper.sqrt(xNormal * xNormal + yNormal * yNormal + zNormal * zNormal);

        return new Vector3f(xNormal / normalSqrt, yNormal / normalSqrt, zNormal / normalSqrt);
    }
    public static @NotNull MatrixStack matrixFrom(double x, double y, double z) {
        MatrixStack matrices = new MatrixStack();

        net.minecraft.client.render.Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180.0F));

        Vec3d cameraPos = CameraCompat.getPos(camera);
        matrices.translate(x - cameraPos.x, y - cameraPos.y, z - cameraPos.z);

        return matrices;
    }
    public static void setupRender() {
    }

    public static void endRender() {
    }
    public static double getScaleFactor() {
        return mc.getWindow().getScaleFactor();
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

    public static void drawGPS(DrawContext poseStack) {

        if (SharedClass.GPS_POSITION != null) {
            float dst = getDistance(SharedClass.GPS_POSITION);
            float xOffset = mc.getWindow().getScaledWidth() / 2f;
            float yOffset = mc.getWindow().getScaledHeight() / 2f;
            float yaw = getRotations(new Vec2f(SharedClass.GPS_POSITION.getX(), SharedClass.GPS_POSITION.getZ())) - mc.player.getYaw();
            poseStack.getMatrices().translate(xOffset, yOffset);
            poseStack.getMatrices().rotate(yaw * (float) Math.PI / 180.0F);
            poseStack.getMatrices().translate(-xOffset, -yOffset);
            drawTracerPointer(poseStack, xOffset, yOffset - 50, 0.5F, Minced.getInstance().getThemeHandler().getTheme().getFirstColor().getRGB());
            poseStack.getMatrices().translate(xOffset, yOffset);
            poseStack.getMatrices().rotate(-yaw * (float) Math.PI / 180.0F);
            poseStack.getMatrices().translate(-xOffset, -yOffset);

            Fonts.SEMI_15.drawCenteredString(poseStack.getMatrices(), "GPS (" + (int) dst + " blocks)", (float) (Math.sin(Math.toRadians(yaw)) * 50f) + xOffset, (float) (yOffset - (Math.cos(Math.toRadians(yaw)) * 50f)) - 23, -1);

            if (dst < 10)
                SharedClass.GPS_POSITION = null;
        }
    }
    public static void drawTracerPointer(DrawContext matrices, float x, float y, float size, int color) {
        drawArrow(matrices, x, y, size + 8, new Color(color));
    }
    public static double absSinAnimation(double input) {
        return Math.abs(1 + Math.sin(input)) / 2;
    }
    private static net.minecraft.client.render.RenderLayer linesThroughWalls;

    /**
     * Vanilla's line layer (normals + line width) without the depth test, so rings show through walls.
     * The RenderSystemCompat depth calls don't affect vanilla layers, which is why this needs its own pipeline.
     */
    public static net.minecraft.client.render.RenderLayer linesThroughWalls() {
        if (linesThroughWalls == null) {
            com.mojang.blaze3d.pipeline.RenderPipeline pipeline = net.minecraft.client.gl.RenderPipelines.register(
                    com.mojang.blaze3d.pipeline.RenderPipeline.builder(net.minecraft.client.gl.RenderPipelines.RENDERTYPE_LINES_SNIPPET)
                            .withLocation(Identifier.of("minced", "pipeline/lines_through_walls"))
                            .withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST)
                            .withDepthWrite(false)
                            .build());
            linesThroughWalls = net.minecraft.client.render.RenderLayer.of("minced_lines_through_walls",
                    net.minecraft.client.render.RenderSetup.builder(pipeline).build());
        }
        return linesThroughWalls;
    }

    public static void drawTargetEsp(MatrixStack stack, Entity target) {
        float tickDelta = mc.getRenderTickCounter().getTickProgress(false);
        double cs = prevCircleStep + (circleStep - prevCircleStep) * tickDelta;
        double prevX = getEntityPrevX(target);
        double prevY = getEntityPrevY(target);
        double prevZ = getEntityPrevZ(target);
        Object cam = mc.getEntityRenderDispatcher().camera;
        Vec3d camPos = CameraCompat.getPos(cam);
        double x = prevX + (target.getX() - prevX) * tickDelta - camPos.getX();
        double y = prevY + (target.getY() - prevY) * tickDelta - camPos.getY();
        double z = prevZ + (target.getZ() - prevZ) * tickDelta - camPos.getZ();

        double radius = Math.max(target.getWidth() * 0.8, 0.65);
        double baseY = y + 0.06;
        double wave = Math.sin(cs) * 0.03;
        double ringY = baseY + wave;

        Color ringColor = ColorHandler.applyOpacity(ClientColors.getTheme().getAccentColor(), 190);
        int points = 64;
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        VertexConsumer buffer = immediate.getBuffer(linesThroughWalls());
        MatrixStack.Entry entry = stack.peek();

        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;
            double nextAngle = Math.PI * 2.0 * (i + 1) / points;
            float x1 = (float) (x + Math.cos(angle) * radius);
            float z1 = (float) (z + Math.sin(angle) * radius);
            float x2 = (float) (x + Math.cos(nextAngle) * radius);
            float z2 = (float) (z + Math.sin(nextAngle) * radius);
            Vector3f normal = getNormal(x1, (float) ringY, z1, x2, (float) ringY, z2);

            buffer.vertex(entry, x1, (float) ringY, z1).color(ringColor.getRGB()).normal(entry, normal).lineWidth(2.0f);
            buffer.vertex(entry, x2, (float) ringY, z2).color(ringColor.getRGB()).normal(entry, normal).lineWidth(2.0f);
        }

        immediate.draw();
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
    public static void drawArrow(DrawContext matrices, float x, float y, float size1, Color color) {
        org.joml.Matrix3x2f m = matrices.getMatrices();
        org.joml.Vector2f center = m.transformPosition(x, y + size1 / 2f, new org.joml.Vector2f());
        float degrees = (float) Math.toDegrees(Math.atan2(m.m01, m.m00));
        Minced.getInstance().getRenderCore().getTexturePipeline().drawTexture(SharedClass.ARROW_LOCATION,
                center.x - size1 / 2f, center.y - size1 / 2f, size1, size1, 0f, 0f, 1f, 1f,
                free.minced.framework.render2.ColorUtil.textureColors(color.getRGB()), new float[4], 1f, degrees);
    }
    public static float getRotations(Vec2f vec) {
        if (mc.player == null) return 0;
        double x = vec.x - mc.player.getX();
        double z = vec.y - mc.player.getZ();
        return (float) -(Math.atan2(x, z) * (180 / Math.PI));
    }

    public static int getDistance(BlockPos bp) {
        double d0 = mc.player.getX() - bp.getX();
        double d2 = mc.player.getZ() - bp.getZ();
        return (int) (MathHelper.sqrt((float) (d0 * d0 + d2 * d2)));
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
            NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "texture", NativeImage.read(data));
            // register right away on the render thread, so the next draw doesn't load a missing texture under this id
            if (RenderSystem.isOnRenderThread()) mc.getTextureManager().registerTexture(i, tex);
            else mc.execute(() -> mc.getTextureManager().registerTexture(i, tex));
        } catch (Exception ignored) {
        }
    }

    public static void verticalGradient(Object pPoseStack, float x, float y, float width, float height, Color startColor, Color endColor) {
        drawRoundGradient(pPoseStack, x, y, width, height, 1, endColor, startColor, endColor, startColor);


    }
    public static void horizontalGradient(Object pPoseStack, float x, float y, float width, float height, Color startColor, Color endColor) {

        drawRoundGradient(pPoseStack, x, y, width, height, 1, startColor, startColor, endColor, endColor);
    }

    public static @NotNull Vec3d projectCoordinates(@NotNull Vec3d pos) {
        Object camera = mc.getEntityRenderDispatcher().camera;
        if (camera == null) return new Vec3d(0, 0, 0);
        int displayHeight = mc.getWindow().getHeight();
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        Vector3f target = new Vector3f();

        Vec3d cameraPos = CameraCompat.getPos(camera);
        double deltaX = pos.x - cameraPos.x;
        double deltaY = pos.y - cameraPos.y;
        double deltaZ = pos.z - cameraPos.z;

        Vector4f transformedCoordinates = new Vector4f((float) deltaX, (float) deltaY, (float) deltaZ, 1.f).mul(lastWorldSpaceMatrix);
        Matrix4f matrixProj = new Matrix4f(lastProjMat);
        Matrix4f matrixModel = new Matrix4f(lastModMat);
        matrixProj.mul(matrixModel).project(transformedCoordinates.x(), transformedCoordinates.y(), transformedCoordinates.z(), viewport, target);

        return new Vec3d(target.x / mc.getWindow().getScaleFactor(), (displayHeight - target.y) / mc.getWindow().getScaleFactor(), target.z);
    }
    public static void drawLineDebug(Vec3d start, Vec3d end, Color color) {
        DEBUG_LINE_QUEUE.add(new DebugLineAction(start, end, color));
    }

    private static double getEntityPrevX(Entity entity) {
        return entity.lastRenderX;
    }
    private static double getEntityPrevY(Entity entity) {
        return entity.lastRenderY;
    }
    private static double getEntityPrevZ(Entity entity) {
        return entity.lastRenderZ;
    }

    public record FillAction(Box box, Color color) {
    }

    public record OutlineAction(Box box, Color color, float lineWidth) {
    }

    public record FadeAction(Box box, Color color, Color color2) {
    }

    public record FillSideAction(Box box, Color color, Direction side) {
    }

    public record OutlineSideAction(Box box, Color color, float lineWidth, Direction side) {
    }

    public record DebugLineAction(Vec3d start, Vec3d end, Color color) {
    }

    public record LineAction(Vec3d start, Vec3d end, Color color) {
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
