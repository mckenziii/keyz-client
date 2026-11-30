package free.minced.framework.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.*;
import java.lang.reflect.Method;

public final class RendererCompat {
    private RendererCompat() {}

    private static RenderLayer guiRenderLayer;
    private static boolean layerOk = false;

    static {
        try {
            RenderSetup setup = RenderSetup.builder(RenderPipelines.GUI).translucent().build();
            guiRenderLayer = RenderLayer.of("minced_gui", setup);
            layerOk = true;
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    public static void draw(BuiltBuffer buffer) {
        if (buffer == null) return;

        // Try the new RenderLayer approach first (works for 3D)
        if (layerOk && guiRenderLayer != null) {
            try {
                guiRenderLayer.draw(buffer);
                return;
            } catch (Throwable ignored) {}
        }

        // Fallback: try reflection-based draw
        try {
            Method draw = buffer.getClass().getMethod("draw");
            draw.invoke(buffer);
            return;
        } catch (Throwable ignored) {}
    }
}
