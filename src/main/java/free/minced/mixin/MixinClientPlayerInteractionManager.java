package free.minced.mixin;

import free.minced.events.impl.input.EventClickSlot;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.KeyPresser;
import free.minced.systems.rotations.Rotations;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.BlockHitResult;
import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventBreakBlock;
import free.minced.modules.impl.misc.NoInteract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import static free.minced.primary.IHolder.mc;

@Mixin(MultiPlayerGameMode.class)
public class MixinClientPlayerInteractionManager {

    @Shadow
    private int destroyDelay;
    @Shadow private GameType localPlayerMode;

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void interactBlock(LocalPlayer player, InteractionHand hand, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        Block bs = null;
        if (mc.level != null) {
            bs = mc.level.getBlockState(hitResult.getBlockPos()).getBlock();
        }
        if (Minced.getInstance().getModuleHandler().get(NoInteract.class).isEnabled() && (
                bs == Blocks.CHEST ||
                        bs == Blocks.TRAPPED_CHEST ||
                        bs == Blocks.FURNACE ||
                        bs == Blocks.ANVIL ||
                        bs == Blocks.CRAFTING_TABLE ||
                        bs == Blocks.HOPPER ||
                        bs == Blocks.JUKEBOX ||
                        bs == Blocks.NOTE_BLOCK ||
                        bs == Blocks.ENDER_CHEST ||
                        bs == Blocks.DISPENSER ||
                        bs == Blocks.DROPPER ||
                        bs instanceof ShulkerBoxBlock ||
                        bs instanceof FenceBlock ||
                        bs instanceof FenceGateBlock)) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    /** TargetHUD: remember who was hit. */
    @Inject(method = "attack", at = @At("RETURN"))
    private void afterAttackEntity(Player player, net.minecraft.world.entity.Entity target, CallbackInfo ci) {
        free.minced.modules.impl.display.hud.impl.TargetHUD.onAttack(target);
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    public void breakBlockHook(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        EventBreakBlock event = new EventBreakBlock(pos);
        EventCollects.call(event);
        if (event.isCancel())
            cir.setReturnValue(false);
    }

    // From 1.21 the use-item packet carries the rotation itself (method_41929 is useItem's packet lambda); before,
    // useItem sends the rotation in a move packet just ahead of it
    // (26.x isn't obfuscated, so there the lambda has its plain compiled name)
    //? if >=26.1 {
    /*@ModifyArgs(method = "lambda$useItem$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundUseItemPacket;<init>(Lnet/minecraft/world/InteractionHand;IFF)V"))
    *///?} else if >=1.21 {
    @ModifyArgs(method = "method_41929", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundUseItemPacket;<init>(Lnet/minecraft/world/InteractionHand;IFF)V"))
    //?} else
    /*@ModifyArgs(method = "useItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket$PosRot;<init>(DDDFFZ)V"))*/
    private void onInteractItem(Args args) {
        //? if >=1.21 {
        int yaw = 2;
        //?} else
        /*int yaw = 3;*/
        float[] keyRotation = KeyPresser.takeUseRotation();
        if (keyRotation != null) {
            args.set(yaw, keyRotation[0]);
            args.set(yaw + 1, keyRotation[1]);
            return;
        }
        Rotations.RotationRequest request = Rotations.rotationQueue.peek();
        if (request != null) {
            args.set(yaw, (float) request.getYaw());
            args.set(yaw + 1, (float) request.getPitch());
        }
    }

    @Inject(method = "useItem", at = @At(value = "RETURN", ordinal = 1), cancellable = true)
    private void onInteractItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (mc.player == null || mc.level == null) return;
        AttackAura attackAura = Minced.getInstance().getModuleHandler().get(AttackAura.class);
        if (AttackAura.target != null && attackAura.isEnabled() && attackAura.elytraOverride.isEnabled() && mc.player.isFallFlying()) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }



    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    public void clickSlotHook(int syncId, int slotId, int button, ClickType actionType, Player player, CallbackInfo ci) {
        if (mc.player == null || mc.level == null) return;
        EventClickSlot event = new EventClickSlot(actionType, slotId, button, syncId);
        EventCollects.call(event);
        if (event.isCancel()) {
            ci.cancel();
        }
    }

    // Reach before 1.20.5: blocks (and the entity search) use the game mode's pick range
    //? if <1.20.5 {
    /*@Inject(method = "getPickRange", at = @At("RETURN"), cancellable = true)
    private void reachPickRange(CallbackInfoReturnable<Float> cir) {
        free.minced.modules.impl.combat.Reach reach = Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.combat.Reach.class);
        if (reach.isEnabled() && reach.getBlocks()) cir.setReturnValue(reach.getRange());
    }
    *///?}
}
