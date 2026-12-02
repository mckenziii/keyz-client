package free.minced.modules.impl.misc;

import free.minced.compat.FallDistance;

import free.minced.compat.Compat;


import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import free.minced.events.Event;
import free.minced.events.impl.input.binds.InputEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.InventoryHandler;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.game.SearchInvResult;
import free.minced.systems.setting.impl.BindSetting;

import static free.minced.primary.game.InventoryHandler.switchTo;
import static free.minced.primary.other.KeyHandler.isKeyPressed;

@ModuleDescriptor(name = "ElytraUtils", category = ModuleCategory.MISC)

public class ElytraUtils extends Module {
    private final BindSetting ElytraUtilsBind = new BindSetting("Elytra Swap Bind", this, -1);
    private final BindSetting ElytraFireworkBind = new BindSetting("Elytra FireWork Bind", this, -1);
    public final BooleanSetting take = new BooleanSetting("Take From Inv", this, false);
    public final NumberSetting slotFirework = new NumberSetting("FireWork Slot", this, 0, 0, 9, 1, () -> !take.isEnabled());

    public final BooleanSetting silentStart = new BooleanSetting("Silent Start", this, false);

    public final ModeSetting mode = new ModeSetting("Swing Mode",  this, "Packet",  "Packet", "None");

    public final BooleanSetting keyPresses = new BooleanSetting("Key Presses", this, true);

    @Override
    public void onEvent(Event event) {
        if (event instanceof InputEvent e) {
            if (mc.screen == null) {
                if (e.getButtonOrKey() == ElytraUtilsBind.getKey()) {
                    swapChest(false);
                }

                if (e.getButtonOrKey() == ElytraFireworkBind.getKey() && mc.player.isFallFlying()) {
                    useFireWork();
                }
            }
        }
        if (event instanceof PacketEvent.SendPost e) {
            if(e.getPacket() instanceof ServerboundPlayerCommandPacket command
                    && command.getAction() == ServerboundPlayerCommandPacket.Action.START_FALL_FLYING
                    && silentStart.isEnabled()) {
                useFireWork();
            }
        }
    }
    public static void clickSlot(int id) {
        if (id == -1 || mc.gameMode == null || mc.player == null) return;
        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, id, 0, ClickType.PICKUP, mc.player);
    }

    private void swapChest(boolean disable) {
        SearchInvResult result = InventoryHandler.findItemInInventory(Items.ELYTRA);


        if (mc.player.getInventory().getItem(38).getItem() == Items.ELYTRA) {
            int slot = getChestPlateSlot();
            if (slot != -1) {
                clickSlot(slot);
                clickSlot(6);
                clickSlot(slot);
            } else {
                ChatHandler.display("You don't have a chestplate!");
                return;
            }
        } else if (result.found()) {
                clickSlot(result.slot());
                clickSlot(6);
                clickSlot(result.slot());
                if(silentStart.isEnabled() && FallDistance.of(mc.player) > 0) {
                    if (keyPresses.isEnabled() && KeyPresser.canPress()) tapJump();
                    // start the glide on our side too (as the game does), so the firework check sees you gliding
                    else if (mc.player.tryToStartFallFlying()) IHolder.sendPacket(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                }
        } else {
            ChatHandler.display("You don't have an elytra!");
            return;
        }
    }
    public static int getChestPlateSlot() {
        Item[] items = {Items.NETHERITE_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.LEATHER_CHESTPLATE};
        for (Item item : items) {
            SearchInvResult slot = InventoryHandler.findItemInInventory(item);
            if (slot.found()) {
                return slot.slot();
            }
        }
        return -1;
    }

    public void useFireWork() {
        if (mc.player.getMainHandItem().getItem() == Items.FIREWORK_ROCKET || mc.player.getOffhandItem().getItem() == Items.FIREWORK_ROCKET) return;

        if (mc.player == null) return;

        int fireworkSlotI = InventoryHandler.findItem(Items.FIREWORK_ROCKET, false);
        int fireworkSlotH = InventoryHandler.findItem(Items.FIREWORK_ROCKET, true);

        if (fireworkSlotI == -1 && fireworkSlotH == -1) {
            ChatHandler.display("You've got no fireworks!");
            return;
        }

        if (!mc.player.isFallFlying()) return;

        // "FireWork Slot": 0 = pick a free hotbar slot, 1-9 = use that hotbar slot (the setting was never read)
        int chosenSlot = slotFirework.getValue().intValue();
        int bestEmptySlotH = chosenSlot >= 1 && chosenSlot <= 9 ? chosenSlot - 1 : InventoryHandler.findBestEmpySlot(true);

        if (keyPresses.isEnabled() && KeyPresser.canPress()) {
            useFireWorkWithKeys(fireworkSlotH, fireworkSlotI, bestEmptySlotH);
            return;
        }

        if (fireworkSlotH == -1) {
            if (take.isEnabled()) {
                mc.gameMode.handleInventoryMouseClick(0, fireworkSlotI, 0, ClickType.PICKUP, mc.player);
                mc.gameMode.handleInventoryMouseClick(0, bestEmptySlotH + 36, 0, ClickType.PICKUP, mc.player);

                IHolder.sendPacket(new ServerboundSetCarriedItemPacket(bestEmptySlotH));

                IHolder.sendSequencedPacket(id -> free.minced.compat.Compat.useItemPacket(InteractionHand.MAIN_HAND, id, mc.player.getYRot(), mc.player.getXRot()));
                if (mode.is("Packet")) {
                    IHolder.sendPacket(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
                }

                IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));

                mc.gameMode.handleInventoryMouseClick(0, bestEmptySlotH + 36, 0, ClickType.PICKUP, mc.player);
                mc.gameMode.handleInventoryMouseClick(0, fireworkSlotI, 0, ClickType.PICKUP, mc.player);
            }
        } else {
            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(fireworkSlotH));

            IHolder.sendSequencedPacket(id -> free.minced.compat.Compat.useItemPacket(InteractionHand.MAIN_HAND, id, mc.player.getYRot(), mc.player.getXRot()));
            if (mode.is("Packet")) {
                IHolder.sendPacket(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
            }

            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));

        }

    }

    /** Firework's hotbar key + use, then the old slot's key. From the main inventory it's moved to the hotbar and back. */
    private void useFireWorkWithKeys(int hotbarFirework, int inventoryFirework, int emptyHotbar) {
        int prevSlot = Compat.selectedSlot(mc.player.getInventory());
        if (hotbarFirework != -1) {
            KeyPresser.sequence(
                    () -> {
                        KeyPresser.selectHotbar(hotbarFirework);
                        KeyPresser.press(mc.options.keyUse);
                    },
                    () -> KeyPresser.selectHotbar(prevSlot));
            return;
        }
        if (!take.isEnabled() || inventoryFirework == -1 || emptyHotbar == -1) return;
        mc.gameMode.handleInventoryMouseClick(0, inventoryFirework, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(0, emptyHotbar + 36, 0, ClickType.PICKUP, mc.player);
        KeyPresser.sequence(
                () -> {
                    KeyPresser.selectHotbar(emptyHotbar);
                    KeyPresser.press(mc.options.keyUse);
                },
                () -> KeyPresser.selectHotbar(prevSlot),
                () -> {
                    mc.gameMode.handleInventoryMouseClick(0, emptyHotbar + 36, 0, ClickType.PICKUP, mc.player);
                    mc.gameMode.handleInventoryMouseClick(0, inventoryFirework, 0, ClickType.PICKUP, mc.player);
                });
    }

    /**
     * Holds jump for exactly one player tick. Pressing jump while falling with an elytra makes the
     * game itself start gliding (and send the start-flying packet).
     */
    private void tapJump() {
        if (mc.options.keyJump.isDown()) return; // already held: the press has to be a new one
        KeyPresser.sequence(
                () -> mc.options.keyJump.setDown(true),
                () -> {
                },
                () -> mc.options.keyJump.setDown(KeyPresser.isPhysicallyHeld(mc.options.keyJump)));
    }


}
