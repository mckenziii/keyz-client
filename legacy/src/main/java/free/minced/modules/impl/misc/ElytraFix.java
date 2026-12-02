package free.minced.modules.impl.misc;

// no elytra on 1.8.9
//? if >=1.12 {
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import free.minced.compat.SlotActionType;
import free.minced.events.Event;
import free.minced.events.impl.player.EventSync;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.time.TimerHandler;

@ModuleDescriptor(name = "ElytraFix", category = ModuleCategory.MISC)
public class ElytraFix extends Module {
    final TimerHandler fixTimer = new TimerHandler();

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventSync e) {
            // a chestplate held on the cursor (old versions keep the cursor stack in the player's inventory)
            ItemStack cursor = mc.player.inventory.getCursorStack();
            if (MobEntity.method_13083(cursor) == EquipmentSlot.CHEST) { // the slot an item is worn in
                if (!cursor.isOf(Items.ELYTRA)) {
                    if (mc.player.getStack(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
                        mc.interactionManager.clickSlot(0, 6, 1, SlotActionType.PICKUP, mc.player);
                        int empty = findEmptySlot();
                        boolean needDrop = (empty == 999);
                        if (needDrop) {
                            empty = 9;
                        }
                        mc.interactionManager.clickSlot(0, empty, 1, SlotActionType.PICKUP, mc.player);
                        if (needDrop) {
                            mc.interactionManager.clickSlot(0, -999, 1, SlotActionType.PICKUP, mc.player);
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
        for (int i = 0; i < 36; i++) if (mc.player.getInventory().getStack(i).isEmpty()) return i < 9 ? i + 36 : i;
        return 999;
    }

    public TimerHandler getFixTimer() {
        return this.fixTimer;
    }
}
//?}
