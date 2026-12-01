package free.minced.mixin;

import free.minced.systems.command.api.ChatInput;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class MixinClientPlayNetworkHandler {
    /** Joined a world or server: queue the KeYZ welcome note (JoinMessage). */
    @Inject(method = "onGameJoin", at = @At("RETURN"))
    private void afterGameJoin(net.minecraft.network.packet.s2c.play.GameJoinS2CPacket packet, CallbackInfo ci) {
        free.minced.modules.impl.display.JoinMessage.onJoin();
    }

    /** ".command" and ",global chat" are handled by KeYZ and never sent to the server. */
    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void sendChatMessageHook(@NotNull String message, CallbackInfo ci) {
        if (ChatInput.handle(message)) ci.cancel();
    }
}
