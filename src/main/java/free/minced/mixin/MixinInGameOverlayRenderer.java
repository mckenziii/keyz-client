package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.render.NoRender;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class MixinInGameOverlayRenderer {

    @Unique private static final NoRender NO_RENDER = Minced.getInstance().getModuleHandler().get(NoRender.class);

    //? if >=26.2 {
    /*@Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    *///?} else
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
    private static void removeFireOverlay(CallbackInfo ci) { // no target parameters: renderFire gained a sprite in 1.21.9
        if (NO_RENDER.canRemoveFireOverlay()) {
            ci.cancel();
        }
    }

    //? if >=26.2 {
    /*@Inject(method = "submitWater", at = @At("HEAD"), cancellable = true)
    *///?} else
    @Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
    private static void removeUnderwaterOverlay(CallbackInfo ci) { // no target parameters: the buffer source was added in 1.21.4
        if (NO_RENDER.canRemoveWaterOverlay()) {
            ci.cancel();
        }
    }

    //? if >=26.2 {
    /*@Inject(method = "submitBlockSprite", at = @At("HEAD"), cancellable = true)
    *///?} else
    @Inject(method = "renderTex", at = @At("HEAD"), cancellable = true)
    private static void removeRenderInWallOverlay(CallbackInfo ci) {
        if (NO_RENDER.canRemoveBlockOverlay()) {
            ci.cancel();
        }
    }

}
