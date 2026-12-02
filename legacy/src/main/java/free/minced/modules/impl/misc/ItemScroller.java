package free.minced.modules.impl.misc;

import free.minced.events.Event;
import free.minced.events.impl.input.EventClickSlot;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.NumberSetting;
import free.minced.compat.Compat;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import free.minced.compat.SlotActionType;
import free.minced.compat.GLFW;

import static free.minced.primary.other.KeyHandler.isKeyPressed;

/**
 * Shift + Ctrl + Q on an item throws out every stack of it; holding Shift and the mouse button and sweeping over
 * slots quick-moves each one (that part is in free.minced.mixin.misc.MixinHandledScreen).
 */
@ModuleDescriptor(name = "ItemScroller", category = ModuleCategory.MISC)
    public class ItemScroller extends Module {
        public final NumberSetting delay = new NumberSetting("Delay", this, 80f, 0, 500f, 1f);
        private boolean pauseListening = false;

        @Override
        public void onEvent(Event event) {
            if (event instanceof EventClickSlot e) {
                if ((isKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT) || isKeyPressed(GLFW.GLFW_KEY_RIGHT_SHIFT))
                        && (isKeyPressed(GLFW.GLFW_KEY_LEFT_CONTROL) || isKeyPressed(GLFW.GLFW_KEY_RIGHT_CONTROL))
                        && e.getSlotActionType() == SlotActionType.THROW
                        && !pauseListening) {
                    // a click outside the window comes through as THROW with slot -999, which crashed the game here
                    if (e.getSlot() < 0 || e.getSlot() >= mc.player.openScreenHandler.slots.size()) return;
                    ItemStack clicked = mc.player.openScreenHandler.slots.get(e.getSlot()).getStack();
                    if (Compat.isEmpty(clicked)) return; // 1.8.9 keeps empty slots as null
                    Item copy = clicked.getItem();
                    pauseListening = true;
                    for (int i2 = 0; i2 < mc.player.openScreenHandler.slots.size(); ++i2) {
                        ItemStack stack = mc.player.openScreenHandler.slots.get(i2).getStack();
                        if (!Compat.isEmpty(stack) && stack.getItem() == copy)
                            mc.interactionManager.clickSlot(mc.player.openScreenHandler.syncId, i2, 1, SlotActionType.THROW, mc.player);
                    }
                    pauseListening = false;
                }
            }
        }
    }