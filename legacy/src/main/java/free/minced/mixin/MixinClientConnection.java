package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.player.PacketEvent;
import free.minced.modules.Module;
import free.minced.primary.IHolder;
import free.minced.systems.SharedClass;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Packets in and out (PacketEvent): received packets before they are handled, sent ones before they go out.
 * Only the game's own connection to the server: in singleplayer the built-in server's connections are ClientConnections
 * in the same game too (and use the same send method on old versions), and must not reach the modules.
 */
@Mixin(ClientConnection.class)
public abstract class MixinClientConnection {

    @Unique
    private boolean keyz$isClientConnection() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc != null && mc.getNetworkHandler() != null && mc.getNetworkHandler().getClientConnection() == (Object) this;
    }

    @Inject(method = "channelRead0", at = @At("HEAD"), cancellable = true, remap = false)
    private void keyz$receive(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (IHolder.fullNullCheck() || !keyz$isClientConnection()) return;
        PacketEvent.Receive event = new PacketEvent.Receive(packet);
        EventCollects.call(event);
        if (!event.isCancel()) SharedClass.onPacketReceive(event);
        if (event.getPacket() instanceof PlayerPositionLookS2CPacket) {
            Module.setBackTimer.reset();
        }
        if (event.isCancel()) ci.cancel();
    }

    @Inject(method = "channelRead0", at = @At("RETURN"), remap = false)
    private void keyz$receivePost(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (IHolder.fullNullCheck() || !keyz$isClientConnection()) return;
        EventCollects.call(new PacketEvent.ReceivePost(packet));
    }

    @Inject(method = "send(Lnet/minecraft/network/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void keyz$send(Packet<?> packet, CallbackInfo ci) {
        if (IHolder.fullNullCheck() || !keyz$isClientConnection()) return;
        PacketEvent.Send event = new PacketEvent.Send(packet);
        EventCollects.call(event);
        SharedClass.onSyncWithServer(event);
        if (event.isCancel()) ci.cancel();
    }

    @Inject(method = "send(Lnet/minecraft/network/Packet;)V", at = @At("RETURN"))
    private void keyz$sendPost(Packet<?> packet, CallbackInfo ci) {
        if (IHolder.fullNullCheck() || !keyz$isClientConnection()) return;
        EventCollects.call(new PacketEvent.SendPost(packet));
    }
}
