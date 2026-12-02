package free.minced.framework.render2.pipeline;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;
import free.minced.compat.MemoryUtil;
import free.minced.framework.render2.backend.GlShaderDraw;

public class OutlinePipeline {
    private static final int BUFFER_SIZE = 512;
    private ByteBuffer dataBuffer;
    private boolean initialized = false;

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(512);
        this.initialized = true;
    }

    public void drawOutline(float x, float y, float width, float height, int[] colors, float[] thicknesses, float[] radii, float smoothness) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) return;
        this.ensureInitialized();
        int framebufferWidth = client.getWindow().getFramebufferWidth();
        int framebufferHeight = client.getWindow().getFramebufferHeight();
        float guiScale = (float) client.getWindow().getScaleFactor();
        float screenWidth = (float) framebufferWidth / guiScale;
        float screenHeight = (float) framebufferHeight / guiScale;
        prepareUniformData(x, y, width, height, screenWidth, screenHeight, guiScale, colors, thicknesses, radii, smoothness);
        uploadAndDraw(client);
    }

    private void prepareUniformData(float x, float y, float width, float height, float screenWidth, float screenHeight, float guiScale, int[] colors, float[] thicknesses, float[] radii, float smoothness) {
        this.dataBuffer.clear();
        this.dataBuffer.putFloat(x);
        this.dataBuffer.putFloat(y);
        this.dataBuffer.putFloat(width);
        this.dataBuffer.putFloat(height);
        this.dataBuffer.putFloat(screenWidth);
        this.dataBuffer.putFloat(screenHeight);
        this.dataBuffer.putFloat(smoothness);
        this.dataBuffer.putFloat(guiScale);
        this.dataBuffer.putFloat(radii[0]);
        this.dataBuffer.putFloat(radii[1]);
        this.dataBuffer.putFloat(radii[2]);
        this.dataBuffer.putFloat(radii[3]);
        for (int i = 0; i < 8; i++) {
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
        for (int i = 0; i < 8; i++) {
            float t = i < thicknesses.length ? thicknesses[i] : thicknesses[thicknesses.length - 1];
            this.dataBuffer.putFloat(t);
        }
        this.dataBuffer.flip();
    }

    private void uploadAndDraw(MinecraftClient client) {
        GlShaderDraw.draw("outline", "OutlineData", this.dataBuffer, 6, 0);
    }

    public void close() {
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.initialized = false;
    }
}
