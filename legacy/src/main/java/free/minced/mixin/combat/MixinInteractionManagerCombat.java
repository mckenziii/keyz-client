package free.minced.mixin.combat;

import free.minced.modules.impl.combat.Reach;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.12 {
import free.minced.modules.impl.combat.AttackAura;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
//?}

/** Reach ("Blocks") and AttackAura's Elytra Override, in the client's interaction manager. */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class MixinInteractionManagerCombat {

    // the pick range for blocks (and how far the crosshair looks for entities): 4.5, 5 in creative
    @Inject(method = "getReachDistance", at = @At("RETURN"), cancellable = true)
    private void keyz$blockReach(CallbackInfoReturnable<Float> cir) {
        Reach reach = Reach.active();
        if (reach != null && reach.getBlocks()) cir.setReturnValue(reach.getRange());
    }

    // Elytra Override: using an item (a firework) while gliding at a target reports PASS (elytra are 1.9+)
    //? if >=1.12 {
    @Inject(method = "method_12234", at = @At("RETURN"), cancellable = true)
    private void keyz$elytraOverride(PlayerEntity player, World world, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (AttackAura.elytraUseOverride()) cir.setReturnValue(ActionResult.PASS);
    }
    //?}
}
