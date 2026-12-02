package free.minced.framework.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/*import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.resources.Identifier;

/**
 * Draws a finished vertex buffer with a render pipeline that matches its vertex format, draw mode,
 * and the state last requested through {@link RenderSystemCompat}. Pipelines and layers are cached.
 * Supported formats: POSITION_COLOR and POSITION_TEXTURE_COLOR (with the shader texture).
 */
public final class RendererCompat {
    private static final Map<String, RenderPipeline> PIPELINES = new HashMap<>();
    private static final Map<String, RenderType> LAYERS = new HashMap<>();

    private RendererCompat() {
    }

    public static void draw(MeshData buffer) {
        if (buffer == null) return;
        MeshData.DrawState params = buffer.drawState();
        boolean textured = params.format() == DefaultVertexFormat.POSITION_TEX_COLOR;
        if (!textured && params.format() != DefaultVertexFormat.POSITION_COLOR) {
            buffer.close();
            return;
        }
        Identifier texture = textured ? RenderSystemCompat.texture : null;
        if (textured && texture == null) {
            buffer.close();
            return;
        }
        layer(textured, params.mode(), texture).draw(buffer);
    }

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
                .withLocation(Identifier.fromNamespaceAndPath("minced", "pipeline/world_" + key))
                .withVertexFormat(textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR, mode)
                .withDepthTestFunction(RenderSystemCompat.depthTest ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(RenderSystemCompat.depthWrite)
                .withCull(RenderSystemCompat.cull)
                .withBlend(RenderSystemCompat.additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT)
                .build());
    }
}
