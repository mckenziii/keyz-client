package free.minced.modules.impl.misc;

import free.minced.compat.Compat;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.HeldItemChangeS2CPacket;
import free.minced.events.Event;
import free.minced.events.impl.player.PacketEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.systems.SharedClass;

@ModuleDescriptor(name = "ItemsFix", category = ModuleCategory.MISC)
public class ItemsFix extends Module {
    @Override
    public void onEvent(Event event) {
        if (event instanceof PacketEvent.Receive e) {
            if (e.getPacket() instanceof HeldItemChangeS2CPacket packet) {
                event.setCancel(true);
                if (mc.player != null) {
                    // the server is on packet.slot() now; record that first, or the correction below is dropped as
                    // a duplicate and the server stays on a different slot than the one you see
                    SharedClass.serverSideSlot = free.minced.compat.Compat.heldSlot(packet);
                    IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
                }
            }
        }
    }
}
