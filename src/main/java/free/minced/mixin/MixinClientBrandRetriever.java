package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.misc.ClientSpoof;
import net.minecraft.client.ClientBrandRetriever;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ClientBrandRetriever.class})
public class MixinClientBrandRetriever {
    @Inject(method = "getClientModName", at = {@At("HEAD")}, cancellable = true, remap = false)
    private static void getClientModNameHook(CallbackInfoReturnable<String> cir) {
        // the brand is requested while Minecraft is still constructing, possibly before modules are registered
        if (Minced.getInstance() == null || Minced.getInstance().getModuleHandler() == null) return;
        ClientSpoof clientSpoof;
        try {
            clientSpoof = Minced.getInstance().getModuleHandler().get(ClientSpoof.class);
        } catch (RuntimeException e) {
            return;
        }
        if (clientSpoof.isEnabled()) {
            cir.setReturnValue(clientSpoof.getClientName());
        }
    }
}