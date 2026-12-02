package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.input.EventFinishEat;
import free.minced.primary.IHolder;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.12 {
import net.minecraft.entity.LivingEntity;
//?} else
/*import net.minecraft.entity.player.PlayerEntity;*/

/** EventFinishEat: the local player finished using (eating, drinking) an item. */
@Mixin(ItemStack.class)
public abstract class MixinItemStack {
    //? if >=1.12 {
    @Inject(method = "method_11388", at = @At("HEAD"))
    private void keyz$finishUsing(World world, LivingEntity user, CallbackInfoReturnable<ItemStack> cir) {
    //?} else {
    /*@Inject(method = "onFinishUse", at = @At("HEAD"))
    private void keyz$finishUsing(World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
    *///?}
        if (user == IHolder.mc.player) {
            EventCollects.call(new EventFinishEat(((ItemStack) (Object) this).getItem()));
        }
    }
}
