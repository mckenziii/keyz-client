package free.minced.compat.inject;

import free.minced.compat.SlotActionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
//? if >=1.12 {
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemAction;
//?}

/** Modern Minecraft's ClientPlayerInteractionManager methods on old Minecraft (see {@link IEntity}). */
public interface IInteractionManager {
    default ClientPlayerInteractionManager keyz$manager() {
        return (ClientPlayerInteractionManager) (Object) this;
    }

    /** An inventory click, like a player's. */
    default ItemStack clickSlot(int syncId, int slotId, int button, SlotActionType action, PlayerEntity player) {
        //? if >=1.12 {
        return keyz$manager().method_1224(syncId, slotId, button, ItemAction.values()[action.ordinal()], player);
        //?} else
        /*return keyz$manager().clickSlot(syncId, slotId, button, action.ordinal(), player);*/
    }

    //? if >=1.12 {
    /** Right-clicks a block face, like a player's use key. */
    default ActionResult interactBlock(ClientPlayerEntity player, Hand hand, BlockHitResult hit) {
        return keyz$manager().method_13842(player, MinecraftClient.getInstance().world, hit.getBlockPos(), hit.direction, hit.pos, hand);
    }

    /** Uses the item in a hand (eating, throwing, drawing a bow). */
    default ActionResult interactItem(PlayerEntity player, Hand hand) {
        return keyz$manager().method_12234(player, player.world, hand);
    }
    //?} else {
    /*default boolean interactBlock(ClientPlayerEntity player, BlockHitResult hit) {
        return keyz$manager().onRightClick(player, MinecraftClient.getInstance().world, player.getMainHandStack(), hit.getBlockPos(), hit.direction, hit.pos);
    }

    default boolean interactItem(PlayerEntity player) {
        return keyz$manager().interactItem(player, player.world, player.getMainHandStack());
    }
    *///?}
}
