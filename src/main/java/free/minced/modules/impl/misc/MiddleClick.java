package free.minced.modules.impl.misc;

import free.minced.compat.Compat;



import lombok.Getter;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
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

    @Getter
    private final BooleanSetting inventory = new BooleanSetting("Inventory", this, false, () -> !pearl.isEnabled());
    @Getter
    private final BooleanSetting keyPresses = new BooleanSetting("Key Presses", this, true, () -> !pearl.isEnabled());
    private static final TimerHandler timer = new TimerHandler();

    /** Pearl's hotbar key + use, then the old slot's key. From the main inventory it's moved to the hotbar and back. */
    private static void throwPearlWithKeys(MiddleClick module, int hotbarPearl) {
        if (KeyPresser.isBusy() || mc.player.isUsingItem()) return;
        int prevSlot = Compat.selectedSlot(mc.player.getInventory());
        if (hotbarPearl != -1) {
            KeyPresser.sequence(
                    () -> {
                        KeyPresser.selectHotbar(hotbarPearl);
                        KeyPresser.press(mc.options.keyUse);
                    },
                    () -> KeyPresser.selectHotbar(prevSlot));
            return;
        }
        if (!module.getInventory().isEnabled()) return;
        int inventoryPearl = InventoryHandler.findItemInInventory(Items.ENDER_PEARL).slot();
        int emptyHotbar = InventoryHandler.findBestEmpySlot(true);
        if (inventoryPearl == -1 || emptyHotbar == -1) return;
        mc.gameMode.handleInventoryMouseClick(0, inventoryPearl, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(0, emptyHotbar + 36, 0, ClickType.PICKUP, mc.player);
        KeyPresser.sequence(
                () -> {
                    KeyPresser.selectHotbar(emptyHotbar);
                    KeyPresser.press(mc.options.keyUse);
                },
                () -> KeyPresser.selectHotbar(prevSlot),
                () -> {
                    mc.gameMode.handleInventoryMouseClick(0, emptyHotbar + 36, 0, ClickType.PICKUP, mc.player);
                    mc.gameMode.handleInventoryMouseClick(0, inventoryPearl, 0, ClickType.PICKUP, mc.player);
                });
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventSync e) {
            if (pearl.isEnabled()) {
                if (mc.options.keyPickItem.isDown()) {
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
                        free.minced.primary.IHolder.sendPacket(new ServerboundSetCarriedItemPacket(epSlot1));
                        IHolder.sendSequencedPacket(id -> free.minced.compat.Compat.useItemPacket(InteractionHand.MAIN_HAND, id, mc.player.getYRot(), mc.player.getXRot()));
                        free.minced.primary.IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));
                    }
                } else {
                    int bestEmptySlotH = InventoryHandler.findBestEmpySlot(true);
                    int epSlot = InventoryHandler.findItemInInventory(Items.ENDER_PEARL).slot();
                    if (epSlot != -1) {
                        mc.gameMode.handleInventoryMouseClick(0, epSlot, 0, ClickType.PICKUP, mc.player);
                        mc.gameMode.handleInventoryMouseClick(0, bestEmptySlotH + 36, 0, ClickType.PICKUP, mc.player);

                        free.minced.primary.IHolder.sendPacket(new ServerboundSetCarriedItemPacket(bestEmptySlotH));

                        IHolder.sendSequencedPacket(id -> free.minced.compat.Compat.useItemPacket(InteractionHand.MAIN_HAND, id, mc.player.getYRot(), mc.player.getXRot()));

                        // back to the slot you're holding (epSlot1 is always -1 here, which the server rejects)
                        free.minced.primary.IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));

                        mc.gameMode.handleInventoryMouseClick(0, bestEmptySlotH + 36, 0, ClickType.PICKUP, mc.player);
                        mc.gameMode.handleInventoryMouseClick(0, epSlot, 0, ClickType.PICKUP, mc.player);

                    }
                }
            }
        }),

        None((EventSync e) -> {});

        private final Consumer<EventSync> r;

        Action(Consumer<EventSync> r) {
            this.r = r;
        }

        public void doAction(EventSync e) {
            r.accept(e);
        }
    }

}
