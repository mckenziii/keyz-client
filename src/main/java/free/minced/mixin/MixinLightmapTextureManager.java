package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.render.FullBright;
//? if >=26.1 {
/*import net.minecraft.client.renderer.LightmapRenderStateExtractor;
*///?} else
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

// From 26.1 the lightmap's inputs (gamma among them) are gathered by LightmapRenderStateExtractor.extract
//? if >=26.1 {
/*@Mixin(LightmapRenderStateExtractor.class)
*///?} else
@Mixin(LightTexture.class)
public class MixinLightmapTextureManager {
    /**
     * The lightmap is computed on the GPU since 1.21.5; the gamma (brightness option) is one of its
     * inputs. FullBright raises it past the slider's maximum of 1, which lights everything up.
     */
    //? if >=26.1 {
    /*@Redirect(method = "extract",
    *///?} else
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
