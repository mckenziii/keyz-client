package free.minced.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import free.minced.Minced;
import free.minced.modules.impl.render.FullBright;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(LightmapTextureManager.class)
public class MixinLightmapTextureManager {
    /**
     * The lightmap is computed on the GPU since 1.21.5; the gamma (brightness option) is one of its
     * inputs. FullBright raises it past the slider's maximum of 1, which lights everything up.
     */
    @Redirect(method = "update",
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/GameOptions;getGamma()Lnet/minecraft/client/option/SimpleOption;")),
            at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0))
    private float fullBrightGamma(Double gamma) {
        FullBright fullBright = Minced.getInstance().getModuleHandler().get(FullBright.class);
        if (fullBright.isEnabled()) {
            return Math.max(gamma.floatValue(), fullBright.brightness.getValue().floatValue());
        }
        return gamma.floatValue();
    }
}
