package free.minced.framework.render2.backend;

import com.mojang.blaze3d.platform.GlStateManager;
import free.minced.compat.J8;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

/**
 * KeYZ's screen-space shader quads (the render2 pipelines) drawn with plain OpenGL through LWJGL 2. The pipelines
 * fill a std140 data block; the vertex shader builds the quads from gl_VertexID.
 * <p>
 * The shader files are the ones the modern builds use (assets/minced/shaders/core/*.vsh|fsh, GLSL 1.50), so this
 * needs OpenGL 3.1 (uniform buffers), which old Minecraft's default context gives on Windows and Linux drivers.
 * Old Minecraft draws through the compatibility profile, where some drivers draw nothing unless vertex attribute 0
 * has an array, so a dummy one is bound. Blend, depth, cull, program, vertex array and texture state is put back
 * afterwards (texture and blend through GlStateManager, so its cache stays right).
 */
public final class GlShaderDraw {
    /** Uniform buffer binding point for the pipelines' data block (old Minecraft uses none). */
    private static final int BLOCK_BINDING = 14;
    private static final Map<String, Program> PROGRAMS = new HashMap<>();
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
    private static int vertexArray;
    private static int dummyBuffer;
    private static int dummyVertices;
    private static int screenCopy;
    private static int screenCopyWidth;
    private static int screenCopyHeight;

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
        Program program = program(name, block);
        if (program == null || vertices <= 0) {
            return;
        }
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousVertexArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int previousArrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int srcRgb = GL11.glGetInteger(GL_BLEND_SRC_RGB);
        int dstRgb = GL11.glGetInteger(GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL11.glGetInteger(GL_BLEND_DST_ALPHA);

        Framebuffer target = MinecraftClient.getInstance().getFramebuffer();
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        VIEWPORT.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        int vx = VIEWPORT.get(0), vy = VIEWPORT.get(1), vw = VIEWPORT.get(2), vh = VIEWPORT.get(3);
        if (target != null && target.fbo >= 0) {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.fbo);
            GL11.glViewport(0, 0, target.textureWidth, target.textureHeight);
        }

        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, program.buffer);
        GL15.glBufferData(GL31.GL_UNIFORM_BUFFER, data, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, 0);
        GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, BLOCK_BINDING, program.buffer);

        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableDepthTest();
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();
        GlStateManager.disableAlphaTest();
        GL20.glUseProgram(program.id);
        bindVertexArray(vertices);
        if (texture > 0) {
            GlStateManager.activeTexture(GL13.GL_TEXTURE0);
            GlStateManager.bindTexture(texture);
        }

        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertices);

        GL30.glBindVertexArray(previousVertexArray);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, previousArrayBuffer);
        GL20.glUseProgram(previousProgram);
        GlStateManager.bindTexture(previousTexture);
        GlStateManager.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (!blend) GlStateManager.disableBlend();
        if (depth) GlStateManager.enableDepthTest();
        GlStateManager.depthMask(depthMask);
        if (cull) GlStateManager.enableCull();
        if (alpha) GlStateManager.enableAlphaTest();
        if (target != null && target.fbo >= 0) {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
            GL11.glViewport(vx, vy, vw, vh);
        }
    }

    /** Binds KeYZ's vertex array, its attribute 0 backed by a dummy buffer of at least {@code vertices} floats. */
    private static void bindVertexArray(int vertices) {
        if (vertexArray == 0) {
            vertexArray = GL30.glGenVertexArrays();
            dummyBuffer = GL15.glGenBuffers();
        }
        GL30.glBindVertexArray(vertexArray);
        if (vertices > dummyVertices) {
            dummyVertices = Math.max(vertices, Math.max(1024, dummyVertices * 2));
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, dummyBuffer);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) dummyVertices * 4L, GL15.GL_STATIC_DRAW);
            GL20.glVertexAttribPointer(0, 1, GL11.GL_FLOAT, false, 4, 0L);
            GL20.glEnableVertexAttribArray(0);
        }
    }

    /**
     * A texture holding a copy of what's been drawn so far (the game's main framebuffer), for the blur.
     * Returns 0 if it couldn't be made.
     */
    public static int copyScreen(int width, int height) {
        if (width <= 0 || height <= 0) {
            return 0;
        }
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        if (screenCopy == 0 || screenCopyWidth != width || screenCopyHeight != height) {
            if (screenCopy != 0) {
                GlStateManager.deleteTexture(screenCopy);
            }
            screenCopy = GL11.glGenTextures();
            GlStateManager.bindTexture(screenCopy);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            screenCopyWidth = width;
            screenCopyHeight = height;
        }
        Framebuffer source = MinecraftClient.getInstance().getFramebuffer();
        int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        if (source != null && source.fbo >= 0) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source.fbo);
        }
        GlStateManager.activeTexture(GL13.GL_TEXTURE0);
        GlStateManager.bindTexture(screenCopy);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        GlStateManager.bindTexture(previousTexture);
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
            int vertex = compile(GL20.GL_VERTEX_SHADER, name + ".vsh");
            int fragment = compile(GL20.GL_FRAGMENT_SHADER, name + ".fsh");
            int id = GL20.glCreateProgram();
            GL20.glAttachShader(id, vertex);
            GL20.glAttachShader(id, fragment);
            GL20.glLinkProgram(id);
            GL20.glDeleteShader(vertex);
            GL20.glDeleteShader(fragment);
            if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                throw new IllegalStateException("link: " + GL20.glGetProgramInfoLog(id, 4096));
            }
            int blockIndex = GL31.glGetUniformBlockIndex(id, block);
            if (blockIndex == GL31.GL_INVALID_INDEX) {
                throw new IllegalStateException("no uniform block " + block);
            }
            GL31.glUniformBlockBinding(id, blockIndex, BLOCK_BINDING);
            int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            GL20.glUseProgram(id);
            int sampler = GL20.glGetUniformLocation(id, "Sampler0");
            if (sampler >= 0) {
                GL20.glUniform1i(sampler, 0);
            }
            GL20.glUseProgram(previous);
            program.id = id;
            program.buffer = GL15.glGenBuffers();
            return program;
        } catch (Exception e) {
            program.broken = true;
            org.apache.logging.log4j.LogManager.getLogger("KeYZ render").error("couldn't make shader {}: {}", name, e.toString());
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
            source = new String(J8.readAllBytes(in), StandardCharsets.UTF_8);
        }
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader, 4096);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException(file + ": " + log);
        }
        return shader;
    }

    private static final int GL_BLEND_DST_RGB = 0x80C8;
    private static final int GL_BLEND_SRC_RGB = 0x80C9;
    private static final int GL_BLEND_DST_ALPHA = 0x80CA;
    private static final int GL_BLEND_SRC_ALPHA = 0x80CB;
    private static final int GL_CLAMP_TO_EDGE = 0x812F;
}
