package free.minced.mixin.misc;

import free.minced.modules.impl.misc.MiscHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer {
    @Unique
    private Entity keyz$freeCamera;

    /**
     * FreeCam: the crosshair target (what you hit, mine and use) is found from the camera entity; aim it from you, as
     * new versions do while the camera is elsewhere.
     */
    @Inject(method = "updateTargetedEntity", at = @At("HEAD"))
    private void keyz$aimFromYou(float tickDelta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        keyz$freeCamera = MiscHooks.freeCamera();
        if (keyz$freeCamera != null && mc.player != null) ((MinecraftClientCameraAccessor) mc).setKeyzCameraEntity(mc.player);
    }

    @Inject(method = "updateTargetedEntity", at = @At("RETURN"))
    private void keyz$backToFreeCam(float tickDelta, CallbackInfo ci) {
        if (keyz$freeCamera != null) ((MinecraftClientCameraAccessor) MinecraftClient.getInstance()).setKeyzCameraEntity(keyz$freeCamera);
        keyz$freeCamera = null;
    }

    /** FreeCam: no hand, held item or in-wall/fire overlay at the camera (new versions draw the view as third person). */
    @Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
    private void keyz$noHandUnderFreeCam(float tickDelta, int anaglyphOffset, CallbackInfo ci) {
        if (MiscHooks.freeCamera() != null) ci.cancel();
    }
}
