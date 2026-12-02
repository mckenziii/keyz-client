package free.minced.mixin;

import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventPlayerTravel;
import free.minced.modules.impl.combat.Reach;
import free.minced.modules.impl.movement.AutoSprint;
import free.minced.primary.IHolder;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, priority = 900)
public class MixinPlayerEntity {

    // Keep Sprint: skip the two things a knockback hit does to the attacker in 1.21.11 (slow to 60% and stop
    // sprinting). The old hook ran after every attack and sped you up by 1/0.6 even on hits that hadn't slowed you.
    //? if >=1.21.11 {
    @Redirect(method = "causeExtraKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    //?} else
    /*@Redirect(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))*/
    private void keepSprintVelocity(Player player, Vec3 velocity) {
        if (player == IHolder.mc.player && keepSprint()) return;
        player.setDeltaMovement(velocity);
    }

    //? if >=1.21.11 {
    @Redirect(method = "causeExtraKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V"))
    //?} else
    /*@Redirect(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V"))*/
    private void keepSprintState(Player player, boolean sprinting) {
        if (player == IHolder.mc.player && keepSprint()) return;
        player.setSprinting(sprinting);
    }

    private static boolean keepSprint() {
        AutoSprint autoSprint = Minced.getInstance().getModuleHandler().get(AutoSprint.class);
        return autoSprint.isEnabled() && autoSprint.keepSprint.isEnabled();
    }

    // Reach is attribute-based since 1.20.5: these two methods replace the old getReachDistance() (before, see MixinClientPlayerInteractionManager / MixinGameRenderer)
    //? if >=1.20.5 {
    @Inject(method = "blockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void reachBlocks(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != IHolder.mc.player) return;
        Reach reach = Minced.getInstance().getModuleHandler().get(Reach.class);
        if (reach.isEnabled() && reach.getBlocks()) cir.setReturnValue((double) reach.getRange());
    }

    @Inject(method = "entityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void reachEntities(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != IHolder.mc.player) return;
        Reach reach = Minced.getInstance().getModuleHandler().get(Reach.class);
        if (reach.isEnabled() && reach.getPlayers()) cir.setReturnValue((double) reach.getRange());
    }
    //?}

    // Only your own player: in singleplayer this also ran for the server's copy of you, on the server thread,
    // so movement modules applied their effect twice.
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void onTravelhookPre(Vec3 movementInput, CallbackInfo ci) {
        if (IHolder.mc.player == null || (Object) this != IHolder.mc.player)
            return;

        final EventPlayerTravel event = new EventPlayerTravel(movementInput, true);
        EventCollects.call(event);
        if (event.isCancel()) {
            IHolder.mc.player.move(MoverType.SELF, IHolder.mc.player.getDeltaMovement());
            ci.cancel();
        }
    }


    @Inject(method = "travel", at = @At("RETURN"), cancellable = true)
    private void onTravelhookPost(Vec3 movementInput, CallbackInfo ci) {
        if (IHolder.mc.player == null || (Object) this != IHolder.mc.player)
            return;
        final EventPlayerTravel event = new EventPlayerTravel(movementInput, false);
        EventCollects.call(event);
        if (event.isCancel()) {
            IHolder.mc.player.move(MoverType.SELF, IHolder.mc.player.getDeltaMovement());
            ci.cancel();
        }
    }
}
