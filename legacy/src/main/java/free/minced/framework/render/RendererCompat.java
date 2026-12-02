package free.minced.framework.render;

import free.minced.compat.Vertex;

/**
 * On modern Minecraft this drew a finished vertex buffer through a matching render pipeline. Old Minecraft draws
 * straight from the Tessellator with the GL state already set (see {@link RenderSystemCompat}), so drawing is just
 * {@link Vertex#draw()}; the argument (the buffer that was built) is ignored.
 */
public final class RendererCompat {
    private RendererCompat() {
    }

    public static void draw(Object builtBuffer) {
        Vertex.draw();
    }

    public static void draw() {
        Vertex.draw();
    }
}
