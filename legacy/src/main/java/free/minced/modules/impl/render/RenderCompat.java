package free.minced.modules.impl.render;

import com.mojang.blaze3d.platform.GlStateManager;
import free.minced.compat.Compat;
import free.minced.compat.DrawMode;
import free.minced.compat.Vertex;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * World drawing helpers for the render modules on old Minecraft. Everything here runs inside KeYZ's Render3DEvent,
 * where OpenGL's model-view matrix is the camera's and positions are relative to {@link Compat#cameraPos()}.
 */
public final class RenderCompat {
    private static final float RAD = (float) (Math.PI / 180.0);

    private RenderCompat() {
    }

    /**
     * Starts a batch of glowing (additive), camera-facing textured quads: format POSITION_TEXTURE_COLOR, depth tested
     * but not written. Fill it with {@link Vertex#addUv} and finish with {@link #endBillboards()}.
     */
    public static BufferBuilder beginBillboards(Identifier texture) {
        MinecraftClient.getInstance().getTextureManager().bindTexture(texture);
        BufferBuilder buffer = Vertex.begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        GlStateManager.enableTexture();
        GlStateManager.disableLighting();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.enableDepthTest();
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();
        return buffer;
    }

    public static void endBillboards() {
        Vertex.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
    }

    /** A matrix that puts a quad at this world position, turned to face the camera. */
    public static Matrix4f billboard(double x, double y, double z) {
        Vec3d cam = Compat.cameraPos();
        return new Matrix4f()
                .translate((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z))
                .rotateY(-Compat.cameraYaw() * RAD)
                .rotateX(Compat.cameraPitch() * RAD);
    }

    /** Linear interpolation between the last tick's value and this tick's, by the frame's partial tick. */
    public static double lerp(double prev, double now) {
        return prev + (now - prev) * Compat.partialTick(false);
    }
}
