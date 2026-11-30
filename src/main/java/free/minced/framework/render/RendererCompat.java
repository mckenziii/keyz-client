package free.minced.framework.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Draws a finished vertex buffer with a render pipeline that matches its vertex format, draw mode,
 * and the state last requested through {@link RenderSystemCompat}. Pipelines and layers are cached.
 * Supported formats: POSITION_COLOR and POSITION_TEXTURE_COLOR (with the shader texture).
 */
public final class RendererCompat {
    private static final Map<String, RenderPipeline> PIPELINES = new HashMap<>();
    private static final Map<String, RenderLayer> LAYERS = new HashMap<>();

    private RendererCompat() {
    }

    public static void draw(BuiltBuffer buffer) {
        if (buffer == null) return;
        BuiltBuffer.DrawParameters params = buffer.getDrawParameters();
        boolean textured = params.format() == VertexFormats.POSITION_TEXTURE_COLOR;
        if (!textured && params.format() != VertexFormats.POSITION_COLOR) {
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

    private static RenderLayer layer(boolean textured, VertexFormat.DrawMode mode, Identifier texture) {
        String pipelineKey = (textured ? "tex_" : "color_") + mode.name().toLowerCase(Locale.ROOT)
                + (RenderSystemCompat.depthTest ? "_depth" : "_nodepth")
                + (RenderSystemCompat.depthWrite ? "_write" : "")
                + (RenderSystemCompat.cull ? "_cull" : "")
                + (RenderSystemCompat.additive ? "_additive" : "");
        String layerKey = texture == null ? pipelineKey : pipelineKey + "|" + texture;
        return LAYERS.computeIfAbsent(layerKey, k -> {
            RenderPipeline pipeline = PIPELINES.computeIfAbsent(pipelineKey, p -> buildPipeline(p, textured, mode));
            RenderSetup.Builder setup = RenderSetup.builder(pipeline);
            if (texture != null) setup.texture("Sampler0", texture);
            return RenderLayer.of("minced_" + k, setup.build());
        });
    }

    private static RenderPipeline buildPipeline(String key, boolean textured, VertexFormat.DrawMode mode) {
        return RenderPipelines.register(RenderPipeline.builder(textured ? RenderPipelines.POSITION_TEX_COLOR_SNIPPET : RenderPipelines.POSITION_COLOR_SNIPPET)
                .withLocation(Identifier.of("minced", "pipeline/world_" + key))
                .withVertexFormat(textured ? VertexFormats.POSITION_TEXTURE_COLOR : VertexFormats.POSITION_COLOR, mode)
                .withDepthTestFunction(RenderSystemCompat.depthTest ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(RenderSystemCompat.depthWrite)
                .withCull(RenderSystemCompat.cull)
                .withBlend(RenderSystemCompat.additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT)
                .build());
    }
}
