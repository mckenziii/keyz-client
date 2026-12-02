package free.minced.mixin.misc;

import free.minced.modules.impl.misc.Optimization;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntityRenderer.class)
public abstract class MixinItemEntityRenderer {
    /** Optimization "Dropped Items": a dropped stack is drawn as one item (method_10222 = how many copies to draw, 1-5). */
    @Inject(method = "method_10222", at = @At("HEAD"), cancellable = true)
    private void keyz$singleDroppedItem(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (Optimization.singleDroppedItems()) cir.setReturnValue(1);
    }
}
