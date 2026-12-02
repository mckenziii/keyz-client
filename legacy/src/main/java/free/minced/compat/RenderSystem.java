package free.minced.compat;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

/** The RenderSystem calls KeYZ makes, done through old Minecraft's GlStateManager (so its state cache stays right). */
public final class RenderSystem {
    private RenderSystem() {
    }

    public static void enableBlend() {
        GlStateManager.enableBlend();
    }

    public static void disableBlend() {
        GlStateManager.disableBlend();
    }

    public static void defaultBlendFunc() {
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
    }

    public static void blendFunc(int src, int dst) {
        GlStateManager.blendFunc(src, dst);
    }

    public static void blendFuncSeparate(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        GlStateManager.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
    }

    public static void enableDepthTest() {
        GlStateManager.enableDepthTest();
    }

    public static void disableDepthTest() {
        GlStateManager.disableDepthTest();
    }

    public static void depthMask(boolean mask) {
        GlStateManager.depthMask(mask);
    }

    public static void depthFunc(int func) {
        GlStateManager.depthFunc(func);
    }

    public static void enableCull() {
        GlStateManager.enableCull();
    }

    public static void disableCull() {
        GlStateManager.disableCull();
    }

    public static void enableTexture() {
        GlStateManager.enableTexture();
    }

    public static void disableTexture() {
        GlStateManager.disableTexture();
    }

    public static void setShaderColor(float r, float g, float b, float a) {
        GlStateManager.color(r, g, b, a);
    }

    public static void setShaderTexture(int unit, Identifier texture) {
        MinecraftClient.getInstance().getTextureManager().bindTexture(texture);
    }

    public static void setShaderTexture(int unit, int texture) {
        GlStateManager.bindTexture(texture);
    }

    public static void lineWidth(float width) {
        GL11.glLineWidth(width);
    }

    public static boolean isOnRenderThread() {
        return MinecraftClient.getInstance().isOnThread();
    }
}
