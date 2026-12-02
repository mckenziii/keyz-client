package free.minced.compat;

import org.lwjgl.opengl.GL11;

/** Modern Minecraft's vertex draw modes, as OpenGL primitive types for old Minecraft's Tessellator. */
public enum DrawMode {
    LINES(GL11.GL_LINES),
    LINE_STRIP(GL11.GL_LINE_STRIP),
    DEBUG_LINES(GL11.GL_LINES),
    DEBUG_LINE_STRIP(GL11.GL_LINE_STRIP),
    TRIANGLES(GL11.GL_TRIANGLES),
    TRIANGLE_STRIP(GL11.GL_TRIANGLE_STRIP),
    TRIANGLE_FAN(GL11.GL_TRIANGLE_FAN),
    QUADS(GL11.GL_QUADS);

    public final int glMode;

    DrawMode(int glMode) {
        this.glMode = glMode;
    }
}
