package free.minced.framework.render2.pipeline;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import net.minecraft.client.MinecraftClient;
import free.minced.compat.MemoryUtil;
import free.minced.framework.render2.backend.GlShaderDraw;

public class BlurPipeline {
    private static final int BUFFER_SIZE = 128;
    private ByteBuffer dataBuffer;
    private int lastWidth = 0;
    private int lastHeight = 0;
    private boolean initialized = false;

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(128);
        this.initialized = true;
    }


    public void drawBlur(float x, float y, float width, float height, float radius, float[] radii, int color) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) return;
        this.ensureInitialized();
        int fbWidth = client.getFramebuffer().textureWidth;
        int fbHeight = client.getFramebuffer().textureHeight;
        int framebufferWidth = client.getWindow().getFramebufferWidth();
        int framebufferHeight = client.getWindow().getFramebufferHeight();
        float guiScale = (float) client.getWindow().getScaleFactor();
        float screenWidth = (float) framebufferWidth / guiScale;
        float screenHeight = (float) framebufferHeight / guiScale;
        prepareUniformData(x, y, width, height, screenWidth, screenHeight, fbWidth, fbHeight, guiScale, radius, radii, color);
        int screenCopy = GlShaderDraw.copyScreen(fbWidth, fbHeight);
        if (screenCopy > 0) GlShaderDraw.draw("blur", "BlurData", this.dataBuffer, 6, screenCopy);
    }

    private void prepareUniformData(float x, float y, float width, float height, float screenWidth, float screenHeight, int fbWidth, int fbHeight, float guiScale, float blurRadius, float[] radii, int color) {
        this.dataBuffer.clear();
        this.dataBuffer.putFloat(x);
        this.dataBuffer.putFloat(y);
        this.dataBuffer.putFloat(width);
        this.dataBuffer.putFloat(height);
        this.dataBuffer.putFloat(screenWidth);
        this.dataBuffer.putFloat(screenHeight);
        this.dataBuffer.putFloat(guiScale);
        this.dataBuffer.putFloat(blurRadius);
        this.dataBuffer.putFloat(fbWidth);
        this.dataBuffer.putFloat(fbHeight);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(radii[0]);
        this.dataBuffer.putFloat(radii[1]);
        this.dataBuffer.putFloat(radii[2]);
        this.dataBuffer.putFloat(radii[3]);
        float a = (float) (color >> 24 & 0xFF) / 255.0f;
        float r = (float) (color >> 16 & 0xFF) / 255.0f;
        float g = (float) (color >> 8 & 0xFF) / 255.0f;
        float b = (float) (color & 0xFF) / 255.0f;
        this.dataBuffer.putFloat(r);
        this.dataBuffer.putFloat(g);
        this.dataBuffer.putFloat(b);
        this.dataBuffer.putFloat(a);
        this.dataBuffer.flip();
    }

    public void close() {
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.lastWidth = 0; this.lastHeight = 0; this.initialized = false;
    }
}
