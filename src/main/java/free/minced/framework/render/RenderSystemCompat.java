package free.minced.framework.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

/**
 * Stand-in for the RenderSystem state switches that Minecraft 1.21.5 removed (depth test, cull,
 * blend, shader texture). In 1.21.11 that state is baked into a RenderPipeline, so these calls only
 * record what the caller asked for, and {@link RendererCompat#draw} picks a pipeline that matches.
 * <p>
 * The defaults suit 3D overlays: no depth test (visible through walls), no culling, translucent
 * blending, nothing written to the depth buffer.
 */
public final class RenderSystemCompat {
    private static final int GL_ONE = 1;

    static boolean depthTest;
    static boolean depthWrite;
    static boolean cull;
    static boolean additive;
    static Identifier texture;

    static {
        reset();
    }

    private RenderSystemCompat() {
    }

    /** Back to the overlay defaults; called at the start of each 3D render pass. */
    public static void reset() {
        depthTest = false;
        depthWrite = false;
        cull = false;
        additive = false;
        texture = null;
    }

    public static void disableDepthTest() {
        depthTest = false;
    }

    public static void enableDepthTest() {
        depthTest = true;
    }

    public static void disableCull() {
        cull = false;
    }

    public static void enableCull() {
        cull = true;
    }

    public static void enableBlend() {
    }

    /** Drawing without blending is never wanted for these overlays, so this only resets to normal blending. */
    public static void disableBlend() {
        additive = false;
    }

    public static void defaultBlendFunc() {
        additive = false;
    }

    public static void blendFunc(int src, int dst) {
        additive = dst == GL_ONE;
    }

    public static void blendFunc(Object srcFactor, Object dstFactor) {
        additive = dstFactor instanceof Integer i ? i == GL_ONE : "ONE".equals(String.valueOf(dstFactor));
    }

    /** The shader now comes from the buffer's vertex format. */
    public static void setShader(java.util.function.Supplier<?> supplier) {
    }

    public static void setShaderTexture(int unit, Identifier id) {
        if (unit == 0) texture = id;
    }

    public static Identifier getShaderTexture() {
        return texture;
    }

    /** No global shader color in 1.21.11; colors must be part of the vertices. */
    public static void setShaderColor(float r, float g, float b, float a) {
    }

    public static void depthMask(boolean flag) {
        depthWrite = flag;
    }

    /** OpenGL core profile only draws 1px lines. */
    public static void lineWidth(float width) {
    }

    public static boolean isOnRenderThread() {
        return RenderSystem.isOnRenderThread();
    }

    public static void recordRenderCall(Runnable runnable) {
        MinecraftClient.getInstance().execute(runnable);
    }
}
