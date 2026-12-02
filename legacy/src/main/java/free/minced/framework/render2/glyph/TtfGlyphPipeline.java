package free.minced.framework.render2.glyph;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import free.minced.compat.Compat;
import free.minced.compat.MemoryUtil;
import free.minced.framework.render2.backend.GlShaderDraw;

public class TtfGlyphPipeline {
    private static final int MAX_CHARS = 1024;
    private static final int FLOATS_PER_CHAR = 16;
    private static final int UNIFORM_HEADER = 16;
    private static final int BUFFER_SIZE = UNIFORM_HEADER * 4 + MAX_CHARS * FLOATS_PER_CHAR * 4;
    private ByteBuffer dataBuffer;
    private boolean initialized = false;
    private final List<GlyphData> charBatch = new ArrayList<>();
    private Identifier currentTextureId = null;

    private int getScaledWidth() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) return 960;
        return client.getWindow().getScaledWidth();
    }

    private int getScaledHeight() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) return 540;
        return client.getWindow().getScaledHeight();
    }

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);
        this.initialized = true;
    }

    public void drawGlyph(Identifier textureId, float x, float y, float width, float height,
                          float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) return;

        this.ensureInitialized();

        if (this.currentTextureId != null && !this.currentTextureId.equals(textureId)) {
            this.flush();
        }
        this.currentTextureId = textureId;
        this.charBatch.add(new GlyphData(x, y, width, height, u0, v0, u1, v1, r, g, b, a));

        if (this.charBatch.size() >= MAX_CHARS) {
            this.flush();
        }
    }

    public void flush() {
        if (this.charBatch.isEmpty() || this.currentTextureId == null) {
            this.charBatch.clear();
            this.currentTextureId = null;
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) {
            this.charBatch.clear();
            this.currentTextureId = null;
            return;
        }

        net.minecraft.client.texture.Texture texture = client.getTextureManager().getTexture(this.currentTextureId);
        if (texture == null) {
            this.charBatch.clear();
            this.currentTextureId = null;
            return;
        }

        int glTexture = Compat.glTextureId(texture);
        if (glTexture > 0) {
            this.prepareUniformData(client);
            GlShaderDraw.draw("ttf_glyph", "FontData", this.dataBuffer, this.charBatch.size() * 6, glTexture);
        }
        this.charBatch.clear();
        this.currentTextureId = null;
    }

    private void prepareUniformData(MinecraftClient client) {
        this.dataBuffer.clear();
        float screenWidth = this.getScaledWidth();
        float screenHeight = this.getScaledHeight();
        float guiScale = (float) client.getWindow().getScaleFactor();
        this.dataBuffer.putFloat(screenWidth);
        this.dataBuffer.putFloat(screenHeight);
        this.dataBuffer.putFloat(guiScale);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putInt(this.charBatch.size());
        this.dataBuffer.putInt(0);
        this.dataBuffer.putInt(0);
        this.dataBuffer.putInt(0);
        for (GlyphData gd : this.charBatch) {
            this.dataBuffer.putFloat(gd.x);
            this.dataBuffer.putFloat(gd.y);
            this.dataBuffer.putFloat(gd.width);
            this.dataBuffer.putFloat(gd.height);
            this.dataBuffer.putFloat(gd.u0);
            this.dataBuffer.putFloat(gd.v0);
            this.dataBuffer.putFloat(gd.u1);
            this.dataBuffer.putFloat(gd.v1);
            this.dataBuffer.putFloat(gd.r);
            this.dataBuffer.putFloat(gd.g);
            this.dataBuffer.putFloat(gd.b);
            this.dataBuffer.putFloat(gd.a);
            this.dataBuffer.putFloat(0.0f);
            this.dataBuffer.putFloat(0.0f);
            this.dataBuffer.putFloat(0.0f);
            this.dataBuffer.putFloat(0.0f);
        }
        this.dataBuffer.flip();
    }

    public void close() {
        this.flush();
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.initialized = false;
    }

    @com.github.bsideup.jabel.Desugar

    private record GlyphData(float x, float y, float width, float height,
                             float u0, float v0, float u1, float v1,
                             float r, float g, float b, float a) {}
}
