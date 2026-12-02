package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.render.FullBright;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(LightTexture.class)
public class MixinLightmapTextureManager {
    /**
     * The lightmap is computed on the GPU since 1.21.5; the gamma (brightness option) is one of its
     * inputs. FullBright raises it past the slider's maximum of 1, which lights everything up.
     */
    @Redirect(method = "updateLightTexture",
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;")),
            at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0))
    private float fullBrightGamma(Double gamma) {
        FullBright fullBright = Minced.getInstance().getModuleHandler().get(FullBright.class);
        if (fullBright.isEnabled()) {
            return Math.max(gamma.floatValue(), fullBright.brightness.getValue().floatValue());
        }
        return gamma.floatValue();
    }
}
