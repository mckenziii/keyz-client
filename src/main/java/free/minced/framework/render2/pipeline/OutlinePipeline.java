package free.minced.framework.render2.pipeline;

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

public class OutlinePipeline {
    //? if >=1.21.6 {
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath("minced", "pipeline/outline");
    private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("minced", "core/outline");
    private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath("minced", "core/outline");
    private static final Vector3f MODEL_OFFSET = new Vector3f(0.0f, 0.0f, 0.0f);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(
        RenderPipelines.MATRICES_PROJECTION_SNIPPET
    ).withLocation(PIPELINE_ID)
        .withVertexShader(VERTEX_SHADER)
        .withFragmentShader(FRAGMENT_SHADER)
        .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
        .withUniform("OutlineData", UniformType.UNIFORM_BUFFER)
        .withBlend(BlendFunction.TRANSLUCENT)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withDepthWrite(false)
        .withCull(false)
        .build());
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    //?}
    private static final int BUFFER_SIZE = 512;
    //? if >=1.21.6 {
    private GpuBuffer uniformBuffer;
    private GpuBuffer dummyVertexBuffer;
    //?}
    private ByteBuffer dataBuffer;
    private boolean initialized = false;

    private void ensureInitialized() {
        if (this.initialized) return;
        this.dataBuffer = MemoryUtil.memAlloc(512);
        //? if >=1.21.6 {
        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minced:outline_dummy_vertex", 32, dummyData);
        MemoryUtil.memFree(dummyData);
        //?}
        this.initialized = true;
    }

    public void drawOutline(float x, float y, float width, float height, int[] colors, float[] thicknesses, float[] radii, float smoothness) {
        Minecraft client = Minecraft.getInstance();
        if (client.getMainRenderTarget() == null) return;
        this.ensureInitialized();
        int framebufferWidth = client.getWindow().getWidth();
        int framebufferHeight = client.getWindow().getHeight();
        float guiScale = (float) client.getWindow().getGuiScale();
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

    private void uploadAndDraw(Minecraft client) {
        //? if >=1.21.6 {
        int size = this.dataBuffer.remaining();
        if (this.uniformBuffer == null || this.uniformBuffer.size() < (long) size) {
            if (this.uniformBuffer != null) this.uniformBuffer.close();
            this.uniformBuffer = Compat.createBuffer(() -> "minced:outline_uniform", 136, (long) size);
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
        GpuBufferSlice dynamicTransforms = Compat.writeTransform(
            (Matrix4fc) RenderSystem.getModelViewMatrix(), (Vector4fc) COLOR_MODULATOR, (Vector3fc) MODEL_OFFSET, (Matrix4fc) TEXTURE_MATRIX);
        try (RenderPass renderPass = encoder.createRenderPass(
            () -> "minced:outline_pass",
            client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(),
            client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty()
        )) {
            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, this.dummyVertexBuffer);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("OutlineData", this.uniformBuffer);
            renderPass.draw(0, 6);
        }
        //?} else {
        /*GlShaderDraw.draw("outline", "OutlineData", this.dataBuffer, 6, 0);
        *///?}
    }

    public void close() {
        //? if >=1.21.6 {
        if (this.uniformBuffer != null) { this.uniformBuffer.close(); this.uniformBuffer = null; }
        if (this.dummyVertexBuffer != null) { this.dummyVertexBuffer.close(); this.dummyVertexBuffer = null; }
        //?}
        if (this.dataBuffer != null) { MemoryUtil.memFree(this.dataBuffer); this.dataBuffer = null; }
        this.initialized = false;
    }
}
