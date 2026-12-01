package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventJumpAxis;
import free.minced.events.impl.player.EventPlayerJump;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LivingEntity.class, priority = 900)
public class MixinLivingEntity {
    // Only your own jumps: these fired for every mob that jumped (and for the singleplayer server's copy of
    // you, on the server thread), so modules that react to your jump also reacted to mobs.
    @Inject(method = "jump", at = @At("HEAD"))
    private void onJumpPre(CallbackInfo ci) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        EventCollects.call(new EventPlayerJump(true));
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void onJump(CallbackInfo ci) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        EventCollects.call(new EventJumpAxis());
    }

    @Inject(method = "jump", at = @At("RETURN"))
    private void onJumpPost(CallbackInfo ci) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        EventCollects.call(new EventPlayerJump(false));
    }
}
