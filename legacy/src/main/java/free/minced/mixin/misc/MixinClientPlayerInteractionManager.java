package free.minced.mixin.misc;

import free.minced.modules.impl.display.hud.impl.TargetHUD;
import free.minced.modules.impl.misc.NoInteract;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
//? if >=1.12 {
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
//?} else
/*import net.minecraft.item.ItemStack;*/
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinClientPlayerInteractionManager {
    /** TargetHUD: remember who was hit (your clicks, AutoAttack, AttackAura...). */
    @Inject(method = "attackEntity", at = @At("RETURN"))
    private void keyz$afterAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        TargetHUD.onAttack(target);
    }

    // NoInteract: a right click on one of its blocks does nothing to the block (the game uses your item instead).
    // 1.12's interactBlock is method_13842 (returns PASS to skip); 1.8's is onRightClick (returns false to skip).
    //? if >=1.12 {
    @Inject(method = "method_13842", at = @At("HEAD"), cancellable = true)
    private void keyz$noInteract(ClientPlayerEntity player, ClientWorld world, BlockPos pos, Direction direction, Vec3d vec, Hand hand,
                                 CallbackInfoReturnable<ActionResult> cir) {
        if (skip(pos)) cir.setReturnValue(ActionResult.PASS);
    }
    //?} else {
    /*@Inject(method = "onRightClick", at = @At("HEAD"), cancellable = true)
    private void keyz$noInteract(ClientPlayerEntity player, ClientWorld world, ItemStack stack, BlockPos pos, Direction direction, Vec3d vec,
                                 CallbackInfoReturnable<Boolean> cir) {
        if (skip(pos)) cir.setReturnValue(false);
    }
    *///?}

    private static boolean skip(BlockPos pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return pos != null && mc.world != null && NoInteract.skips(mc.world.getBlockState(pos).getBlock());
    }
}
