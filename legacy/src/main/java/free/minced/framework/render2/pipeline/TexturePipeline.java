package free.minced.framework.render2.pipeline;

import java.lang.reflect.Field;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import free.minced.compat.Compat;
import org.lwjgl.opengl.GL11;
import free.minced.compat.MemoryUtil;
import free.minced.framework.render2.backend.GlShaderDraw;

public class TexturePipeline {
    private static final int BUFFER_SIZE = 256;
    private ByteBuffer dataBuffer;
    private boolean initialized = false;

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(256);
        this.initialized = true;
    }

    public void drawTexture(Identifier textureId, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int[] colors, float[] radii, float smoothness) {
        this.drawTexture(textureId, x, y, width, height, u0, v0, u1, v1, colors, radii, smoothness, 0.0f);
    }

    public void drawTexture(Identifier textureId, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int[] colors, float[] radii, float smoothness, float rotation) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) return;
        client.getTextureManager().bindTexture(textureId);
        net.minecraft.client.texture.Texture texture = client.getTextureManager().getTexture(textureId);
        if (texture == null) return;
        int textureGlId = Compat.glTextureId(texture);
        if (textureGlId <= 0) return;
        this.ensureInitialized();
        int framebufferWidth = client.getWindow().getFramebufferWidth();
        int framebufferHeight = client.getWindow().getFramebufferHeight();
        float guiScale = (float) client.getWindow().getScaleFactor();
        float screenWidth = (float) framebufferWidth / guiScale;
        float screenHeight = (float) framebufferHeight / guiScale;
        prepareUniformData(x, y, width, height, u0, v0, u1, v1, screenWidth, screenHeight, guiScale, colors, radii, smoothness, rotation);
        uploadAndDraw(client, textureGlId);
    }

    public void drawFramebufferTexture(int textureId, float x, float y, float width, float height, int[] colors, float[] radii, float alpha) {
        if (textureId <= 0) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) return;
        this.ensureInitialized();
        int framebufferWidth = client.getWindow().getFramebufferWidth();
        int framebufferHeight = client.getWindow().getFramebufferHeight();
        float guiScale = (float) client.getWindow().getScaleFactor();
        float screenWidth = (float) framebufferWidth / guiScale;
        float screenHeight = (float) framebufferHeight / guiScale;
        prepareUniformData(x, y, width, height, 0.0f, 0.0f, 1.0f, 1.0f, screenWidth, screenHeight, guiScale, colors, radii, 1.0f, 0.0f);
        uploadAndDraw(client, textureId);
    }

    private void prepareUniformData(float x, float y, float w, float h, float u0, float v0, float u1, float v1, float screenWidth, float screenHeight, float guiScale, int[] colors, float[] radii, float smoothness, float rotation) {
        this.dataBuffer.clear();
        this.dataBuffer.putFloat(screenWidth);
        this.dataBuffer.putFloat(screenHeight);
        this.dataBuffer.putFloat(smoothness);
        this.dataBuffer.putFloat(guiScale);
        this.dataBuffer.putFloat(x);
        this.dataBuffer.putFloat(y);
        this.dataBuffer.putFloat(w);
        this.dataBuffer.putFloat(h);
        this.dataBuffer.putFloat(u0);
        this.dataBuffer.putFloat(v0);
        this.dataBuffer.putFloat(u1);
        this.dataBuffer.putFloat(v1);
        this.dataBuffer.putFloat(radii[0]);
        this.dataBuffer.putFloat(radii[1]);
        this.dataBuffer.putFloat(radii[2]);
        this.dataBuffer.putFloat(radii[3]);
        float rotationRad = (float) Math.toRadians(rotation);
        this.dataBuffer.putFloat(rotationRad);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        for (int i = 0; i < 4; i++) {
            int color = i < colors.length ? colors[i] : colors[colors.length - 1];
            float a = (float) (color >> 24 & 0xFF) / 255.0f;
            float r = (float) (color >> 16 & 0xFF) / 255.0f;
            float g = (float) (color >> 8 & 0xFF) / 255.0f;
            float b = (float) (color & 0xFF) / 255.0f;
            this.dataBuffer.putFloat(r);
            this.dataBuffer.putFloat(g);
            this.dataBuffer.putFloat(b);
            this.dataBuffer.putFloat(a);
        }
        this.dataBuffer.flip();
    }

    private void uploadAndDraw(MinecraftClient client, int textureGlId) {
        GlShaderDraw.draw("texture", "TextureData", this.dataBuffer, 6, textureGlId);
    }

    public void close() {
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.initialized = false;
    }
}
