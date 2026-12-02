package free.minced.framework.render2;

import free.minced.Minced;
import free.minced.framework.render2.shader.RenderCore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

public class Render2D {

    public static void rect(float x, float y, float width, float height, int color) {
        rect(x, y, width, height, color, 0);
    }

    public static void rect(float x, float y, float width, float height, int color, float radius) {
        getCore().getRectPipeline().drawRect(x, y, width, height, ColorUtil.solid(color), new float[]{radius, radius, radius, radius});
    }

    public static void rect(float x, float y, float width, float height, int color, float topLeft, float topRight, float bottomRight, float bottomLeft) {
        getCore().getRectPipeline().drawRect(x, y, width, height, ColorUtil.solid(color), new float[]{topLeft, topRight, bottomRight, bottomLeft});
    }

    public static void gradientRect(float x, float y, float width, float height, int[] colors, float radius) {
        getCore().getRectPipeline().drawRect(x, y, width, height, colors, new float[]{radius, radius, radius, radius});
    }

    // Texture rendering methods
    public static void texture(Identifier id, float x, float y, float width, float height, int color) {
        texture(id, x, y, width, height, 0.0f, 0.0f, 1.0f, 1.0f, color, 1.0f, 0.0f);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float smoothness, int color) {
        texture(id, x, y, width, height, 0.0f, 0.0f, 1.0f, 1.0f, color, smoothness, 0.0f);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float smoothness, float radius, int color) {
        texture(id, x, y, width, height, 0.0f, 0.0f, 1.0f, 1.0f, color, smoothness, radius);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int color) {
        texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, 0.0f);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int color, float radius) {
        texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, radius);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int color, float smoothness, float radius) {
        int[] colors = ColorUtil.textureColors(color);
        float[] radii = new float[]{radius, radius, radius, radius};
        getCore().getTexturePipeline().drawTexture(id, x, y, width, height, u0, v0, u1, v1, colors, radii, smoothness);
    }

    public static void drawTexture(GuiGraphics context, Identifier id, float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight, float textureWidth, float textureHeight, int color) {
        float u0 = u / textureWidth;
        float v0 = v / textureHeight;
        float u1 = (u + regionWidth) / textureWidth;
        float v1 = (v + regionHeight) / textureHeight;
        texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, 0.0f);
    }

    public static void drawTexture(GuiGraphics context, Identifier id, float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight, float textureWidth, float textureHeight, int color, float radius) {
        float u0 = u / textureWidth;
        float v0 = v / textureHeight;
        float u1 = (u + regionWidth) / textureWidth;
        float v1 = (v + regionHeight) / textureHeight;
        texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, radius);
    }

    public static void drawSprite(TextureAtlasSprite sprite, float x, float y, float width, float height, int color) {
        drawSprite(sprite, x, y, width, height, color, true);
    }

    public static void drawSprite(TextureAtlasSprite sprite, float x, float y, float width, float height, int color, boolean pixelPerfect) {
        if (sprite == null || width == 0.0f || height == 0.0f) {
            return;
        }
        float smoothness = pixelPerfect ? 1.0f : 0.0f;
        texture(sprite.atlasLocation(), x, y, width, height, sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1(), color, smoothness, 0.0f);
    }

    public static void drawSpriteSmooth(TextureAtlasSprite sprite, float x, float y, float width, float height, int color) {
        drawSprite(sprite, x, y, width, height, color, false);
    }

    public static void drawFramebufferTexture(int textureId, float x, float y, float width, float height, float r, float g, float b, float a) {
        int color = (int)(a * 255.0f) << 24 | (int)(r * 255.0f) << 16 | (int)(g * 255.0f) << 8 | (int)(b * 255.0f);
        int[] colors = ColorUtil.framebufferColors(color);
        float[] radii = new float[]{0.0f, 0.0f, 0.0f, 0.0f};
        getCore().getTexturePipeline().drawFramebufferTexture(textureId, x, y, width, height, colors, radii, a);
    }

    public static void outline(float x, float y, float width, float height, float thickness, int color, float radius) {
        getCore().getOutlinePipeline().drawOutline(x, y, width, height, ColorUtil.solid8(color), new float[]{thickness,thickness,thickness,thickness,thickness,thickness,thickness,thickness}, new float[]{radius,radius,radius,radius}, 1);
    }

    public static void blur(float x, float y, float width, float height, float blurRadius, int tintColor) {
        getCore().getBlurPipeline().drawBlur(x, y, width, height, blurRadius, new float[]{0,0,0,0}, tintColor);
    }

    private static RenderCore getCore() {
        return Minced.getInstance().getRenderCore();
    }
}