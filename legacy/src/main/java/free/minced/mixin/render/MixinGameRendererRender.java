package free.minced.mixin.render;

import free.minced.modules.impl.render.RenderHooks;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.GameRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NoRender's HurtCam and FullBright's lightmap gamma. */
@Mixin(GameRenderer.class)
public abstract class MixinGameRendererRender {

    /** The camera shake when you're hurt (and the death tilt), like modern tiltViewWhenHurt. */
    @Inject(method = "bobViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void keyz$noHurtCam(float tickDelta, CallbackInfo ci) {
        if (RenderHooks.noHurtCam()) ci.cancel();
    }

    /** The brightness option as the lightmap reads it: FullBright raises it past the slider's maximum of 1. */
    @Redirect(method = "updateLightmap", at = @At(value = "FIELD", target = "Lnet/minecraft/client/option/GameOptions;gamma:F", opcode = Opcodes.GETFIELD))
    private float keyz$fullBrightGamma(GameOptions options) {
        return RenderHooks.gamma(options.gamma);
    }
}
