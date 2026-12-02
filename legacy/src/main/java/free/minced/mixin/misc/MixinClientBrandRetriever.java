package free.minced.mixin.misc;

import free.minced.modules.impl.misc.ClientSpoof;
import net.minecraft.client.ClientBrandRetriever;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientBrandRetriever.class)
public abstract class MixinClientBrandRetriever {
    /** ClientSpoof: the brand servers are told on join ("MC|Brand"). ClientBrandRetriever isn't obfuscated. */
    @Inject(method = "getClientModName", at = @At("HEAD"), cancellable = true, remap = false)
    private static void keyz$spoofBrand(CallbackInfoReturnable<String> cir) {
        String brand = ClientSpoof.spoofedBrand();
        if (brand != null) cir.setReturnValue(brand);
    }
}
