package free.minced.framework.render2.backend;

// (26.3 moved the OpenGL backend into com.mojang.renderpearl)
//? if >=26.3 {
/*import com.mojang.renderpearl.backend.opengl.GlStateManager;
*///?} else
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;

/**
 * KeYZ's 3D overlays (ESP boxes, lines, trails, particles) drawn with plain OpenGL on Minecraft 26.1+, where the
 * vanilla immediate-mode helpers KeYZ used before (Tesselator, MultiBufferSource, RenderType.draw) are gone or keep
 * changing. The vertex data is what Minecraft's BufferBuilder wrote (POSITION_COLOR or POSITION_TEX_COLOR); it's
 * drawn into the game's main framebuffer with its depth buffer, with the world projection captured in
 * MixinGameRenderer. Lines are widened to screen-space quads by a geometry shader (core profile has no wide lines).
 * <p>
 * GL state that Minecraft caches goes through its GlStateManager and is put back afterwards, like GlShaderDraw.
 * Only works with Minecraft's OpenGL backend (the default); with the Vulkan backend (26.2+) nothing is drawn.
 */
public final class GlWorldDraw {
    public static final int POSITION_COLOR_SIZE = 16;
    public static final int POSITION_TEX_COLOR_SIZE = 24;

    private static final String VERTEX = """
            #version 150
            in vec3 Position;
            in vec4 Color;
            in vec2 UV0;
            uniform mat4 ProjMat;
            out vec4 vertexColor;
            out vec2 texCoord;
            void main() {
                gl_Position = ProjMat * vec4(Position, 1.0);
                vertexColor = Color;
                texCoord = UV0;
            }
            """;
    private static final String FRAGMENT = """
            #version 150
            uniform sampler2D Sampler0;
            uniform int Textured;
            in vec4 vertexColor;
            in vec2 texCoord;
            out vec4 fragColor;
            void main() {
                vec4 color = vertexColor;
                if (Textured == 1) color *= texture(Sampler0, texCoord);
                if (color.a < 0.004) discard;
                fragColor = color;
            }
            """;
    private static final String LINE_VERTEX = """
            #version 150
            in vec3 Position;
            in vec4 Color;
            uniform mat4 ProjMat;
            out vec4 lineColor;
            void main() {
                gl_Position = ProjMat * vec4(Position, 1.0);
                lineColor = Color;
            }
            """;
    // each line becomes a quad LineWidth pixels wide; the part behind the camera is cut off first
    private static final String LINE_GEOMETRY = """
            #version 150
            layout(lines) in;
            layout(triangle_strip, max_vertices = 4) out;
            uniform vec2 ScreenSize;
            uniform float LineWidth;
            in vec4 lineColor[];
            out vec4 vertexColor;
            void main() {
                vec4 a = gl_in[0].gl_Position;
                vec4 b = gl_in[1].gl_Position;
                vec4 ca = lineColor[0];
                vec4 cb = lineColor[1];
                const float near = 0.01;
                if (a.w < near && b.w < near) return;
                if (a.w < near) { float t = (near - a.w) / (b.w - a.w); a = mix(a, b, t); ca = mix(ca, cb, t); }
                if (b.w < near) { float t = (near - b.w) / (a.w - b.w); b = mix(b, a, t); cb = mix(cb, ca, t); }
                vec2 sa = a.xy / a.w * ScreenSize;
                vec2 sb = b.xy / b.w * ScreenSize;
                vec2 dir = sb - sa;
                if (dot(dir, dir) < 1e-8) dir = vec2(1.0, 0.0);
                vec2 offset = normalize(vec2(-dir.y, dir.x)) * LineWidth / ScreenSize;
                vertexColor = ca; gl_Position = vec4(a.xy + offset * a.w, a.zw); EmitVertex();
                vertexColor = ca; gl_Position = vec4(a.xy - offset * a.w, a.zw); EmitVertex();
                vertexColor = cb; gl_Position = vec4(b.xy + offset * b.w, b.zw); EmitVertex();
                vertexColor = cb; gl_Position = vec4(b.xy - offset * b.w, b.zw); EmitVertex();
                EndPrimitive();
            }
            """;
    private static final String LINE_FRAGMENT = """
            #version 150
            in vec4 vertexColor;
            out vec4 fragColor;
            void main() {
                if (vertexColor.a < 0.004) discard;
                fragColor = vertexColor;
            }
            """;

    /** The world projection (FOV, bobbing) of the frame being drawn; set by MixinGameRenderer. */
    public static final Matrix4f PROJECTION = new Matrix4f();
    private static final ByteBuffer MATRIX = BufferUtils.createByteBuffer(64);

    private static int meshProgram;
    private static int lineProgram;
    private static boolean broken;
    private static int vertexArray;
    private static int vertexBuffer;
    private static int quadIndexBuffer;
    private static int quadIndexCapacity;
    private static int framebuffer;
    private static int framebufferColor;
    private static int framebufferDepth;

    private GlWorldDraw() {
    }

    /**
     * Draws {@code vertexCount} vertices of {@code vertexSize} bytes each (POSITION_COLOR_SIZE or POSITION_TEX_COLOR_SIZE)
     * as quads (four vertices each) or triangles, with {@code texture} (a GL id, 0 for none) for textured vertices.
     */
    public static void drawMesh(ByteBuffer vertices, int vertexCount, int vertexSize, boolean quads, int texture,
                                boolean depthTest, boolean depthWrite, boolean cull, boolean additive) {
        if (vertexCount <= 0 || (vertexSize != POSITION_COLOR_SIZE && vertexSize != POSITION_TEX_COLOR_SIZE) || !GlShaderDraw.available() || !setup()) {
            return;
        }
        boolean textured = vertexSize == POSITION_TEX_COLOR_SIZE;
        if (textured && texture <= 0) {
            return;
        }
        draw(meshProgram, vertices, vertexCount, vertexSize, quads ? GL11.GL_QUADS : GL11.GL_TRIANGLES, textured ? texture : 0,
                depthTest, depthWrite, cull, additive, 0.0F);
    }

    /** Draws POSITION_COLOR vertex pairs as lines {@code width} pixels wide. */
    public static void drawLines(ByteBuffer vertices, int vertexCount, float width, boolean depthTest) {
        if (vertexCount < 2 || !GlShaderDraw.available() || !setup()) {
            return;
        }
        draw(lineProgram, vertices, vertexCount & ~1, POSITION_COLOR_SIZE, GL11.GL_LINES, 0, depthTest, false, false, false, width);
    }

    private static void draw(int program, ByteBuffer vertices, int vertexCount, int vertexSize, int mode, int texture,
                             boolean depthTest, boolean depthWrite, boolean cull, boolean additive, float lineWidth) {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        int fbo = framebuffer(target);
        if (fbo <= 0) {
            return;
        }
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] previousViewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, previousViewport);
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousVertexArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int previousArrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean cullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        int srcRgb = GL11.glGetInteger(0x80C9);
        int dstRgb = GL11.glGetInteger(0x80C8);
        int srcAlpha = GL11.glGetInteger(0x80CB);
        int dstAlpha = GL11.glGetInteger(0x80CA);

        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, target.width, target.height);
        GlShaderDraw.blend(true);
        if (additive) {
            GlStateManager._blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
        } else {
            GlStateManager._blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
        if (depthTest) {
            GlStateManager._enableDepthTest();
            GlStateManager._depthFunc(depthCompare());
        } else {
            GlStateManager._disableDepthTest();
        }
        GlStateManager._depthMask(depthWrite);
        if (cull) GlStateManager._enableCull(); else GlStateManager._disableCull();
        if (scissor) GlStateManager._disableScissorTest();

        GlStateManager._glUseProgram(program);
        PROJECTION.get(MATRIX);
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "ProjMat"), false, MATRIX.asFloatBuffer());
        if (program == lineProgram) {
            GL20.glUniform2f(GL20.glGetUniformLocation(program, "ScreenSize"), target.width, target.height);
            GL20.glUniform1f(GL20.glGetUniformLocation(program, "LineWidth"), lineWidth);
        } else {
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "Textured"), texture > 0 ? 1 : 0);
        }
        if (texture > 0) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0);
            GlStateManager._bindTexture(texture);
        }

        GlStateManager._glBindVertexArray(vertexArray);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer);
        ByteBuffer data = vertices.duplicate();
        data.limit(data.position() + vertexCount * vertexSize);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STREAM_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, vertexSize, 0L);
        GL20.glEnableVertexAttribArray(1);
        if (vertexSize == POSITION_TEX_COLOR_SIZE) {
            GL20.glVertexAttribPointer(1, 4, GL11.GL_UNSIGNED_BYTE, true, vertexSize, 20L);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 2, GL11.GL_FLOAT, false, vertexSize, 12L);
        } else {
            GL20.glVertexAttribPointer(1, 4, GL11.GL_UNSIGNED_BYTE, true, vertexSize, 12L);
            GL20.glDisableVertexAttribArray(2);
            GL20.glVertexAttrib2f(2, 0.0F, 0.0F);
        }

        if (mode == GL11.GL_QUADS) {
            int quadCount = vertexCount / 4;
            quadIndices(quadCount);
            GL11.glDrawElements(GL11.GL_TRIANGLES, quadCount * 6, GL11.GL_UNSIGNED_INT, 0L);
        } else {
            GL11.glDrawArrays(mode, 0, vertexCount);
        }

        if (texture > 0) {
            GlStateManager._bindTexture(0);
        }
        GlStateManager._glBindVertexArray(previousVertexArray);
        GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, previousArrayBuffer);
        GlStateManager._glUseProgram(previousProgram);
        GlStateManager._blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (!blend) GlShaderDraw.blend(false);
        if (depth) GlStateManager._enableDepthTest(); else GlStateManager._disableDepthTest();
        GlStateManager._depthFunc(depthFunc);
        GlStateManager._depthMask(depthMask);
        if (cullFace) GlStateManager._enableCull(); else GlStateManager._disableCull();
        if (scissor) GlStateManager._enableScissorTest();
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousFramebuffer);
        GL11.glViewport(previousViewport[0], previousViewport[1], previousViewport[2], previousViewport[3]);
    }

    /** The depth comparison for "nearer or equal": 26.2 switched Minecraft to a reversed depth buffer (1 = near). */
    private static int depthCompare() {
        //? if >=26.2 {
        /*return GL11.GL_GEQUAL;
        *///?} else
        return GL11.GL_LEQUAL;
    }

    private static void quadIndices(int quadCount) {
        if (quadCount <= quadIndexCapacity) {
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, quadIndexBuffer);
            return;
        }
        int capacity = Math.max(quadCount, Math.max(256, quadIndexCapacity * 2));
        IntBuffer indices = BufferUtils.createIntBuffer(capacity * 6);
        for (int i = 0; i < capacity; i++) {
            int v = i * 4;
            indices.put(v).put(v + 1).put(v + 2).put(v + 2).put(v + 3).put(v);
        }
        indices.flip();
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, quadIndexBuffer);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices, GL15.GL_STATIC_DRAW);
        quadIndexCapacity = capacity;
    }

    /** A framebuffer around the main colour and depth textures (Minecraft binds its own only inside its render passes). */
    private static int framebuffer(RenderTarget target) {
        if (target == null) {
            return -1;
        }
        int color = GlShaderDraw.colorTexture(target);
        int depth = GlShaderDraw.depthTexture(target);
        if (color == 0) {
            return -1;
        }
        if (framebuffer == 0 || framebufferColor != color || framebufferDepth != depth) {
            if (framebuffer != 0) {
                GL30.glDeleteFramebuffers(framebuffer);
            }
            int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            framebuffer = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
            GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, color, 0);
            if (depth != 0) {
                GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depth, 0);
            }
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previous);
            framebufferColor = color;
            framebufferDepth = depth;
        }
        return framebuffer;
    }

    private static boolean setup() {
        if (broken) {
            return false;
        }
        if (meshProgram != 0) {
            return true;
        }
        try {
            meshProgram = link(VERTEX, null, FRAGMENT);
            lineProgram = link(LINE_VERTEX, LINE_GEOMETRY, LINE_FRAGMENT);
            int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            GlStateManager._glUseProgram(meshProgram);
            GL20.glUniform1i(GL20.glGetUniformLocation(meshProgram, "Sampler0"), 0);
            GlStateManager._glUseProgram(previous);
            vertexArray = GL30.glGenVertexArrays();
            vertexBuffer = GL15.glGenBuffers();
            quadIndexBuffer = GL15.glGenBuffers();
            return true;
        } catch (Exception e) {
            broken = true;
            org.slf4j.LoggerFactory.getLogger("KeYZ render").error("couldn't make the 3D overlay shaders: {}", e.toString());
            return false;
        }
    }

    private static int link(String vertex, String geometry, String fragment) {
        int program = GL20.glCreateProgram();
        int vs = compile(GL20.GL_VERTEX_SHADER, vertex);
        int gs = geometry == null ? 0 : compile(GL32.GL_GEOMETRY_SHADER, geometry);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, fragment);
        GL20.glAttachShader(program, vs);
        if (gs != 0) GL20.glAttachShader(program, gs);
        GL20.glAttachShader(program, fs);
        GL20.glBindAttribLocation(program, 0, "Position");
        GL20.glBindAttribLocation(program, 1, "Color");
        GL20.glBindAttribLocation(program, 2, "UV0");
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vs);
        if (gs != 0) GL20.glDeleteShader(gs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("link: " + GL20.glGetProgramInfoLog(program));
        }
        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException(log);
        }
        return shader;
    }
}
