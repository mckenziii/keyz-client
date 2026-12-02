package free.minced.mixin.movement;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import free.minced.modules.impl.movement.NoSlowDown;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * NoSlowDown: tickMovement asks "using an item?" three times (the 80% input slowdown and the two sprint checks);
 * while NoSlowDown applies, the answer is no.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class MixinClientPlayerNoSlow {

    //? if >=1.12 {
    @WrapOperation(method = "tickMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/ClientPlayerEntity;method_13061()Z"))
    private boolean keyz$noSlow(ClientPlayerEntity player, Operation<Boolean> original) {
        return !NoSlowDown.active() && original.call(player);
    }
    //?} else {
    /*@WrapOperation(method = "tickMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/ClientPlayerEntity;isUsingItem()Z"))
    private boolean keyz$noSlow(ClientPlayerEntity player, Operation<Boolean> original) {
        return !NoSlowDown.active() && original.call(player);
    }
    *///?}
}
