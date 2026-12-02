package free.minced.modules.impl.misc;

// no elytra (or fireworks to fly with) on 1.8.9
//? if >=1.12 {
import free.minced.compat.FallDistance;

import free.minced.compat.Compat;


import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ElytraItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import free.minced.compat.SlotActionType;
import net.minecraft.util.Hand;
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
            if (mc.currentScreen == null) {
                if (e.getButtonOrKey() == ElytraUtilsBind.getKey()) {
                    swapChest(false);
                }

                if (e.getButtonOrKey() == ElytraFireworkBind.getKey() && mc.player.isFallFlying()) {
                    useFireWork();
                }
            }
        }
        if (event instanceof PacketEvent.SendPost e) {
            if(e.getPacket() instanceof ClientCommandC2SPacket command
                    && command.getMode() == ClientCommandC2SPacket.Mode.START_FALL_FLYING
                    && silentStart.isEnabled()) {
                // 1.12 doesn't start gliding on the client, the server does a tick later: don't wait for it
                useFireWork(true);
            }
        }
    }
    public static void clickSlot(int id) {
        if (id == -1 || mc.interactionManager == null || mc.player == null) return;
        mc.interactionManager.clickSlot(mc.player.openScreenHandler.syncId, id, 0, SlotActionType.PICKUP, mc.player);
    }

    private void swapChest(boolean disable) {
        SearchInvResult result = InventoryHandler.findItemInInventory(Items.ELYTRA);


        if (mc.player.getInventory().getStack(38).getItem() == Items.ELYTRA) {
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
                    // ask the server to start the glide, as the game does when you jump (the firework follows in SendPost)
                    else if (canStartGliding()) IHolder.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
                }
        } else {
            ChatHandler.display("You don't have an elytra!");
            return;
        }
    }
    /**
     * What the server checks before it starts a glide (1.12's ClientPlayerEntity sends START_FALL_FLYING on the same
     * conditions): falling, not already gliding or flying, not in water, a usable elytra worn.
     */
    private static boolean canStartGliding() {
        if (mc.player.onGround || mc.player.velocityY >= 0.0 || mc.player.isFallFlying() || mc.player.abilities.flying
                || mc.player.isTouchingWater()) return false;
        ItemStack chest = mc.player.getStack(EquipmentSlot.CHEST);
        return chest.getItem() == Items.ELYTRA && ElytraItem.method_11370(chest); // method_11370 = isUsable
    }

    public static int getChestPlateSlot() {
        Item[] items = {Items.DIAMOND_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.LEATHER_CHESTPLATE};
        for (Item item : items) {
            SearchInvResult slot = InventoryHandler.findItemInInventory(item);
            if (slot.found()) {
                return slot.slot();
            }
        }
        return -1;
    }

    public void useFireWork() {
        useFireWork(false);
    }

    /** @param starting the glide was just asked for (the server hasn't confirmed it yet, so don't check for it) */
    public void useFireWork(boolean starting) {
        if (mc.player == null) return;

        if (mc.player.getMainHandStack().getItem() == Items.FIREWORKS || mc.player.getOffHandStack().getItem() == Items.FIREWORKS) return;

        int fireworkSlotI = InventoryHandler.findItem(Items.FIREWORKS, false);
        int fireworkSlotH = InventoryHandler.findItem(Items.FIREWORKS, true);

        if (fireworkSlotI == -1 && fireworkSlotH == -1) {
            ChatHandler.display("You've got no fireworks!");
            return;
        }

        if (starting ? mc.player.onGround || mc.player.getStack(EquipmentSlot.CHEST).getItem() != Items.ELYTRA : !mc.player.isFallFlying()) return;

        // "FireWork Slot": 0 = pick a free hotbar slot, 1-9 = use that hotbar slot (the setting was never read)
        int chosenSlot = slotFirework.getValue().intValue();
        int bestEmptySlotH = chosenSlot >= 1 && chosenSlot <= 9 ? chosenSlot - 1 : InventoryHandler.findBestEmpySlot(true);

        if (keyPresses.isEnabled() && KeyPresser.canPress()) {
            useFireWorkWithKeys(fireworkSlotH, fireworkSlotI, bestEmptySlotH);
            return;
        }

        if (fireworkSlotH == -1) {
            if (take.isEnabled()) {
                mc.interactionManager.clickSlot(0, fireworkSlotI, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(0, bestEmptySlotH + 36, 0, SlotActionType.PICKUP, mc.player);

                IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(bestEmptySlotH));

                IHolder.sendPacket(Compat.useItemPacket(Hand.MAIN_HAND, 0, mc.player.getYaw(), mc.player.getPitch()));
                if (mode.is("Packet")) {
                    IHolder.sendPacket(new HandSwingC2SPacket(Hand.MAIN_HAND));
                }

                IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));

                mc.interactionManager.clickSlot(0, bestEmptySlotH + 36, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(0, fireworkSlotI, 0, SlotActionType.PICKUP, mc.player);
            }
        } else {
            IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(fireworkSlotH));

            IHolder.sendPacket(Compat.useItemPacket(Hand.MAIN_HAND, 0, mc.player.getYaw(), mc.player.getPitch()));
            if (mode.is("Packet")) {
                IHolder.sendPacket(new HandSwingC2SPacket(Hand.MAIN_HAND));
            }

            IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));

        }

    }

    /** Firework's hotbar key + use, then the old slot's key. From the main inventory it's moved to the hotbar and back. */
    private void useFireWorkWithKeys(int hotbarFirework, int inventoryFirework, int emptyHotbar) {
        int prevSlot = Compat.selectedSlot(mc.player.getInventory());
        if (hotbarFirework != -1) {
            KeyPresser.sequence(
                    () -> {
                        KeyPresser.selectHotbar(hotbarFirework);
                        KeyPresser.press(mc.options.useKey);
                    },
                    () -> KeyPresser.selectHotbar(prevSlot));
            return;
        }
        if (!take.isEnabled() || inventoryFirework == -1 || emptyHotbar == -1) return;
        mc.interactionManager.clickSlot(0, inventoryFirework, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(0, emptyHotbar + 36, 0, SlotActionType.PICKUP, mc.player);
        KeyPresser.sequence(
                () -> {
                    KeyPresser.selectHotbar(emptyHotbar);
                    KeyPresser.press(mc.options.useKey);
                },
                () -> KeyPresser.selectHotbar(prevSlot),
                () -> {
                    mc.interactionManager.clickSlot(0, emptyHotbar + 36, 0, SlotActionType.PICKUP, mc.player);
                    mc.interactionManager.clickSlot(0, inventoryFirework, 0, SlotActionType.PICKUP, mc.player);
                });
    }

    /**
     * Holds jump for exactly one player tick. Pressing jump while falling with an elytra makes the
     * game itself start gliding (and send the start-flying packet).
     */
    private void tapJump() {
        if (mc.options.jumpKey.isPressed()) return; // already held: the press has to be a new one
        KeyPresser.sequence(
                () -> mc.options.jumpKey.setPressed(true),
                () -> {
                },
                () -> mc.options.jumpKey.setPressed(KeyPresser.isPhysicallyHeld(mc.options.jumpKey)));
    }


}
//?}
