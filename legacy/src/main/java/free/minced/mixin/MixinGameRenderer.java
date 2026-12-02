package free.minced.mixin;

import free.minced.compat.Compat;
import free.minced.compat.MatrixStack;
import free.minced.events.EventCollects;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.render.RenderSystemCompat;
import java.nio.FloatBuffer;
import net.minecraft.client.render.GameRenderer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * KeYZ's world overlays (Render3DEvent), drawn after the world and before the first-person hand, under the camera's
 * OpenGL matrices (positions relative to {@link Compat#cameraPos()}).
 */
@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer {
    @Unique
    private static final FloatBuffer KEYZ_MATRIX = BufferUtils.createFloatBuffer(16);

    @Inject(method = "renderWorld(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=hand"))
    private void keyz$render3d(int anaglyphFilter, float tickDelta, long limitTime, CallbackInfo ci) {
        // the camera's matrices, for projecting world positions to the screen (DrawHandler.projectCoordinates)
        KEYZ_MATRIX.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, KEYZ_MATRIX);
        DrawHandler.lastProjMat.set(KEYZ_MATRIX);
        KEYZ_MATRIX.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, KEYZ_MATRIX);
        DrawHandler.lastModMat.set(KEYZ_MATRIX);
        DrawHandler.lastWorldSpaceMatrix.identity();

        MatrixStack matrices = new MatrixStack();
        RenderSystemCompat.reset();
        EventCollects.call(new Render3DEvent(matrices, tickDelta));
        RenderSystemCompat.reset();
        DrawHandler.onRender3D(matrices);
        RenderSystemCompat.restoreVanilla();
    }
}
