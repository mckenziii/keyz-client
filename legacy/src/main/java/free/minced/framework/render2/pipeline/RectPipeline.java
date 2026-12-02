package free.minced.framework.render2.pipeline;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;
import free.minced.compat.MemoryUtil;
import free.minced.framework.render2.backend.GlShaderDraw;

public class RectPipeline {
    private static final int BUFFER_SIZE = 256;
    private ByteBuffer dataBuffer;
    private boolean initialized = false;

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(256);
        this.initialized = true;
    }

    public void drawRect(float x, float y, float width, float height, int[] colors, float[] radii) {
        drawRect(x, y, width, height, colors, radii, 0.0f);
    }

    public void drawRect(float x, float y, float width, float height, int[] colors, float[] radii, float innerBlur) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) return;
        this.ensureInitialized();
        int framebufferWidth = client.getWindow().getFramebufferWidth();
        int framebufferHeight = client.getWindow().getFramebufferHeight();
        float guiScale = (float) client.getWindow().getScaleFactor();
        float screenWidth = (float) framebufferWidth / guiScale;
        float screenHeight = (float) framebufferHeight / guiScale;
        int[] colors9 = convertTo9Colors(colors);
        prepareUniformData(x, y, width, height, screenWidth, screenHeight, guiScale, innerBlur, colors9, radii);
        uploadAndDraw(client);
    }

    private int[] convertTo9Colors(int[] colors) {
        int[] result = new int[9];
        if (colors.length == 1) {
            for (int i = 0; i < 9; i++) result[i] = colors[0];
        } else if (colors.length == 4) {
            result[0] = colors[0];
            result[1] = blendColors(colors[0], colors[1]);
            result[2] = colors[1];
            result[3] = blendColors(colors[0], colors[3]);
            result[4] = blendColors(colors[0], colors[1], colors[2], colors[3]);
            result[5] = blendColors(colors[1], colors[2]);
            result[6] = colors[3];
            result[7] = blendColors(colors[3], colors[2]);
            result[8] = colors[2];
        } else if (colors.length >= 9) {
            System.arraycopy(colors, 0, result, 0, 9);
        } else {
            for (int i = 0; i < 9; i++) result[i] = colors[i % colors.length];
        }
        return result;
    }

    private int blendColors(int... colors) {
        int r = 0, g = 0, b = 0, a = 0;
        for (int color : colors) {
            a += color >> 24 & 0xFF;
            r += color >> 16 & 0xFF;
            g += color >> 8 & 0xFF;
            b += color & 0xFF;
        }
        int count = colors.length;
        return a / count << 24 | r / count << 16 | g / count << 8 | b / count;
    }

    private void prepareUniformData(float x, float y, float width, float height, float screenWidth, float screenHeight, float guiScale, float innerBlur, int[] colors, float[] radii) {
        this.dataBuffer.clear();
        this.dataBuffer.putFloat(x);
        this.dataBuffer.putFloat(y);
        this.dataBuffer.putFloat(width);
        this.dataBuffer.putFloat(height);
        this.dataBuffer.putFloat(screenWidth);
        this.dataBuffer.putFloat(screenHeight);
        this.dataBuffer.putFloat(guiScale);
        this.dataBuffer.putFloat(innerBlur);
        this.dataBuffer.putFloat(radii[0]);
        this.dataBuffer.putFloat(radii[1]);
        this.dataBuffer.putFloat(radii[2]);
        this.dataBuffer.putFloat(radii[3]);
        for (int i = 0; i < 9; i++) {
            int color = colors[i];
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

    private void uploadAndDraw(MinecraftClient client) {
        GlShaderDraw.draw("rect", "RectData", this.dataBuffer, 6, 0);
    }

    public void close() {
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.initialized = false;
    }
}
