package free.minced.mixin;

import free.minced.events.impl.input.EventClickSlot;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.KeyPresser;
import free.minced.systems.rotations.Rotations;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventBreakBlock;
import free.minced.modules.impl.misc.NoInteract;

import net.minecraft.world.GameMode;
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

@Mixin(ClientPlayerInteractionManager.class)
public class MixinClientPlayerInteractionManager {

    @Shadow
    private int blockBreakingCooldown;
    @Shadow private GameMode gameMode;

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void interactBlock(ClientPlayerEntity player, Hand hand, BlockHitResult hitResult, CallbackInfoReturnable<ActionResult> cir) {
        Block bs = null;
        if (mc.world != null) {
            bs = mc.world.getBlockState(hitResult.getBlockPos()).getBlock();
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
            cir.setReturnValue(ActionResult.PASS);
        }
    }

    /** TargetHUD: remember who was hit. */
    @Inject(method = "attackEntity", at = @At("RETURN"))
    private void afterAttackEntity(PlayerEntity player, net.minecraft.entity.Entity target, CallbackInfo ci) {
        free.minced.modules.impl.display.hud.impl.TargetHUD.onAttack(target);
    }

    @Inject(method = "breakBlock", at = @At("HEAD"), cancellable = true)
    public void breakBlockHook(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        EventBreakBlock event = new EventBreakBlock(pos);
        EventCollects.call(event);
        if (event.isCancel())
            cir.setReturnValue(false);
    }

    // Since 1.21.2 the use-item packet carries the rotation itself; method_41929 is interactItem's packet lambda
    @ModifyArgs(method = "method_41929", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/packet/c2s/play/PlayerInteractItemC2SPacket;<init>(Lnet/minecraft/util/Hand;IFF)V"))
    private void onInteractItem(Args args) {
        float[] keyRotation = KeyPresser.takeUseRotation();
        if (keyRotation != null) {
            args.set(2, keyRotation[0]);
            args.set(3, keyRotation[1]);
            return;
        }
        Rotations.RotationRequest request = Rotations.rotationQueue.peek();
        if (request != null) {
            args.set(2, (float) request.getYaw());
            args.set(3, (float) request.getPitch());
        }
    }

    @Inject(method = "interactItem", at = @At(value = "RETURN", ordinal = 1), cancellable = true)
    private void onInteractItem(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (mc.player == null || mc.world == null) return;
        AttackAura attackAura = Minced.getInstance().getModuleHandler().get(AttackAura.class);
        if (AttackAura.target != null && attackAura.isEnabled() && attackAura.elytraOverride.isEnabled() && mc.player.isGliding()) {
            cir.setReturnValue(ActionResult.PASS);
        }
    }



    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    public void clickSlotHook(int syncId, int slotId, int button, SlotActionType actionType, PlayerEntity player, CallbackInfo ci) {
        if (mc.player == null || mc.world == null) return;
        EventClickSlot event = new EventClickSlot(actionType, slotId, button, syncId);
        EventCollects.call(event);
        if (event.isCancel()) {
            ci.cancel();
        }
    }

}
