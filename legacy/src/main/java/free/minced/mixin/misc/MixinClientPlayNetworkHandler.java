package free.minced.mixin.misc;

import free.minced.modules.impl.display.JoinMessage;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MixinClientPlayNetworkHandler {
    /** Joined a world or server: queue the KeYZ welcome note (JoinMessage). */
    @Inject(method = "onGameJoin", at = @At("RETURN"))
    private void keyz$afterGameJoin(GameJoinS2CPacket packet, CallbackInfo ci) {
        JoinMessage.onJoin();
    }
}
