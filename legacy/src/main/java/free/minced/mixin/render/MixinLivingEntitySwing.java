package free.minced.mixin.render;

import free.minced.modules.impl.render.RenderHooks;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SwingAnimations' "Slow Animation": the arm swing's length in ticks (vanilla 6, changed by haste/mining fatigue). */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntitySwing {

    @Inject(method = "getMiningSpeedMultiplier", at = @At("HEAD"), cancellable = true)
    private void keyz$slowSwing(CallbackInfoReturnable<Integer> cir) {
        int ticks = RenderHooks.swingDuration();
        if (ticks > 0) cir.setReturnValue(ticks);
    }
}
