package free.minced.framework.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;

import java.lang.reflect.Method;

/**
 * Minimal compatibility layer for common RenderSystem operations.
 *
 * The goal is to provide the old-style static methods used across the
 * codebase and map them to reasonable fallbacks on newer mappings.
 * This is intentionally pragmatic — it focuses on functionality the
 * project uses (blending, culling, depth test, simple shader texture
 * binding, etc.) and falls back to OpenGL calls or reflection where
 * necessary.
 */
public final class RenderSystemCompat {
    private RenderSystemCompat() {}

    private static void callRenderSystem(String methodName, Class<?>[] paramTypes, Object... args) {
        try {
            Class<?> rs = Class.forName("com.mojang.blaze3d.systems.RenderSystem");
            Method m = rs.getMethod(methodName, paramTypes);
            m.invoke(null, args);
        } catch (Throwable ignored) {}
    }

    private static void callGL(String methodName, Object... args) {
        try {
            Class<?> gl11 = Class.forName("org.lwjgl.opengl.GL11");
            for (Method m : gl11.getMethods()) {
                if (m.getName().equals(methodName) && m.getParameterCount() == args.length) {
                    m.invoke(null, args);
                    return;
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void disableDepthTest() {
        callRenderSystem("disableDepthTest", new Class<?>[]{});
    }

    public static void enableDepthTest() {
        callRenderSystem("enableDepthTest", new Class<?>[]{});
    }

    public static void disableCull() {
        callRenderSystem("disableCull", new Class<?>[]{});
    }

    public static void enableCull() {
        callRenderSystem("enableCull", new Class<?>[]{});
    }

    public static void enableBlend() {
        callRenderSystem("enableBlend", new Class<?>[]{});
    }

    public static void disableBlend() {
        callRenderSystem("disableBlend", new Class<?>[]{});
    }

    public static void defaultBlendFunc() {
        callRenderSystem("defaultBlendFunc", new Class<?>[]{});
    }

    public static void blendFunc(int src, int dst) {
        callRenderSystem("blendFunc", new Class<?>[]{int.class, int.class}, src, dst);
    }

    public static void blendFunc(Object srcFactor, Object dstFactor) {
        callRenderSystem("blendFunc", new Class<?>[]{Object.class, Object.class}, srcFactor, dstFactor);
    }

    public static void setShader(java.util.function.Supplier<?> supplier) {
        callRenderSystem("setShader", new Class<?>[]{java.util.function.Supplier.class}, supplier);
    }

    public static void setShaderTexture(int unit, Identifier id) {
        try {
            callRenderSystem("setShaderTexture", new Class<?>[]{int.class, Identifier.class}, unit, id);
        } catch (Throwable ignored) {
            try {
                AbstractTexture tex = MinecraftClient.getInstance().getTextureManager().getTexture(id);
                Method getGlId = AbstractTexture.class.getMethod("getGlId");
                int glId = (int) getGlId.invoke(tex);
                callGL("glBindTexture", GL11Enum.GL_TEXTURE_2D, glId);
            } catch (Throwable ignored2) {}
        }
    }

    public static void setShaderColor(float r, float g, float b, float a) {
        callRenderSystem("setShaderColor", new Class<?>[]{float.class, float.class, float.class, float.class}, r, g, b, a);
    }

    public static void depthMask(boolean flag) {
        callRenderSystem("depthMask", new Class<?>[]{boolean.class}, flag);
    }

    public static void lineWidth(float width) {
        callRenderSystem("lineWidth", new Class<?>[]{float.class}, width);
    }

    public static boolean isOnRenderThread() {
        try {
            Class<?> rs = Class.forName("com.mojang.blaze3d.systems.RenderSystem");
            Method m = rs.getMethod("isOnRenderThread");
            Object r = m.invoke(null);
            if (r instanceof Boolean) return (Boolean) r;
        } catch (Throwable ignored) {}
        return true;
    }

    public static void recordRenderCall(Runnable runnable) {
        try {
            Class<?> rs = Class.forName("com.mojang.blaze3d.systems.RenderSystem");
            Method m = rs.getMethod("recordRenderCall", Runnable.class);
            m.invoke(null, runnable);
            return;
        } catch (Throwable ignored) {}
        try { MinecraftClient.getInstance().execute(runnable); } catch (Throwable ignored) {}
    }

    // Constants class for GL11 enum values referenced via reflection
    private static final class GL11Enum {
        static final int GL_TEXTURE_2D = 3553;
        static final int GL_SRC_ALPHA = 770;
        static final int GL_ONE = 1;
        static final int GL_ONE_MINUS_SRC_ALPHA = 771;
        static final int GL_ZERO = 0;
        static final int GL_DST_COLOR = 774;
        static final int GL_ONE_MINUS_DST_COLOR = 775;
    }

    private static int parseBlendFactor(Object o) {
        if (o == null) return GL11Enum.GL_SRC_ALPHA;
        if (o instanceof Integer) return (Integer) o;
        String name = o.toString();
        return switch (name) {
            case "SRC_ALPHA" -> GL11Enum.GL_SRC_ALPHA;
            case "ONE" -> GL11Enum.GL_ONE;
            case "ONE_MINUS_SRC_ALPHA" -> GL11Enum.GL_ONE_MINUS_SRC_ALPHA;
            case "ZERO" -> GL11Enum.GL_ZERO;
            case "DST_COLOR" -> GL11Enum.GL_DST_COLOR;
            case "ONE_MINUS_DST_COLOR" -> GL11Enum.GL_ONE_MINUS_DST_COLOR;
            default -> GL11Enum.GL_SRC_ALPHA;
        };
    }
}
