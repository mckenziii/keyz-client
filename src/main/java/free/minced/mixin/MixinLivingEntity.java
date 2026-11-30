package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventJumpAxis;
import free.minced.events.impl.player.EventPlayerJump;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LivingEntity.class, priority = 900)
public class MixinLivingEntity {
    @Inject(method = "jump", at = @At("HEAD"))
    private void onJumpPre(CallbackInfo ci) {
        EventCollects.call(new EventPlayerJump(true));
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void onJump(CallbackInfo ci) {
        EventCollects.call(new EventJumpAxis());
    }

    @Inject(method = "jump", at = @At("RETURN"))
    private void onJumpPost(CallbackInfo ci) {
        EventCollects.call(new EventPlayerJump(false));
    }
}
