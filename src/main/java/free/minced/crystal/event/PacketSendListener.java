package free.minced.crystal.event;

import net.minecraft.network.packet.Packet;

public interface PacketSendListener {
    void onPacketSend(PacketSendEvent event);

    class PacketSendEvent extends CancellableEvent {
        public Packet<?> packet;

        public PacketSendEvent(Packet<?> packet) {
            this.packet = packet;
        }
    }
}
