package free.minced.modules.impl.combat;

import free.minced.compat.Compat;

import free.minced.events.Event;
import free.minced.events.impl.input.binds.InputEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.game.PlayerHandler;
import free.minced.systems.setting.impl.BindSetting;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

@ModuleDescriptor(name = "AutoSwap", category = ModuleCategory.COMBAT)
public class AutoSwap extends Module {
    private final ModeSetting swapMode = new ModeSetting("Swap Mode", this, "Keys", "Keys", "Window", "ViaVersion 1.17+", "Pick");

    private final BindSetting bindSetting = new BindSetting("Key for swap", this, 0);
    private final BooleanSetting takeIfEmpty = new BooleanSetting("Take If Empty", this, false);

    public final ModeSetting firstItem = new ModeSetting("First item", this, "Firework Star", "Firework Star",
            "Totem of Undying", "Head", "Golden Apple", "Shield");

    public final ModeSetting secondItem = new ModeSetting("Second item", this, "Firework Star", "Firework Star",
            "Totem of Undying", "Head", "Golden Apple", "Shield");

    @Override
    public void onEvent(Event event) {
        if (event instanceof InputEvent inputEvent) {
            if (inputEvent.getButtonOrKey() == bindSetting.getKey()) {
                if (firstItem.getCurrentMode().equals(secondItem.getCurrentMode())) {
                    ChatHandler.display("Один и тот же предмет нельзя свапать =)");
                    return;
                }

                Item item = mc.player.getOffhandItem().getItem();

                if (item == getItem(firstItem.getCurrentMode())) {
                    swapItem(getItem(secondItem.getCurrentMode()));
                } else if (item == getItem(secondItem.getCurrentMode())) {
                    swapItem(getItem(firstItem.getCurrentMode()));
                } else {
                    if (takeIfEmpty.isEnabled()) {
                        swapItem(getItem(firstItem.getCurrentMode()));
                    }
                }
            }
        }
    }

    private Item getItem(String itemName) {
        return switch (itemName) {
            case "Firework Star" -> Items.FIREWORK_STAR;
            case "Totem of Undying" -> Items.TOTEM_OF_UNDYING;
            case "Head" -> Items.PLAYER_HEAD;
            case "Golden Apple" -> Items.GOLDEN_APPLE;
            case "Shield" -> Items.SHIELD;
            default -> Items.AIR;
        };
    }
    private void swapItem(Item item) {
        int itemSlot = PlayerHandler.findItemSlot(item);

        if (itemSlot == -1) {
            return;
        }

        if (mc.player.getOffhandItem().getItem() != item) {
            swapItem(itemSlot);
        }
    }
    public static int findNearestCurrentItem() {
        int i = Compat.selectedSlot(mc.player.getInventory());
        if (i == 8) return 7;
        if (i == 0) return 1;
        return i - 1;
    }
    public void swapItem(int slot) {
        if (swapMode.is("Keys")) {
            swapWithKeys(slot);
            return;
        }
        if (swapMode.is("Window")) {
            AutoTotem.windowSwapToOffhand(slot);
        }
        if (swapMode.is("ViaVersion 1.17+")) {
            mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, 40, ClickType.SWAP, mc.player);
            IHolder.sendPacket(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
        }
        if (swapMode.is("Pick")) {
            int nearestSlot = findNearestCurrentItem();

            int prevCurrentItem = Compat.selectedSlot(mc.player.getInventory());

            mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, nearestSlot, ClickType.SWAP, mc.player);

            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(nearestSlot));
            IHolder.sendPacket(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(prevCurrentItem));

        }
    }

    /** Hotbar key for the item's slot + the swap-hands key, then the old slot's key. */
    private void swapWithKeys(int slot) {
        if (slot < 0 || !KeyPresser.canPress() || KeyPresser.isBusy()) return;
        int prevSlot = Compat.selectedSlot(mc.player.getInventory());
        int hotbarSlot;
        if (slot >= 36 && slot <= 44) {
            hotbarSlot = slot - 36;
        } else {
            // in the main inventory: a swap click moves it to the hotbar, like pressing that number over it
            hotbarSlot = findNearestCurrentItem();
            mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, hotbarSlot, ClickType.SWAP, mc.player);
        }
        // F goes one tick after the hotbar key: the game sends the swap at once but tells the server
        // about the new slot only at the start of the next tick, so the same tick would swap the old slot
        KeyPresser.sequence(
                () -> KeyPresser.selectHotbar(hotbarSlot),
                () -> KeyPresser.press(mc.options.keySwapOffhand),
                () -> KeyPresser.selectHotbar(prevSlot));
    }


}
