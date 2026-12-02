package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventJumpAxis;
import free.minced.events.impl.player.EventPlayerJump;
import free.minced.primary.IHolder;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The local player's jump events. */
@Mixin(value = LivingEntity.class, priority = 900)
public abstract class MixinLivingEntity {

    @Inject(method = "jump", at = @At("HEAD"))
    private void keyz$jumpPre(CallbackInfo ci) {
        if ((Object) this != IHolder.mc.player) return;
        EventCollects.call(new EventPlayerJump(true));
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void keyz$jumpAxis(CallbackInfo ci) {
        if ((Object) this != IHolder.mc.player) return;
        EventCollects.call(new EventJumpAxis());
    }

    @Inject(method = "jump", at = @At("RETURN"))
    private void keyz$jumpPost(CallbackInfo ci) {
        if ((Object) this != IHolder.mc.player) return;
        EventCollects.call(new EventPlayerJump(false));
    }
}
