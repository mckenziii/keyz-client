package free.minced.mixin.misc;

import free.minced.modules.impl.misc.MiscHooks;
import free.minced.systems.command.api.ChatInput;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class MixinClientPlayerEntity {
    /** ".command" and ",global chat" are handled by KeYZ and never sent to the server (old versions send chat here). */
    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void keyz$chatInput(String message, CallbackInfo ci) {
        if (message != null && ChatInput.handle(message)) ci.cancel();
    }

    /** NoPush "Blocks": not pushed out of blocks you're stuck in. */
    @Inject(method = "pushOutOfBlocks", at = @At("HEAD"), cancellable = true)
    private void keyz$noPushOutOfBlocks(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (MiscHooks.noPush("Blocks")) cir.setReturnValue(false);
    }

    /**
     * FreeCam: the game moves you from your keys and sends your movement only while you're the camera entity; you
     * still are, as far as that goes, while the world is drawn from FreeCam's camera.
     */
    @Inject(method = "isCamera", at = @At("HEAD"), cancellable = true)
    private void keyz$stillYouUnderFreeCam(CallbackInfoReturnable<Boolean> cir) {
        if (MiscHooks.freeCamera() != null) cir.setReturnValue(true);
    }
}
