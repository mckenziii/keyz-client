package free.minced.framework.render;

import com.mojang.blaze3d.platform.GlStateManager;
import free.minced.compat.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

/**
 * The RenderSystem state switches KeYZ's 3D overlays use. On old Minecraft they take effect straight away
 * (through GlStateManager). {@link #reset()} sets the overlay defaults: no depth test (visible through walls), no
 * culling, translucent blending, nothing written to the depth buffer; the Render3DEvent hook puts vanilla's state
 * back afterwards ({@link #restoreVanilla()}).
 */
public final class RenderSystemCompat {
    private static Identifier texture;

    private RenderSystemCompat() {
    }

    /** Back to the overlay defaults; called before each 3D overlay. */
    public static void reset() {
        GlStateManager.disableDepthTest();
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        texture = null;
    }

    /** The world-drawing state vanilla expects, put back after KeYZ's overlays. */
    public static void restoreVanilla() {
        GlStateManager.enableDepthTest();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture();
        GlStateManager.enableAlphaTest();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glLineWidth(1.0F);
    }

    public static void disableDepthTest() {
        GlStateManager.disableDepthTest();
    }

    public static void enableDepthTest() {
        GlStateManager.enableDepthTest();
    }

    public static void disableCull() {
        GlStateManager.disableCull();
    }

    public static void enableCull() {
        GlStateManager.enableCull();
    }

    public static void enableBlend() {
        GlStateManager.enableBlend();
    }

    /** Drawing without blending is never wanted for these overlays, so this only resets to normal blending. */
    public static void disableBlend() {
        defaultBlendFunc();
    }

    public static void defaultBlendFunc() {
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
    }

    public static void blendFunc(int src, int dst) {
        GlStateManager.blendFunc(src, dst);
    }

    /** Additive blending when the destination factor is ONE (by GL value or by an enum named ONE). */
    public static void blendFunc(Object srcFactor, Object dstFactor) {
        boolean additive = dstFactor instanceof Integer ? (Integer) dstFactor == GL11.GL_ONE : "ONE".equals(String.valueOf(dstFactor));
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, additive ? GL11.GL_ONE : GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** The shader came from the vertex format on modern Minecraft; old Minecraft draws fixed-function. */
    public static void setShader(java.util.function.Supplier<?> supplier) {
    }

    /** Binds a texture for the next textured draw (format POSITION_TEXTURE_COLOR). */
    public static void setShaderTexture(int unit, Identifier id) {
        if (unit != 0) return;
        texture = id;
        if (id != null) MinecraftClient.getInstance().getTextureManager().bindTexture(id);
    }

    public static Identifier getShaderTexture() {
        return texture;
    }

    public static void setShaderColor(float r, float g, float b, float a) {
        GlStateManager.color(r, g, b, a);
    }

    public static void depthMask(boolean flag) {
        GlStateManager.depthMask(flag);
    }

    public static void lineWidth(float width) {
        GL11.glLineWidth(width);
    }

    public static boolean isOnRenderThread() {
        return RenderSystem.isOnRenderThread();
    }

    public static void recordRenderCall(Runnable runnable) {
        MinecraftClient.getInstance().submit(runnable);
    }
}
