package free.minced.modules.impl.misc;

import free.minced.events.Event;
import free.minced.events.impl.input.EventFinishEat;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@ModuleDescriptor(name = "ItemTimer", category = ModuleCategory.MISC)
public class ItemTimer extends Module {
    private final NumberSetting gappleCool = new NumberSetting("Cooldown", this, 100, 1, 200, 1);

    @Override
    public void onEvent(Event e) {
        if (e instanceof EventFinishEat event) {
            Item item = event.getItem();

            if (item == Items.GOLDEN_APPLE) {
                mc.player.getCooldowns().addCooldown(new ItemStack(Items.GOLDEN_APPLE), (int) gappleCool.getValue().floatValue());
            }
        }
        if (e instanceof UpdatePlayerEvent event) {
            Item[] items = {Items.GOLDEN_APPLE};
            for (Item item : items) {
                if (mc.player.getCooldowns().isOnCooldown(mc.player.getUseItem()) && mc.player.getUseItem().getItem() == item) {
                    mc.options.keyUse.setDown(false);
                } else if (mc.options.keyUse.isDown() && !(mc.screen instanceof InventoryScreen)) {
                    mc.options.keyUse.setDown(true);
                }
            }

        }
        if (e instanceof PacketEvent.Send event) {
            if (event.getPacket() instanceof ServerboundUseItemPacket packet) {
                boolean isGappleInHands = mc.player.getMainHandItem().getItem() == Items.GOLDEN_APPLE || mc.player.getOffhandItem().getItem() == Items.GOLDEN_APPLE;
                if (mc.options.keyUse.isDown() && isGappleInHands && (mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem()) || mc.player.getCooldowns().isOnCooldown(mc.player.getOffhandItem())) && !(mc.screen instanceof InventoryScreen)) {
                    event.setCancel(true);
                }
            }
        }
    }
}
