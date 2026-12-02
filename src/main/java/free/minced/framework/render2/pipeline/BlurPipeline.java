package free.minced.framework.render2.pipeline;

//? if >=1.21.11 {
import com.mojang.blaze3d.textures.GpuSampler;
//?} else if >=1.21.6 {
/*import com.mojang.blaze3d.textures.AddressMode;
*///?}
import java.nio.Buffer;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
//? if >=1.21.6 {
import free.minced.compat.Compat;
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
import com.mojang.blaze3d.textures.TextureFormat;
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

public class BlurPipeline {
    //? if >=1.21.6 {
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("minced", "pipeline/blur");
    private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("minced", "core/blur");
    private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("minced", "core/blur");
    private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(
        RenderPipelines.MATRICES_PROJECTION_SNIPPET
    ).withLocation(PIPELINE_ID)
        .withVertexShader(VERTEX_SHADER)
        .withFragmentShader(FRAGMENT_SHADER)
        .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
        .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
        .withSampler("Sampler0")
        .withBlend(BlendFunction.TRANSLUCENT)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withDepthWrite(false)
        .withCull(false)
        .build());
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    //?}
    //? if >=1.21.6 {
    private static final Vector3f MODEL_OFFSET = new Vector3f(0.0f, 0.0f, 0.0f);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    //?}
    private static final int BUFFER_SIZE = 128;
    //? if >=1.21.6 {
    private GpuBuffer uniformBuffer;
    private GpuBuffer dummyVertexBuffer;
    //?}
    private ByteBuffer dataBuffer;
    //? if >=1.21.6 {
    private GpuTexture copyTexture;
    private GpuTextureView copyTextureView;
    //?}
    private int lastWidth = 0;
    private int lastHeight = 0;
    private boolean initialized = false;

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(128);
        //? if >=1.21.6 {
        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minced:blur_dummy_vertex", 32, dummyData);
        MemoryUtil.memFree(dummyData);
        //?}
        this.initialized = true;
    }

    //? if >=1.21.6 {
    private void ensureCopyTexture(int width, int height) {
        if (this.copyTexture == null || this.lastWidth != width || this.lastHeight != height) {
            if (this.copyTextureView != null) { this.copyTextureView.close(); this.copyTextureView = null; }
            if (this.copyTexture != null) { this.copyTexture.close(); this.copyTexture = null; }
            this.copyTexture = RenderSystem.getDevice().createTexture(() -> "minced:blur_copy", 5, TextureFormat.RGBA8, width, height, 1, 1);
            this.copyTextureView = RenderSystem.getDevice().createTextureView(this.copyTexture);
            this.lastWidth = width;
            this.lastHeight = height;
        }
    }
    //?}

    public void drawBlur(float x, float y, float width, float height, float radius, float[] radii, int color) {
        Minecraft client = Minecraft.getInstance();
        if (client.getMainRenderTarget() == null) return;
        this.ensureInitialized();
        int fbWidth = client.getMainRenderTarget().width;
        int fbHeight = client.getMainRenderTarget().height;
        int framebufferWidth = client.getWindow().getWidth();
        int framebufferHeight = client.getWindow().getHeight();
        float guiScale = (float) client.getWindow().getGuiScale();
        float screenWidth = (float) framebufferWidth / guiScale;
        float screenHeight = (float) framebufferHeight / guiScale;
        prepareUniformData(x, y, width, height, screenWidth, screenHeight, fbWidth, fbHeight, guiScale, radius, radii, color);
        //? if >=1.21.6 {
        if (client.getMainRenderTarget().getColorTexture() == null) return;
        this.ensureCopyTexture(fbWidth, fbHeight);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(client.getMainRenderTarget().getColorTexture(), this.copyTexture, 0, 0, 0, 0, 0, fbWidth, fbHeight);
        encoder.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
        GpuBufferSlice dynamicTransforms = Compat.writeTransform(
            (Matrix4fc) RenderSystem.getModelViewMatrix(), (Vector4fc) COLOR_MODULATOR, (Vector3fc) MODEL_OFFSET, (Matrix4fc) TEXTURE_MATRIX);
        //? if >=1.21.11 {
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        //?} else {
        /*this.copyTexture.setTextureFilter(FilterMode.LINEAR, false);
        this.copyTexture.setAddressMode(AddressMode.CLAMP_TO_EDGE);
        *///?}
        try (RenderPass renderPass = encoder.createRenderPass(
            () -> "minced:blur_pass",
            client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(),
            client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty()
        )) {
            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, this.dummyVertexBuffer);
            //? if >=1.21.11 {
            renderPass.bindTexture("Sampler0", this.copyTextureView, sampler);
            //?} else
            /*renderPass.bindSampler("Sampler0", this.copyTextureView);*/
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("BlurData", this.uniformBuffer);
            renderPass.draw(0, 6);
        }
        //?} else {
        /*int screenCopy = GlShaderDraw.copyScreen(fbWidth, fbHeight);
        if (screenCopy > 0) GlShaderDraw.draw("blur", "BlurData", this.dataBuffer, 6, screenCopy);
        *///?}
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
        //? if >=1.21.6 {
        int size = this.dataBuffer.remaining();
        if (this.uniformBuffer == null || this.uniformBuffer.size() < (long) size) {
            if (this.uniformBuffer != null) this.uniformBuffer.close();
            this.uniformBuffer = Compat.createBuffer(() -> "minced:blur_uniform", 136, (long) size);
        }
        //?}
    }

    public void close() {
        //? if >=1.21.6 {
        if (this.uniformBuffer != null) { this.uniformBuffer.close(); this.uniformBuffer = null; }
        if (this.dummyVertexBuffer != null) { this.dummyVertexBuffer.close(); this.dummyVertexBuffer = null; }
        //?}
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        //? if >=1.21.6 {
        if (this.copyTextureView != null) { this.copyTextureView.close(); this.copyTextureView = null; }
        if (this.copyTexture != null) { this.copyTexture.close(); this.copyTexture = null; }
        //?}
        this.lastWidth = 0; this.lastHeight = 0; this.initialized = false;
    }
}
