package free.minced.framework.render2.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.reflect.Field;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.system.MemoryUtil;

public class TexturePipeline {
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("minced", "pipeline/texture");
    private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("minced", "core/texture");
    private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("minced", "core/texture");
    private static final Vector3f MODEL_OFFSET = new Vector3f(0.0f, 0.0f, 0.0f);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(
        RenderPipelines.MATRICES_PROJECTION_SNIPPET
    ).withLocation(PIPELINE_ID)
        .withVertexShader(VERTEX_SHADER)
        .withFragmentShader(FRAGMENT_SHADER)
        .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
        .withUniform("TextureData", UniformType.UNIFORM_BUFFER)
        .withSampler("Sampler0")
        .withBlend(BlendFunction.TRANSLUCENT)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withDepthWrite(false)
        .withCull(false)
        .build());
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final int BUFFER_SIZE = 256;
    private GpuBuffer uniformBuffer;
    private GpuBuffer dummyVertexBuffer;
    private ByteBuffer dataBuffer;
    private final Map<GpuTexture, Integer> textureIdCache = new IdentityHashMap<>();
    private boolean initialized = false;

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(256);
        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minced:texture_dummy_vertex", 32, dummyData);
        MemoryUtil.memFree(dummyData);
        this.initialized = true;
    }

    public void drawTexture(Identifier textureId, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int[] colors, float[] radii, float smoothness) {
        this.drawTexture(textureId, x, y, width, height, u0, v0, u1, v1, colors, radii, smoothness, 0.0f);
    }

    public void drawTexture(Identifier textureId, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int[] colors, float[] radii, float smoothness, float rotation) {
        Minecraft client = Minecraft.getInstance();
        if (client.getMainRenderTarget() == null) return;
        AbstractTexture texture = client.getTextureManager().getTexture(textureId);
        if (texture == null) return;
        int textureGlId;
        try {
            GpuTexture gpuTexture = texture.getTexture();
            if (gpuTexture == null) return;
            textureGlId = getTextureGlId(gpuTexture);
            if (textureGlId <= 0) return;
        } catch (Exception e) { return; }
        this.ensureInitialized();
        int framebufferWidth = client.getWindow().getWidth();
        int framebufferHeight = client.getWindow().getHeight();
        float guiScale = client.getWindow().getGuiScale();
        float screenWidth = (float) framebufferWidth / guiScale;
        float screenHeight = (float) framebufferHeight / guiScale;
        prepareUniformData(x, y, width, height, u0, v0, u1, v1, screenWidth, screenHeight, guiScale, colors, radii, smoothness, rotation);
        uploadAndDraw(client, textureGlId);
    }

    public void drawFramebufferTexture(int textureId, float x, float y, float width, float height, int[] colors, float[] radii, float alpha) {
        if (textureId <= 0) return;
        Minecraft client = Minecraft.getInstance();
        if (client.getMainRenderTarget() == null) return;
        this.ensureInitialized();
        int framebufferWidth = client.getWindow().getWidth();
        int framebufferHeight = client.getWindow().getHeight();
        float guiScale = client.getWindow().getGuiScale();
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

    private void uploadAndDraw(Minecraft client, int textureGlId) {
        int size = this.dataBuffer.remaining();
        if (this.uniformBuffer == null || this.uniformBuffer.size() < (long) size) {
            if (this.uniformBuffer != null) this.uniformBuffer.close();
            this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "minced:texture_uniform", 136, (long) size);
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
            (Matrix4fc) RenderSystem.getModelViewMatrix(), (Vector4fc) COLOR_MODULATOR, (Vector3fc) MODEL_OFFSET, (Matrix4fc) TEXTURE_MATRIX);
        // Through GlStateManager, not raw GL: Minecraft caches which texture is bound and skips binding one it
        // thinks is already there. Raw calls left that cache wrong, so the next text drawn with the same glyph
        // texture came out as solid black blocks (e.g. TargetHUD's "HP" line right after the head).
        com.mojang.blaze3d.opengl.GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        com.mojang.blaze3d.opengl.GlStateManager._bindTexture(textureGlId);
        try (RenderPass renderPass = encoder.createRenderPass(
            () -> "minced:texture_pass",
            client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(),
            client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty()
        )) {
            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, this.dummyVertexBuffer);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("TextureData", this.uniformBuffer);
            renderPass.draw(0, 6);
        }
        com.mojang.blaze3d.opengl.GlStateManager._bindTexture(0);
    }

    private int getTextureGlId(GpuTexture gpuTexture) {
        Integer cached = this.textureIdCache.get(gpuTexture);
        if (cached != null) {
            return cached;
        }
        if (!(gpuTexture instanceof com.mojang.blaze3d.opengl.GlTexture glTexture)) return 0;
        int id = glTexture.glId();
        if (id > 0) {
            this.textureIdCache.put(gpuTexture, id);
        }
        return id;
    }

    public void close() {
        if (this.uniformBuffer != null) { this.uniformBuffer.close(); this.uniformBuffer = null; }
        if (this.dummyVertexBuffer != null) { this.dummyVertexBuffer.close(); this.dummyVertexBuffer = null; }
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.textureIdCache.clear();
        this.initialized = false;
    }
}
