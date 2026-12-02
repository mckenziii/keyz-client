package free.minced.compat;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

/**
 * Modern Minecraft's GUI draw context, for KeYZ's GUI code on old Minecraft. It carries KeYZ's transform stack
 * (applied to OpenGL's matrix for each vanilla draw) and draws with the old game's helpers.
 */
public final class DrawContext {
    private final MinecraftClient client;
    private final MatrixStack matrices;

    public DrawContext(MinecraftClient client) {
        this(client, new MatrixStack());
    }

    public DrawContext(MinecraftClient client, MatrixStack matrices) {
        this.client = client;
        this.matrices = matrices;
    }

    public MatrixStack getMatrices() {
        return this.matrices;
    }

    public int getScaledWindowWidth() {
        return Window.get().getScaledWidth();
    }

    public int getScaledWindowHeight() {
        return Window.get().getScaledHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        this.matrices.applyToGl();
        DrawableHelper.fill(x1, y1, x2, y2, color);
        this.matrices.restoreGl();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public int drawText(TextRenderer renderer, String text, int x, int y, int color, boolean shadow) {
        this.matrices.applyToGl();
        int end = renderer.draw(text, (float) x, (float) y, color, shadow);
        this.matrices.restoreGl();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        return end;
    }

    public int drawText(TextRenderer renderer, Text text, int x, int y, int color, boolean shadow) {
        return this.drawText(renderer, text.asFormattedString(), x, y, color, shadow);
    }

    public int drawTextWithShadow(TextRenderer renderer, String text, int x, int y, int color) {
        return this.drawText(renderer, text, x, y, color, true);
    }

    public int drawTextWithShadow(TextRenderer renderer, Text text, int x, int y, int color) {
        return this.drawText(renderer, text, x, y, color, true);
    }

    public void drawCenteredTextWithShadow(TextRenderer renderer, String text, int centerX, int y, int color) {
        this.drawText(renderer, text, centerX - renderer.getStringWidth(text) / 2, y, color, true);
    }

    public void drawCenteredTextWithShadow(TextRenderer renderer, Text text, int centerX, int y, int color) {
        this.drawCenteredTextWithShadow(renderer, text.asFormattedString(), centerX, y, color);
    }

    /** An item as in an inventory slot (16x16 at x, y). */
    public void drawItem(ItemStack stack, int x, int y) {
        if (Compat.isEmpty(stack)) return;
        this.matrices.applyToGl();
        GlStateManager.enableDepthTest();
        DiffuseLighting.enable();
        GlStateManager.enableRescaleNormal();
        //? if >=1.12 {
        this.client.getItemRenderer().method_12461(stack, x, y);
        //?} else
        /*this.client.getItemRenderer().renderInGuiWithOverrides(stack, x, y);*/
        DiffuseLighting.disable();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableDepthTest();
        this.matrices.restoreGl();
    }

    /** The count and durability bar drawn over an item in a slot. */
    public void drawItemInSlot(TextRenderer renderer, ItemStack stack, int x, int y) {
        if (Compat.isEmpty(stack)) return;
        this.matrices.applyToGl();
        this.client.getItemRenderer().renderGuiItemOverlay(renderer, stack, x, y);
        this.matrices.restoreGl();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Part of a texture: the (u, v, width, height) region of a textureWidth x textureHeight image at x, y. */
    public void drawTexture(Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        this.client.getTextureManager().bindTexture(texture);
        GlStateManager.enableBlend();
        this.matrices.applyToGl();
        DrawableHelper.drawTexture(x, y, u, v, width, height, (float) textureWidth, (float) textureHeight);
        this.matrices.restoreGl();
    }

    /** Clips drawing to a GUI-space rectangle until {@link #disableScissor()}. */
    public void enableScissor(int x1, int y1, int x2, int y2) {
        double scale = Window.get().getScaleFactor();
        int height = Window.get().getFramebufferHeight();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (x1 * scale), (int) (height - y2 * scale), Math.max(0, (int) ((x2 - x1) * scale)), Math.max(0, (int) ((y2 - y1) * scale)));
    }

    public void disableScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
