package free.minced.modules.impl.misc;

import free.minced.events.Event;
import free.minced.events.impl.input.EventClickSlot;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import org.lwjgl.glfw.GLFW;

import static free.minced.primary.other.KeyHandler.isKeyPressed;

@ModuleDescriptor(name = "ItemScroller", category = ModuleCategory.MISC)
    public class ItemScroller extends Module {
        public final NumberSetting delay = new NumberSetting("Delay", this, 80f, 0, 500f, 1f);
        private boolean pauseListening = false;

        @Override
        public void onEvent(Event event) {
            if (event instanceof EventClickSlot e) {
                if ((isKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT) || isKeyPressed(GLFW.GLFW_KEY_RIGHT_SHIFT))
                        && (isKeyPressed(GLFW.GLFW_KEY_LEFT_CONTROL) || isKeyPressed(GLFW.GLFW_KEY_RIGHT_CONTROL))
                        && e.getSlotActionType() == ClickType.THROW
                        && !pauseListening) {
                    // a click outside the window comes through as THROW with slot -999, which crashed the game here
                    if (e.getSlot() < 0 || e.getSlot() >= mc.player.containerMenu.slots.size()) return;
                    Item copy = mc.player.containerMenu.slots.get(e.getSlot()).getItem().getItem();
                    pauseListening = true;
                    for (int i2 = 0; i2 < mc.player.containerMenu.slots.size(); ++i2) {
                        if (mc.player.containerMenu.slots.get(i2).getItem().getItem() == copy)
                            mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, i2, 1, ClickType.THROW, mc.player);
                    }
                    pauseListening = false;
                }
            }
        }
    }