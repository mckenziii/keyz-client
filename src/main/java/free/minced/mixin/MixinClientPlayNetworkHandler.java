package free.minced.mixin;

import free.minced.systems.command.api.ChatInput;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class MixinClientPlayNetworkHandler {
    /** Joined a world or server: queue the KeYZ welcome note (JoinMessage). */
    @Inject(method = "handleLogin", at = @At("RETURN"))
    private void afterGameJoin(net.minecraft.network.protocol.game.ClientboundLoginPacket packet, CallbackInfo ci) {
        free.minced.modules.impl.display.JoinMessage.onJoin();
    }

    /** ".command" and ",global chat" are handled by KeYZ and never sent to the server. */
    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void sendChatMessageHook(@NotNull String message, CallbackInfo ci) {
        if (ChatInput.handle(message)) ci.cancel();
    }
}
