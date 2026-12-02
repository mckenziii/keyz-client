package free.minced.framework.render;

import free.minced.compat.Compat;

//? if >=26.1 {
/*import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import free.minced.framework.render2.backend.GlWorldDraw;
import net.minecraft.client.Minecraft;
*///?} else if >=1.21.5 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import net.minecraft.client.renderer.GameRenderer; // shaders before 1.21.2
*///?}
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.BufferBuilder; // the finished-buffer type before 1.21
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
//? if >=1.21.11 <26.1 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else if >=1.21.5 <1.21.11 {
/*import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.resources.Identifier;

/**
 * Draws a finished vertex buffer with a render pipeline that matches its vertex format, draw mode,
 * and the state last requested through {@link RenderSystemCompat}. Pipelines and layers are cached.
 * Supported formats: POSITION_COLOR and POSITION_TEXTURE_COLOR (with the shader texture).
 * Before 1.21.5 (no pipelines) it sets that state on RenderSystem, draws, and puts the defaults back.
 * From 26.1 it draws with plain OpenGL (GlWorldDraw); the buffers come from {@link #beginQuads} and {@link #beginLines}.
 */
public final class RendererCompat {
    //? if >=1.21.5 <26.1 {
    private static final Map<String, RenderPipeline> PIPELINES = new HashMap<>();
    private static final Map<String, RenderType> LAYERS = new HashMap<>();
    //?}

    private RendererCompat() {
    }

    public static void draw(MeshData buffer) {
        if (buffer == null) return;
        var params = buffer.drawState();
        boolean textured = params.format() == DefaultVertexFormat.POSITION_TEX_COLOR;
        if (!textured && params.format() != DefaultVertexFormat.POSITION_COLOR) {
            release(buffer);
            return;
        }
        Identifier texture = textured ? RenderSystemCompat.texture : null;
        if (textured && texture == null) {
            release(buffer);
            return;
        }
        //? if >=26.1 {
        /*int textureId = textured ? Compat.glTextureId(Minecraft.getInstance().getTextureManager().getTexture(texture)) : 0;
        GlWorldDraw.drawMesh(buffer.vertexBuffer(), params.vertexCount(), params.format().getVertexSize(), isQuads(params), textureId,
                RenderSystemCompat.depthTest, RenderSystemCompat.depthWrite, RenderSystemCompat.cull, RenderSystemCompat.additive);
        release(buffer);
        *///?} else if >=1.21.5 {
        layer(textured, params.mode(), texture).draw(buffer);
        //?} else
        /*drawWithState(buffer, textured, texture);*/
    }

    private static void release(MeshData buffer) {
        //? if >=1.21 {
        buffer.close();
        //?} else
        /*buffer.release();*/
    }

    //? if <1.21.5 {
    /*private static void drawWithState(MeshData buffer, boolean textured, Identifier texture) {
        RenderSystem.enableBlend();
        if (RenderSystemCompat.additive) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        if (RenderSystemCompat.depthTest) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
        RenderSystem.depthMask(RenderSystemCompat.depthWrite);
        if (RenderSystemCompat.cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
        useShader(textured);
        if (textured) RenderSystem.setShaderTexture(0, texture);
        BufferUploader.drawWithShader(buffer);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
    *///?}

    // the position-colour(-texture) shader: CoreShaders keys from 1.21.2, GameRenderer suppliers before
    //? if >=1.21.2 <1.21.5 {
    /*private static void useShader(boolean textured) {
        RenderSystem.setShader(textured ? net.minecraft.client.renderer.CoreShaders.POSITION_TEX_COLOR : net.minecraft.client.renderer.CoreShaders.POSITION_COLOR);
    }
    *///?}
    //? if <1.21.2 {
    /*private static void useShader(boolean textured) {
        if (textured) RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        else RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }
    *///?}

    // draw modes: PrimitiveTopology from 26.2, VertexFormat.Mode before
    //? if >=26.2 {
    /*private static final com.mojang.blaze3d.PrimitiveTopology QUADS = com.mojang.blaze3d.PrimitiveTopology.QUADS;
    private static final com.mojang.blaze3d.PrimitiveTopology DEBUG_LINES = com.mojang.blaze3d.PrimitiveTopology.DEBUG_LINES;

    private static boolean isQuads(MeshData.DrawState params) {
        return params.primitiveTopology() == QUADS;
    }
    *///?} else if >=26.1 {
    /*private static final VertexFormat.Mode QUADS = VertexFormat.Mode.QUADS;
    private static final VertexFormat.Mode DEBUG_LINES = VertexFormat.Mode.DEBUG_LINES;

    private static boolean isQuads(MeshData.DrawState params) {
        return params.mode() == QUADS;
    }
    *///?}

    //? if >=26.1 {
    /*// 26.1+: KeYZ builds its 3D vertex buffers itself (no Tesselator or buffer source to borrow)
    private static final ByteBufferBuilder QUAD_BYTES = new ByteBufferBuilder(1 << 16);
    private static final ByteBufferBuilder LINE_BYTES = new ByteBufferBuilder(1 << 14);
    private static BufferBuilder lineBuilder;

    // a buffer of quads in POSITION_COLOR or POSITION_TEX_COLOR, drawn with draw(Compat.build(...))
    public static BufferBuilder beginQuads(VertexFormat format) {
        return new BufferBuilder(QUAD_BYTES, QUADS, format);
    }

    // thick lines through walls (two vertices each, from DrawHandler.vertexLine); draw them with endLines()
    public static VertexConsumer beginLines() {
        if (lineBuilder == null) {
            lineBuilder = new BufferBuilder(LINE_BYTES, DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        }
        return lineBuilder;
    }

    public static void endLines() {
        if (lineBuilder == null) return;
        MeshData lines = lineBuilder.build();
        lineBuilder = null;
        if (lines == null) return;
        GlWorldDraw.drawLines(lines.vertexBuffer(), lines.drawState().vertexCount(), DrawHandler.LINE_WIDTH, false);
        lines.close();
    }
    *///?} else {
    /** A buffer for thick lines drawn through walls (DrawHandler.vertexLine); draw them with {@link #endLines}. */
    public static com.mojang.blaze3d.vertex.VertexConsumer beginLines() {
        return net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(DrawHandler.linesThroughWalls());
    }

    public static void endLines() {
        net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }
    //?}

    //? if >=1.21.5 <26.1 {

    private static RenderType layer(boolean textured, VertexFormat.Mode mode, Identifier texture) {
        String pipelineKey = (textured ? "tex_" : "color_") + mode.name().toLowerCase(Locale.ROOT)
                + (RenderSystemCompat.depthTest ? "_depth" : "_nodepth")
                + (RenderSystemCompat.depthWrite ? "_write" : "")
                + (RenderSystemCompat.cull ? "_cull" : "")
                + (RenderSystemCompat.additive ? "_additive" : "");
        String layerKey = texture == null ? pipelineKey : pipelineKey + "|" + texture;
        return LAYERS.computeIfAbsent(layerKey, k -> {
            RenderPipeline pipeline = PIPELINES.computeIfAbsent(pipelineKey, p -> buildPipeline(p, textured, mode));
            //? if >=1.21.11 {
            RenderSetup.RenderSetupBuilder setup = RenderSetup.builder(pipeline);
            if (texture != null) setup.withTexture("Sampler0", texture);
            return RenderType.create("minced_" + k, setup.createRenderSetup());
            //?} else if >=1.21.6 {
            /*// before 1.21.11: a composite state (create and the builder are opened by the access widener)
            RenderType.CompositeState.CompositeStateBuilder state = RenderType.CompositeState.builder();
            if (texture != null) state.setTextureState(new RenderStateShard.TextureStateShard(texture, false));
            return RenderType.create("minced_" + k, 1536, pipeline, state.createCompositeState(false));
            *///?} else {
            /*RenderType.CompositeState.CompositeStateBuilder state = RenderType.CompositeState.builder();
            if (texture != null) state.setTextureState(new RenderStateShard.TextureStateShard(texture, net.minecraft.util.TriState.FALSE, false));
            return RenderType.create("minced_" + k, 1536, pipeline, state.createCompositeState(false));
            *///?}
        });
    }

    private static RenderPipeline buildPipeline(String key, boolean textured, VertexFormat.Mode mode) {
        return RenderPipelines.register(RenderPipeline.builder(textured ? RenderPipelines.GUI_TEXTURED_SNIPPET : RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Compat.id("minced", "pipeline/world_" + key))
                .withVertexFormat(textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR, mode)
                .withDepthTestFunction(RenderSystemCompat.depthTest ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(RenderSystemCompat.depthWrite)
                .withCull(RenderSystemCompat.cull)
                .withBlend(RenderSystemCompat.additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT)
                .build());
    }
    //?}
}
