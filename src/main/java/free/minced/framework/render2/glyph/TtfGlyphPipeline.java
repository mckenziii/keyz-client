package free.minced.framework.render2.glyph;

//? if >=1.21.11 {
import com.mojang.blaze3d.textures.GpuSampler;
//?} else if >=1.21.6 {
/*import com.mojang.blaze3d.textures.AddressMode;
*///?}
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import free.minced.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
//? if >=1.21.6 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
//?} else {
/*import free.minced.framework.render2.backend.GlShaderDraw;
*///?}

public class TtfGlyphPipeline {
    //? if >=1.21.6 {
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("minced", "pipeline/ttf_glyph");
    private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("minced", "core/ttf_glyph");
    private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("minced", "core/ttf_glyph");
    private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(
        RenderPipelines.MATRICES_PROJECTION_SNIPPET
    ).withLocation(PIPELINE_ID)
        .withVertexShader(VERTEX_SHADER)
        .withFragmentShader(FRAGMENT_SHADER)
        .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
        .withUniform("FontData", UniformType.UNIFORM_BUFFER)
        .withSampler("Sampler0")
        .withBlend(BlendFunction.TRANSLUCENT)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withDepthWrite(false)
        .withCull(false)
        .build());
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Vector3f MODEL_OFFSET = new Vector3f(0.0f, 0.0f, 0.0f);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    //?}
    private static final int MAX_CHARS = 1024;
    private static final int FLOATS_PER_CHAR = 16;
    private static final int UNIFORM_HEADER = 16;
    private static final int BUFFER_SIZE = UNIFORM_HEADER * 4 + MAX_CHARS * FLOATS_PER_CHAR * 4;
    //? if >=1.21.6 {
    private GpuBuffer uniformBuffer;
    private GpuBuffer dummyVertexBuffer;
    //?}
    private ByteBuffer dataBuffer;
    private boolean initialized = false;
    private final List<GlyphData> charBatch = new ArrayList<>();
    private Identifier currentTextureId = null;

    private int getScaledWidth() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null) return 960;
        return client.getWindow().getGuiScaledWidth();
    }

    private int getScaledHeight() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null) return 540;
        return client.getWindow().getGuiScaledHeight();
    }

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);
        //? if >=1.21.6 {
        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minced:font_dummy_vertex", 32, dummyData);
        MemoryUtil.memFree(dummyData);
        //?}
        this.initialized = true;
    }

    public void drawGlyph(Identifier textureId, float x, float y, float width, float height,
                          float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        Minecraft client = Minecraft.getInstance();
        if (client.getMainRenderTarget() == null) return;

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

        Minecraft client = Minecraft.getInstance();
        if (client.getMainRenderTarget() == null) {
            this.charBatch.clear();
            this.currentTextureId = null;
            return;
        }

        AbstractTexture texture = client.getTextureManager().getTexture(this.currentTextureId);
        if (texture == null) {
            this.charBatch.clear();
            this.currentTextureId = null;
            return;
        }

        //? if >=1.21.6 {
        GpuTexture gpuTexture;
        try {
            gpuTexture = texture.getTexture();
        } catch (Exception e) {
            this.charBatch.clear();
            this.currentTextureId = null;
            return;
        }

        this.prepareUniformData(client);
        int size = this.dataBuffer.remaining();
        if (this.uniformBuffer == null || this.uniformBuffer.size() < (long) size) {
            if (this.uniformBuffer != null) this.uniformBuffer.close();
            this.uniformBuffer = Compat.createBuffer(() -> "minced:font_uniform", 136, (long) size);
        }

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
        GpuBufferSlice dynamicTransforms = Compat.writeTransform(
            (Matrix4fc) RenderSystem.getModelViewMatrix(), (Vector4fc) COLOR_MODULATOR,
            (Vector3fc) MODEL_OFFSET, (Matrix4fc) TEXTURE_MATRIX);
        //? if >=1.21.11 {
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        //?} else {
        /*gpuTexture.setTextureFilter(FilterMode.LINEAR, false);
        gpuTexture.setAddressMode(AddressMode.CLAMP_TO_EDGE);
        *///?}
        GpuTextureView textureView = RenderSystem.getDevice().createTextureView(gpuTexture);

        try (RenderPass renderPass = encoder.createRenderPass(
            () -> "minced:font_pass",
            client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(),
            client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty()
        )) {
            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, this.dummyVertexBuffer);
            //? if >=1.21.11 {
            renderPass.bindTexture("Sampler0", textureView, sampler);
            //?} else
            /*renderPass.bindSampler("Sampler0", textureView);*/
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("FontData", this.uniformBuffer);
            renderPass.draw(0, this.charBatch.size() * 6);
        }

        textureView.close();
        //?} else {
        /*int glTexture = Compat.glTextureId(texture);
        if (glTexture > 0) {
            this.prepareUniformData(client);
            GlShaderDraw.draw("ttf_glyph", "FontData", this.dataBuffer, this.charBatch.size() * 6, glTexture);
        }
        *///?}
        this.charBatch.clear();
        this.currentTextureId = null;
    }

    private void prepareUniformData(Minecraft client) {
        this.dataBuffer.clear();
        float screenWidth = this.getScaledWidth();
        float screenHeight = this.getScaledHeight();
        float guiScale = (float) client.getWindow().getGuiScale();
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
        //? if >=1.21.6 {
        if (this.uniformBuffer != null) { this.uniformBuffer.close(); this.uniformBuffer = null; }
        if (this.dummyVertexBuffer != null) { this.dummyVertexBuffer.close(); this.dummyVertexBuffer = null; }
        //?}
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.initialized = false;
    }

    private record GlyphData(float x, float y, float width, float height,
                             float u0, float v0, float u1, float v1,
                             float r, float g, float b, float a) {}
}
