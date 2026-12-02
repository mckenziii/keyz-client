package free.minced.framework.render.shaders.impl;

import free.minced.framework.render.shaders.GlProgram;
import free.minced.framework.render.shaders.WindowResizeCallback;
import org.lwjgl.opengl.GL30;

import java.awt.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import static free.minced.primary.IHolder.mc;

import com.mojang.blaze3d.opengl.Uniform;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

public class BlurShader extends GlProgram {
    private Uniform uSize;
    private Uniform uLocation;
    private Uniform radius;
    private Uniform inputResolution;
    private Uniform brightness;
    private Uniform quality;
    private RenderTarget input;
    private Uniform color1;

    public BlurShader() {
        super(Identifier.fromNamespaceAndPath("minced", "blur"), DefaultVertexFormat.POSITION);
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

    public void setParameters(float x, float y, float width, float height, float r, Color c1, float blurStrenth, float blurOpacity) {
        float i = (float) mc.getWindow().getGuiScale();
        uniformSet(radius, r * i);
        uniformSet(uLocation, x * i, -y * i + mc.getWindow().getGuiScaledHeight() * i - height * i);
        uniformSet(uSize, width * i, height * i);
        uniformSet(this.brightness, blurOpacity);
        uniformSet(this.quality, blurStrenth);
        uniformSet4(color1, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, 1f);
    }

    @Override
    public void use() {
        var buffer = Minecraft.getInstance().getMainRenderTarget();

        ensureInput();
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, getFbo(buffer));
        GL30.glBlitFramebuffer(0, 0, buffer.width, buffer.height, 0, 0, buffer.width, buffer.height, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_LINEAR);

        super.use();
        uniformSet(this.inputResolution, (float) buffer.width, (float) buffer.height);
        //this.backingProgram.addSamplerTexture("InputSampler", this.input.getColorTexture());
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
        this.input = new TextureTarget("blur", window.getWidth(), window.getHeight(), false);
    }

    @Override
    protected void setup() {
        this.inputResolution = this.findUniform("InputResolution");
        this.brightness = this.findUniform("Brightness");
        this.quality = this.findUniform("Quality");
        this.color1 = findUniform("color1");
        this.uSize = findUniform("uSize");
        this.uLocation = findUniform("uLocation");
        this.radius = findUniform("radius");
        ensureInput();
    }
}
