package free.minced.mixin;

import free.minced.compat.SlotActionType;
import free.minced.events.EventCollects;
import free.minced.events.impl.input.EventClickSlot;
import free.minced.events.impl.mobility.EventBreakBlock;
import free.minced.primary.IHolder;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.12 {
import net.minecraft.util.ItemAction;
//?} else
/*import net.minecraft.util.math.Direction;*/

/** EventBreakBlock (a block about to be broken) and EventClickSlot (an inventory click), both cancellable. */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinClientPlayerInteractionManager {

    //? if >=1.12 {
    @Inject(method = "method_12233", at = @At("HEAD"), cancellable = true)
    private void keyz$breakBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*@Inject(method = "breakBlock", at = @At("HEAD"), cancellable = true)
    private void keyz$breakBlock(BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
    *///?}
        EventBreakBlock event = new EventBreakBlock(pos);
        EventCollects.call(event);
        if (event.isCancel()) cir.setReturnValue(false);
    }

    //? if >=1.12 {
    @Inject(method = "method_1224", at = @At("HEAD"), cancellable = true)
    private void keyz$clickSlot(int syncId, int slotId, int button, ItemAction action, PlayerEntity player, CallbackInfoReturnable<ItemStack> cir) {
        SlotActionType type = SlotActionType.values()[action.ordinal()];
    //?} else {
    /*@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void keyz$clickSlot(int syncId, int slotId, int button, int action, PlayerEntity player, CallbackInfoReturnable<ItemStack> cir) {
        SlotActionType type = SlotActionType.values()[Math.max(0, Math.min(action, SlotActionType.values().length - 1))];
    *///?}
        if (IHolder.fullNullCheck()) return;
        EventClickSlot event = new EventClickSlot(type, slotId, button, syncId);
        EventCollects.call(event);
        if (event.isCancel()) {
            //? if >=1.12 {
            cir.setReturnValue(ItemStack.EMPTY);
            //?} else
            /*cir.setReturnValue(null);*/
        }
    }
}
