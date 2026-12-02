package free.minced.modules.impl.misc;

import free.minced.compat.Compat;

import free.minced.events.Event;
import free.minced.events.impl.input.EventFinishEat;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
//? if >=1.12 {
import net.minecraft.network.packet.c2s.play.SwingHandC2SPacket;
//?} else
/*import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;*/

/**
 * A cooldown on golden apples after you eat one: while it runs, holding right click doesn't eat another.
 * 1.12 shows it with the game's own item cooldown (the grey overlay on the item); 1.8 has no item cooldowns, so
 * the cooldown is counted here.
 */
@ModuleDescriptor(name = "ItemTimer", category = ModuleCategory.MISC)
public class ItemTimer extends Module {
    private final NumberSetting gappleCool = new NumberSetting("Cooldown", this, 100, 1, 200, 1);
    //? if <1.12
    /*private long gappleCooldownUntil;*/

    @Override
    public void onEvent(Event e) {
        if (e instanceof EventFinishEat event) {
            Item item = event.getItem();

            if (item == Items.GOLDEN_APPLE) {
                int ticks = (int) gappleCool.getValue().floatValue();
                //? if >=1.12 {
                mc.player.getItemCooldownManager().method_11384(Items.GOLDEN_APPLE, ticks); // = set(item, ticks)
                //?} else
                /*gappleCooldownUntil = System.currentTimeMillis() + ticks * 50L;*/
            }
        }
        if (e instanceof UpdatePlayerEvent event) {
            Item[] items = {Items.GOLDEN_APPLE};
            ItemStack active = mc.player.getActiveItem();
            for (Item item : items) {
                if (onCooldown(active) && active.getItem() == item) {
                    mc.options.useKey.setPressed(false);
                } else if (mc.options.useKey.isPressed() && !(mc.currentScreen instanceof InventoryScreen)) {
                    mc.options.useKey.setPressed(true);
                }
            }

        }
        if (e instanceof PacketEvent.Send event) {
            if (isUseItemPacket(event.getPacket())) {
                ItemStack main = Compat.mainHand(mc.player), off = Compat.offHand(mc.player);
                boolean isGappleInHands = isGapple(main) || isGapple(off);
                if (mc.options.useKey.isPressed() && isGappleInHands && (onCooldown(main) || onCooldown(off)) && !(mc.currentScreen instanceof InventoryScreen)) {
                    event.setCancel(true);
                }
            }
        }
    }

    /** "Use the held item" (eat, throw, drink), like a right click in the air. */
    private static boolean isUseItemPacket(Object packet) {
        //? if >=1.12 {
        return packet instanceof SwingHandC2SPacket; // 1.12's Legacy Yarn name for the use-item packet
        //?} else
        /*return packet instanceof PlayerInteractBlockC2SPacket && ((PlayerInteractBlockC2SPacket) packet).getDirectionId() == 255;*/
    }

    private static boolean isGapple(ItemStack stack) {
        return !Compat.isEmpty(stack) && stack.getItem() == Items.GOLDEN_APPLE;
    }

    private boolean onCooldown(ItemStack stack) {
        //? if >=1.12 {
        return Compat.onCooldown(mc.player, stack);
        //?} else
        /*return isGapple(stack) && System.currentTimeMillis() < gappleCooldownUntil;*/
    }
}
