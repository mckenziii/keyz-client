package free.minced.modules.impl.misc;


import lombok.Getter;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import free.minced.events.Event;
import free.minced.events.impl.player.EventSync;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.time.TimerHandler;

@Getter
@ModuleDescriptor(name = "ElytraFix", category = ModuleCategory.MISC)

public class ElytraFix extends Module {

    final TimerHandler fixTimer = new TimerHandler();

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventSync e) {
            if (mc.player.getEquipmentSlotForItem(mc.player.containerMenu.getCarried()) == EquipmentSlot.CHEST) {
                if (!mc.player.containerMenu.getCarried().is(Items.ELYTRA)) {
                    if (mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
                        mc.gameMode.handleInventoryMouseClick(0, 6, 1, ClickType.PICKUP, mc.player);
                        int empty = findEmptySlot();
                        boolean needDrop = (empty == 999);
                        if (needDrop) {
                            empty = 9;
                        }
                        mc.gameMode.handleInventoryMouseClick(0, empty, 1, ClickType.PICKUP, mc.player);
                        if (needDrop) {
                            mc.gameMode.handleInventoryMouseClick(0, -999, 1, ClickType.PICKUP, mc.player);
                        }
                        fixTimer.reset();
                    }
                }
            }
        }
    }

    @Override
    public void onDisable() {
        fixTimer.reset();
        super.onDisable();
    }

    public static int findEmptySlot() {
        for (int i = 0; i < 36; i++)
            if (mc.player.getInventory().getItem(i).isEmpty()) return i < 9 ? i + 36 : i;
        return 999;
    }
}
