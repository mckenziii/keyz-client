package free.minced.framework.render.shaders.impl;

import free.minced.framework.render.shaders.GlProgram;
import free.minced.framework.render.shaders.WindowResizeCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL30;

import java.awt.*;

import static free.minced.primary.IHolder.mc;

public class BlurShader extends GlProgram {
    private GlUniform uSize;
    private GlUniform uLocation;
    private GlUniform radius;
    private GlUniform inputResolution;
    private GlUniform brightness;
    private GlUniform quality;
    private Framebuffer input;
    private GlUniform color1;

    public BlurShader() {
        super(Identifier.of("minced", "blur"), VertexFormats.POSITION);
        WindowResizeCallback.EVENT.register((client, window) -> {
            if (input != null) input.resize(window.getFramebufferWidth(), window.getFramebufferHeight());
        });
    }

    private static void uniformSet(GlUniform u, float a) {
        try { u.getClass().getMethod("set", float.class).invoke(u, a); } catch (Throwable ignored) {}
    }
    private static void uniformSet(GlUniform u, float a, float b) {
        try { u.getClass().getMethod("set", float.class, float.class).invoke(u, a, b); } catch (Throwable ignored) {}
    }
    private static void uniformSet4(GlUniform u, float a, float b, float c, float d) {
        try { u.getClass().getMethod("set", float.class, float.class, float.class, float.class).invoke(u, a, b, c, d); } catch (Throwable ignored) {}
    }

    public void setParameters(float x, float y, float width, float height, float r, Color c1, float blurStrenth, float blurOpacity) {
        float i = (float) mc.getWindow().getScaleFactor();
        uniformSet(radius, r * i);
        uniformSet(uLocation, x * i, -y * i + mc.getWindow().getScaledHeight() * i - height * i);
        uniformSet(uSize, width * i, height * i);
        uniformSet(this.brightness, blurOpacity);
        uniformSet(this.quality, blurStrenth);
        uniformSet4(color1, c1.getRed() / 255f, c1.getGreen() / 255f, c1.getBlue() / 255f, 1f);
    }

    @Override
    public void use() {
        var buffer = MinecraftClient.getInstance().getFramebuffer();

        ensureInput();
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, getFbo(buffer));
        GL30.glBlitFramebuffer(0, 0, buffer.textureWidth, buffer.textureHeight, 0, 0, buffer.textureWidth, buffer.textureHeight, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_LINEAR);

        super.use();
        uniformSet(this.inputResolution, (float) buffer.textureWidth, (float) buffer.textureHeight);
        //this.backingProgram.addSamplerTexture("InputSampler", this.input.getColorTexture());
    }

    private static int getFbo(Framebuffer buffer) {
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
        var window = MinecraftClient.getInstance().getWindow();
        this.input = new SimpleFramebuffer("blur", window.getFramebufferWidth(), window.getFramebufferHeight(), false);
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
