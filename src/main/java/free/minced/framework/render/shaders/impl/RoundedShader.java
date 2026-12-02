package free.minced.framework.render.shaders.impl;

import free.minced.framework.render.shaders.WindowResizeCallback;
import free.minced.framework.render.shaders.GlProgram;
import org.lwjgl.opengl.GL30;

import java.awt.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import static free.minced.primary.IHolder.mc;

import com.mojang.blaze3d.opengl.Uniform;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

public class RoundedShader extends GlProgram {

    private Uniform uSize;
    private Uniform uLocation;
    private Uniform radius;
    private Uniform color1;
    private Uniform color2;
    private Uniform color3;
    private Uniform color4;

    private RenderTarget input;

    public RoundedShader() {
        super(Identifier.fromNamespaceAndPath("minced", "rounded"), DefaultVertexFormat.POSITION);
        WindowResizeCallback.EVENT.register((client, window) -> {
            if (input != null) input.resize(window.getWidth(), window.getHeight());
        });
    }

    private static void uniformSet(Uniform u, float a) {
        try { u.getClass().getMethod("set", float.class).invoke(u, a); } catch (Throwable ignored) {}
    }
    private static void uniformSet(Uniform u, float a, float b) {
        try { u.getClass().getMethod("set", float.class, float.class).invoke(u, a, b); } catch (Throwable ignored) {}
    }
    private static void uniformSet4(Uniform u, float a, float b, float c, float d) {
        try { u.getClass().getMethod("set", float.class, float.class, float.class, float.class).invoke(u, a, b, c, d); } catch (Throwable ignored) {}
    }

    public void setParameters(float x, float y, float width, float height, float r, Color c1, Color c2) {
        int i = mc.options.guiScale().get();
        uniformSet(radius, r * i);
        uniformSet(uLocation, x * i, -y * i + mc.getWindow().getGuiScaledHeight() * i - height * i);
        uniformSet(uSize, width * i, height * i);
        uniformSet4(color1, c2.getRed() / 255f, c2.getGreen() / 255f, c2.getBlue() / 255f, c2.getAlpha() / 255f);
        uniformSet4(color2, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, c1.getAlpha() / 255f);
        uniformSet4(color3, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, c1.getAlpha() / 255f);
        uniformSet4(color4, c2.getRed() / 255f, c2.getGreen() / 255f, c2.getBlue() / 255f, c2.getAlpha() / 255f);
    }
    public void setParameters(float x, float y, float width, float height, float r, Color c1, Color c2, Color c3, Color c4) {
        int i = mc.options.guiScale().get();
        uniformSet(radius, r * i);
        uniformSet(uLocation, x * i, -y * i + mc.getWindow().getGuiScaledHeight() * i - height * i);
        uniformSet(uSize, width * i, height * i);
        uniformSet4(color1, c2.getRed() / 255f, c2.getGreen() / 255f, c2.getBlue() / 255f, c2.getAlpha() / 255f);
        uniformSet4(color2, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, c1.getAlpha() / 255f);
        uniformSet4(color3, c4.getRed() / 255f, c4.getGreen() / 255f, c4.getBlue() / 255f, c4.getAlpha() / 255f);
        uniformSet4(color4, c3.getRed() / 255f, c3.getGreen() / 255f, c3.getBlue() / 255f, c3.getAlpha() / 255f);
    }
    public void setParameters(float x, float y, float width, float height, float r, Color c1) {
        int i = mc.options.guiScale().get();
        uniformSet(radius, r * i);
        uniformSet(uLocation, x * i, -y * i + mc.getWindow().getGuiScaledHeight() * i - height * i);
        uniformSet(uSize, width * i, height * i);
        uniformSet4(color1, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, c1.getAlpha() / 255f);
        uniformSet4(color2, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, c1.getAlpha() / 255f);
        uniformSet4(color3, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, c1.getAlpha() / 255f);
        uniformSet4(color4, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, c1.getAlpha() / 255f);
    }

    public void setParameters(float x, float y, float width, float height, float r, float alpha, Color c1, Color c2, Color c3, Color c4) {
        int i = mc.options.guiScale().get();
        uniformSet(radius, r * i);
        uniformSet(uLocation, x * i, -y * i + mc.getWindow().getGuiScaledHeight() * i - height * i);
        uniformSet(uSize, width * i, height * i);
        uniformSet4(color1, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, alpha);
        uniformSet4(color2, c2.getRed() / 255f, c2.getGreen() / 255f, c2.getBlue() / 255f, alpha);
        uniformSet4(color3, c3.getRed() / 255f, c3.getGreen() / 255f, c3.getBlue() / 255f, alpha);
        uniformSet4(color4, c4.getRed() / 255f, c4.getGreen() / 255f, c4.getBlue() / 255f, alpha);
    }

    @Override
    public void use() {
        var buffer = Minecraft.getInstance().getMainRenderTarget();
        ensureInput();
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, getFbo(buffer));
        GL30.glBlitFramebuffer(0, 0, buffer.width, buffer.height, 0, 0, buffer.width, buffer.height, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_LINEAR);
        super.use();
    }

    private static int getFbo(RenderTarget buffer) {
        try {
            return buffer.getClass().getField("fbo").getInt(buffer);
        } catch (Exception e) {
            try {
                java.lang.reflect.Field colorAttachment = buffer.getClass().getField("colorAttachment");
                Object tex = colorAttachment.get(buffer);
                if (tex != null) {
                    java.lang.reflect.Method getGlId = tex.getClass().getMethod("getGlId");
                    return (int) getGlId.invoke(tex);
                }
            } catch (Throwable ignored) {}
            return 0;
        }
    }

    private void ensureInput() {
        if (input != null) return;
        var window = Minecraft.getInstance().getWindow();
        input = new TextureTarget("rounded", window.getWidth(), window.getHeight(), false);
    }

    @Override
    protected void setup() {
        uSize = findUniform("uSize");
        uLocation = findUniform("uLocation");
        radius = findUniform("radius");
        color1 = findUniform("color1");
        color2 = findUniform("color2");
        color3 = findUniform("color3");
        color4 = findUniform("color4");
        ensureInput();
    }
}
