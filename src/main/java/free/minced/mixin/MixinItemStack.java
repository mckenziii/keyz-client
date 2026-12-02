package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.input.EventFinishEat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


import static free.minced.primary.IHolder.mc;

@Mixin(ItemStack.class)
public abstract class MixinItemStack {
    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void onFinishUsing(Level world, LivingEntity user, CallbackInfoReturnable<ItemStack> info) {
        if (user == mc.player) {
            EventFinishEat event = new EventFinishEat(((ItemStack) (Object) this).getItem());
            EventCollects.call(event);
        }
    }
}
