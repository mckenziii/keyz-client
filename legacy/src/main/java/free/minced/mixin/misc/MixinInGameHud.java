package free.minced.mixin.misc;

import free.minced.modules.impl.misc.MiscHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class MixinInGameHud {
    @Unique
    private Entity keyz$freeCamera;

    /**
     * FreeCam: the HUD draws the hotbar, health, food and armor of the camera entity only when it's a player; it's
     * you while the HUD draws, so they stay on screen.
     */
    @Inject(method = "render", at = @At("HEAD"))
    private void keyz$hudShowsYou(float tickDelta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        keyz$freeCamera = MiscHooks.freeCamera();
        if (keyz$freeCamera != null && mc.player != null) ((MinecraftClientCameraAccessor) mc).setKeyzCameraEntity(mc.player);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void keyz$hudBackToFreeCam(float tickDelta, CallbackInfo ci) {
        if (keyz$freeCamera != null) ((MinecraftClientCameraAccessor) MinecraftClient.getInstance()).setKeyzCameraEntity(keyz$freeCamera);
        keyz$freeCamera = null;
    }
}
