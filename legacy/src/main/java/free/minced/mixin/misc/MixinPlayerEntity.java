package free.minced.mixin.misc;

import free.minced.modules.impl.misc.MiscHooks;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class MixinPlayerEntity {
    /**
     * NoPush "Water": flowing water doesn't push you. canFly() is (Legacy Yarn's name for) "is pushed by water", only
     * asked by World's water push (method_3610).
     */
    @Inject(method = "canFly", at = @At("HEAD"), cancellable = true)
    private void keyz$noWaterPush(CallbackInfoReturnable<Boolean> cir) {
        if (MiscHooks.noPush((PlayerEntity) (Object) this, "Water")) cir.setReturnValue(false);
    }
}
