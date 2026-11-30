package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.render.NoRender;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import free.minced.events.EventCollects;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.render.RenderSystemCompat;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer {

    /** The world projection (FOV, view bobbing, nausea) as the game sets it for world rendering. */
    @ModifyArg(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/RawProjectionMatrix;set(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    private Matrix4f captureProjection(Matrix4f projection) {
        DrawHandler.lastProjMat.set(projection);
        return projection;
    }

    /**
     * Runs right after the world is drawn: the world projection and depth buffer are still in place
     * (the game clears depth and switches to the hand projection later in renderWorld).
     * Modules get a matrix stack rotated to the camera and draw at camera-relative positions.
     */
    @Inject(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;render(Lnet/minecraft/client/util/ObjectAllocator;Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V", shift = At.Shift.AFTER))
    private void render3dHook(RenderTickCounter tickCounter, CallbackInfo ci) {
        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        MatrixStack matrix = new MatrixStack();
        matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
        matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180.0F));

        DrawHandler.lastModMat.identity();
        DrawHandler.lastWorldSpaceMatrix.set(matrix.peek().getPositionMatrix());

        RenderSystemCompat.reset();
        EventCollects.call(new Render3DEvent(matrix, tickCounter.getTickProgress(false)));
        DrawHandler.onRender3D(matrix);
        RenderSystemCompat.reset();
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void removeHurtCam(MatrixStack matrices, float delta, CallbackInfo ci) {
        NoRender noRender = Minced.getInstance().getModuleHandler().get(NoRender.class);

        if (noRender.canRemoveHurtCam()) {
            ci.cancel();
        }
    }
}
