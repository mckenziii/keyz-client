package free.minced.mixin;

import free.minced.compat.Compat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import free.minced.Minced;
import free.minced.modules.impl.render.NoRender;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import free.minced.events.EventCollects;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.render.RenderSystemCompat;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer {

    /** The world projection (FOV, view bobbing, nausea) as the game sets it for world rendering. */
    // before 1.21.6 the projection went straight to RenderSystem (through GameRenderer.resetProjectionMatrix before 1.21.2)
    //? if >=1.21.6 {
    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PerspectiveProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    //?} else if >=1.21.2 {
    /*@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setProjectionMatrix(Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/ProjectionType;)V"), index = 0)
    *///?} else
    /*@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;resetProjectionMatrix(Lorg/joml/Matrix4f;)V"))*/
    private Matrix4f captureProjection(Matrix4f projection) {
        DrawHandler.lastProjMat.set(projection);
        return projection;
    }

    /**
     * Runs right after the world is drawn: the world projection and depth buffer are still in place
     * (the game clears depth and switches to the hand projection later in renderWorld).
     * Modules get a matrix stack rotated to the camera and draw at camera-relative positions.
     */
    // LevelRenderer.renderLevel takes three matrices from 1.21.9, two before; before 1.21.6 also the GameRenderer, before 1.21.4 the LightTexture
    //? if >=1.21.9 {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V", shift = At.Shift.AFTER))
    //?} else if >=1.21.6 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V", shift = At.Shift.AFTER))
    *///?} else if >=1.21.4 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
    *///?} else if >=1.21.2 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
    *///?} else if >=1.21 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
    *///?} else if >=1.20.5 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
    *///?} else
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))*/
    private void render3dHook(CallbackInfo ci) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        PoseStack matrix = new PoseStack();
        matrix.mulPose(Axis.XP.rotationDegrees(Compat.pitch(camera)));
        matrix.mulPose(Axis.YP.rotationDegrees(Compat.yaw(camera) + 180.0F));

        DrawHandler.lastModMat.identity();
        DrawHandler.lastWorldSpaceMatrix.set(matrix.last().pose());

        RenderSystemCompat.reset();
        EventCollects.call(new Render3DEvent(matrix, Compat.partialTick(false)));
        DrawHandler.onRender3D(matrix);
        RenderSystemCompat.reset();
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void removeHurtCam(PoseStack matrices, float delta, CallbackInfo ci) {
        NoRender noRender = Minced.getInstance().getModuleHandler().get(NoRender.class);

        if (noRender.canRemoveHurtCam()) {
            ci.cancel();
        }
    }

    // Reach before 1.20.5: pick() drops entity hits further than 3 blocks (9 = 3 squared)
    //? if <1.20.5 {
    /*@org.spongepowered.asm.mixin.injection.ModifyConstant(method = "pick", constant = @org.spongepowered.asm.mixin.injection.Constant(doubleValue = 9.0))
    private double reachEntities(double vanillaSquared) {
        free.minced.modules.impl.combat.Reach reach = Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.combat.Reach.class);
        return reach.isEnabled() && reach.getPlayers() ? (double) reach.getRange() * reach.getRange() : vanillaSquared;
    }
    *///?}
}
