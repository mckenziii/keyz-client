package free.minced.framework.render2.backend;

// (26.3 moved the OpenGL backend into com.mojang.renderpearl)
//? if >=26.3 {
/*import com.mojang.renderpearl.backend.opengl.GlStateManager;
*///?} else
import com.mojang.blaze3d.opengl.GlStateManager;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

/**
 * KeYZ's screen-space shader quads (the render2 pipelines) drawn with plain OpenGL, for Minecraft versions before
 * 1.21.6, which have no uniform buffers or render passes. The pipelines build the same std140 data block either way;
 * the vertex shader makes the quads from gl_VertexID, so there's no vertex data, just an empty vertex array.
 * <p>
 * The shader files are the ones the 1.21.6+ pipelines use (assets/minced/shaders/core/*.vsh|fsh, GLSL 1.50, which
 * every Minecraft since 1.17 supports). Blend, depth, cull, program, vertex array and texture changes go through
 * Minecraft's GlStateManager and are put back afterwards, so its state cache stays right.
 * <p>
 * Everything is drawn into the game's main framebuffer. From 1.21.5 Minecraft only binds it inside its own render
 * passes, so a plain GL draw would hit the window and be covered when the frame is copied there; this binds it (a
 * framebuffer around the main colour texture) for each draw and puts the previous binding back.
 */
public final class GlShaderDraw {
    /** Uniform buffer binding point for the pipelines' data block (Minecraft before 1.21.6 uses none). */
    private static final int BLOCK_BINDING = 14;
    private static final Map<String, Program> PROGRAMS = new HashMap<>();
    private static int emptyVertexArray;
    private static int screenCopy;
    private static int screenCopyWidth;
    private static int screenCopyHeight;
    private static int targetFramebuffer;
    private static int targetColor;

    private GlShaderDraw() {
    }

    private static final class Program {
        int id;
        int buffer;
        boolean broken;
    }

    /**
     * Draws {@code vertices} vertices with shader {@code name} (core/name.vsh + .fsh), its uniform block
     * {@code block} filled from {@code data}, and {@code texture} (a GL texture id, 0 for none) as Sampler0.
     */
    public static void draw(String name, String block, ByteBuffer data, int vertices, int texture) {
        if (GuiDrawQueue.recording()) {
            ByteBuffer copy = GuiDrawQueue.copy(data);
            GuiDrawQueue.submit(() -> drawNow(name, block, copy, vertices, texture));
            return;
        }
        drawNow(name, block, data, vertices, texture);
    }

    /**
     * Like {@link #draw} with a copy of what's been drawn so far ({@link #copyScreen}) as Sampler0, for the blur.
     * The copy is taken when the draw actually runs.
     */
    public static void drawOverScreenCopy(String name, String block, ByteBuffer data, int vertices, int width, int height) {
        if (GuiDrawQueue.recording()) {
            ByteBuffer copy = GuiDrawQueue.copy(data);
            GuiDrawQueue.submit(() -> drawOverScreenCopy(name, block, copy, vertices, width, height));
            return;
        }
        int screenCopy = available() ? copyScreen(width, height) : 0;
        if (screenCopy > 0) {
            drawNow(name, block, data, vertices, screenCopy);
        }
    }

    private static void drawNow(String name, String block, ByteBuffer data, int vertices, int texture) {
        if (!available()) {
            return;
        }
        Program program = program(name, block);
        if (program == null || vertices <= 0) {
            return;
        }
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousVertexArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int previousArrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int srcRgb = GL11.glGetInteger(GL14Compat.GL_BLEND_SRC_RGB);
        int dstRgb = GL11.glGetInteger(GL14Compat.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14Compat.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL11.glGetInteger(GL14Compat.GL_BLEND_DST_ALPHA);

        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        int framebuffer = targetFramebuffer(target);
        if (framebuffer < 0) {
            return;
        }
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] previousViewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, previousViewport);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
        GL11.glViewport(0, 0, target.width, target.height);

        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, program.buffer);
        GL15.glBufferData(GL31.GL_UNIFORM_BUFFER, data, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, 0);
        GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, BLOCK_BINDING, program.buffer);

        blend(true);
        GlStateManager._blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager._disableDepthTest();
        GlStateManager._depthMask(false);
        GlStateManager._disableCull();
        GlStateManager._glUseProgram(program.id);
        GlStateManager._glBindVertexArray(emptyVertexArray);
        if (texture > 0) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0);
            GlStateManager._bindTexture(texture);
        }

        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertices);

        if (texture > 0) {
            GlStateManager._bindTexture(0);
        }
        GlStateManager._glBindVertexArray(previousVertexArray);
        GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, previousArrayBuffer);
        GlStateManager._glUseProgram(previousProgram);
        GlStateManager._blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (!blend) blend(false);
        if (depth) GlStateManager._enableDepthTest();
        GlStateManager._depthMask(depthMask);
        if (cull) GlStateManager._enableCull();
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
        GL11.glViewport(previousViewport[0], previousViewport[1], previousViewport[2], previousViewport[3]);
    }

    /** Blending on/off through Minecraft's state cache (per colour attachment from 26.2; KeYZ only uses the first). */
    static void blend(boolean on) {
        //? if >=26.2 {
        /*if (on) GlStateManager._enableBlend(0); else GlStateManager._disableBlend(0);
        *///?} else {
        if (on) GlStateManager._enableBlend(); else GlStateManager._disableBlend();
        //?}
    }

    private static Boolean available;

    /**
     * Whether Minecraft draws with OpenGL, so KeYZ's GL drawing can work. From 26.2 Minecraft can run on Vulkan
     * instead (not the default); then there's no GL context and KeYZ's own shapes and text aren't drawn.
     */
    public static boolean available() {
        if (available == null) {
            try {
                org.lwjgl.opengl.GL.getCapabilities();
                available = true;
            } catch (IllegalStateException noGlContext) {
                available = false;
                org.slf4j.LoggerFactory.getLogger("KeYZ render").error("Minecraft isn't drawing with OpenGL, so KeYZ can't draw its GUI and overlays (switch the graphics API to OpenGL)");
            }
        }
        return available;
    }

    /** The GL id of a render target's colour texture (0 if there's none yet). */
    public static int colorTexture(RenderTarget target) {
        //? if >=1.21.5 {
        return target.getColorTexture() instanceof com.mojang.blaze3d.opengl.GlTexture gl ? gl.glId() : 0;
        //?} else
        /*return target.getColorTextureId();*/
    }

    /** The GL id of a render target's depth texture (0 if it has none). */
    public static int depthTexture(RenderTarget target) {
        //? if >=1.21.5 {
        return target.getDepthTexture() instanceof com.mojang.blaze3d.opengl.GlTexture gl ? gl.glId() : 0;
        //?} else
        /*return target.getDepthTextureId();*/
    }

    /** The GL framebuffer of the game's main render target, or -1 if there's none yet. */
    private static int targetFramebuffer(RenderTarget target) {
        if (target == null) {
            return -1;
        }
        //? if >=1.21.5 {
        int color = colorTexture(target);
        if (color == 0) {
            return -1;
        }
        if (targetFramebuffer == 0 || targetColor != color) {
            if (targetFramebuffer != 0) {
                GL30.glDeleteFramebuffers(targetFramebuffer);
            }
            int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            targetFramebuffer = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, targetFramebuffer);
            GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, color, 0);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previous);
            targetColor = color;
        }
        return targetFramebuffer;
        //?} else
        /*return target.frameBufferId;*/
    }

    /**
     * A texture holding a copy of what's been drawn so far (the game's main framebuffer), for the blur.
     * Returns 0 if it couldn't be made.
     */
    public static int copyScreen(int width, int height) {
        if (width <= 0 || height <= 0) {
            return 0;
        }
        if (screenCopy == 0 || screenCopyWidth != width || screenCopyHeight != height) {
            if (screenCopy != 0) {
                GlStateManager._deleteTexture(screenCopy);
            }
            screenCopy = GlStateManager._genTexture();
            GlStateManager._bindTexture(screenCopy);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13Compat.GL_CLAMP_TO_EDGE);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13Compat.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer)null);
            screenCopyWidth = width;
            screenCopyHeight = height;
        }
        int source = targetFramebuffer(Minecraft.getInstance().getMainRenderTarget());
        if (source < 0) {
            return 0;
        }
        int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source);
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        GlStateManager._bindTexture(screenCopy);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        GlStateManager._bindTexture(0);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
        return screenCopy;
    }

    private static Program program(String name, String block) {
        Program program = PROGRAMS.get(name);
        if (program != null) {
            return program.broken ? null : program;
        }
        program = new Program();
        PROGRAMS.put(name, program);
        try {
            if (emptyVertexArray == 0) {
                emptyVertexArray = GL30.glGenVertexArrays();
            }
            int vertex = compile(GL20.GL_VERTEX_SHADER, name + ".vsh");
            int fragment = compile(GL20.GL_FRAGMENT_SHADER, name + ".fsh");
            int id = GL20.glCreateProgram();
            GL20.glAttachShader(id, vertex);
            GL20.glAttachShader(id, fragment);
            GL20.glLinkProgram(id);
            GL20.glDeleteShader(vertex);
            GL20.glDeleteShader(fragment);
            if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                throw new IllegalStateException("link: " + GL20.glGetProgramInfoLog(id));
            }
            int blockIndex = GL31.glGetUniformBlockIndex(id, block);
            if (blockIndex == GL31.GL_INVALID_INDEX) {
                throw new IllegalStateException("no uniform block " + block);
            }
            GL31.glUniformBlockBinding(id, blockIndex, BLOCK_BINDING);
            int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            GlStateManager._glUseProgram(id);
            int sampler = GL20.glGetUniformLocation(id, "Sampler0");
            if (sampler >= 0) {
                GL20.glUniform1i(sampler, 0);
            }
            GlStateManager._glUseProgram(previous);
            program.id = id;
            program.buffer = GL15.glGenBuffers();
            return program;
        } catch (Exception e) {
            program.broken = true;
            org.slf4j.LoggerFactory.getLogger("KeYZ render").error("couldn't make shader {}: {}", name, e.toString());
            return null;
        }
    }

    private static int compile(int type, String file) throws Exception {
        String path = "assets/minced/shaders/core/" + file;
        String source;
        try (InputStream in = GlShaderDraw.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("missing " + path);
            }
            source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException(file + ": " + log);
        }
        return shader;
    }

    /** GL 1.2-1.4 constants by value (LWJGL's GL12/GL14 classes exist everywhere, this just keeps imports short). */
    private static final class GL14Compat {
        static final int GL_BLEND_DST_RGB = 0x80C8;
        static final int GL_BLEND_SRC_RGB = 0x80C9;
        static final int GL_BLEND_DST_ALPHA = 0x80CA;
        static final int GL_BLEND_SRC_ALPHA = 0x80CB;
    }

    private static final class GL13Compat {
        static final int GL_CLAMP_TO_EDGE = 0x812F;
    }
}
