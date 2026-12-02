package free.minced.modules.impl.misc;

import free.minced.compat.Compat;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import free.minced.compat.SlotActionType;
//? if >=1.12
import net.minecraft.util.Hand;
import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.player.EventSync;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.game.InventoryHandler;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.time.TimerHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import java.util.function.Consumer;

@ModuleDescriptor(name = "MiddleClick", category = ModuleCategory.MISC)
public class MiddleClick extends Module {
    private final BooleanSetting pearl = new BooleanSetting("Pearl", this, true);
    private final BooleanSetting inventory = new BooleanSetting("Inventory", this, false, () -> !pearl.isEnabled());
    private final BooleanSetting keyPresses = new BooleanSetting("Key Presses", this, true, () -> !pearl.isEnabled());
    private static final TimerHandler timer = new TimerHandler();

    /**
     * Pearl's hotbar key + use, then the old slot's key. From the main inventory it's moved to the hotbar and back.
     */
    private static void throwPearlWithKeys(MiddleClick module, int hotbarPearl) {
        if (KeyPresser.isBusy() || mc.player.isUsingItem()) return;
        int prevSlot = Compat.selectedSlot(mc.player.getInventory());
        if (hotbarPearl != -1) {
            KeyPresser.sequence(() -> {
                KeyPresser.selectHotbar(hotbarPearl);
                KeyPresser.press(mc.options.useKey);
            }, () -> KeyPresser.selectHotbar(prevSlot));
            return;
        }
        if (!module.getInventory().isEnabled()) return;
        int inventoryPearl = InventoryHandler.findItemInInventory(Items.ENDER_PEARL).slot();
        int emptyHotbar = InventoryHandler.findBestEmpySlot(true);
        if (inventoryPearl == -1 || emptyHotbar == -1) return;
        mc.interactionManager.clickSlot(0, inventoryPearl, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(0, emptyHotbar + 36, 0, SlotActionType.PICKUP, mc.player);
        KeyPresser.sequence(() -> {
            KeyPresser.selectHotbar(emptyHotbar);
            KeyPresser.press(mc.options.useKey);
        }, () -> KeyPresser.selectHotbar(prevSlot), () -> {
            mc.interactionManager.clickSlot(0, emptyHotbar + 36, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(0, inventoryPearl, 0, SlotActionType.PICKUP, mc.player);
        });
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventSync e) {
            if (pearl.isEnabled()) {
                if (mc.options.pickItemKey.isPressed()) {
                    Action.Pearl.doAction(e);
                }
            }
        }
    }


    public enum Action {
        Pearl((EventSync e) -> {
            if (timer.every(500)) {
                int epSlot1 = InventoryHandler.findItemInHotBar(Items.ENDER_PEARL).slot();
                MiddleClick module = Minced.getInstance().getModuleHandler().get(MiddleClick.class);
                if (module.getKeyPresses().isEnabled() && KeyPresser.canPress()) {
                    throwPearlWithKeys(module, epSlot1);
                    return;
                }
                if (!Minced.getInstance().getModuleHandler().get(MiddleClick.class).getInventory().isEnabled() || (Minced.getInstance().getModuleHandler().get(MiddleClick.class).getInventory().isEnabled() && epSlot1 != -1)) {
                    if (epSlot1 != -1) {
                        free.minced.primary.IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(epSlot1));
                        usePearl(epSlot1);
                        free.minced.primary.IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
                    }
                } else {
                    int bestEmptySlotH = InventoryHandler.findBestEmpySlot(true);
                    int epSlot = InventoryHandler.findItemInInventory(Items.ENDER_PEARL).slot();
                    if (epSlot != -1) {
                        mc.interactionManager.clickSlot(0, epSlot, 0, SlotActionType.PICKUP, mc.player);
                        mc.interactionManager.clickSlot(0, bestEmptySlotH + 36, 0, SlotActionType.PICKUP, mc.player);
                        free.minced.primary.IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(bestEmptySlotH));
                        usePearl(bestEmptySlotH);
                        // back to the slot you're holding (epSlot1 is always -1 here, which the server rejects)
                        free.minced.primary.IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
                        mc.interactionManager.clickSlot(0, bestEmptySlotH + 36, 0, SlotActionType.PICKUP, mc.player);
                        mc.interactionManager.clickSlot(0, epSlot, 0, SlotActionType.PICKUP, mc.player);
                    }
                }
            }
        }), None((EventSync e) -> {
        });
        private final Consumer<EventSync> r;

        Action(Consumer<EventSync> r) {
            this.r = r;
        }

        public void doAction(EventSync e) {
            r.accept(e);
        }
    }

    /** "Use the held item" for the pearl the server now thinks you hold (in this hotbar slot). */
    private static void usePearl(int hotbarSlot) {
        //? if >=1.12 {
        IHolder.sendPacket(Compat.useItemPacket(Hand.MAIN_HAND, 0, mc.player.getYaw(), mc.player.getPitch()));
        //?} else
        /*IHolder.sendPacket(Compat.useItemPacket(mc.player.getInventory().getStack(hotbarSlot)));*/
    }

    public BooleanSetting getInventory() {
        return this.inventory;
    }

    public BooleanSetting getKeyPresses() {
        return this.keyPresses;
    }
}
