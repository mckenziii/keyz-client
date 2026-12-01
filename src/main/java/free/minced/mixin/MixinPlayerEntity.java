package free.minced.mixin;

import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventPlayerTravel;
import free.minced.modules.impl.combat.Reach;
import free.minced.modules.impl.movement.AutoSprint;
import free.minced.primary.IHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerEntity.class, priority = 900)
public class MixinPlayerEntity {

    // Keep Sprint: skip the two things a knockback hit does to the attacker in 1.21.11 (slow to 60% and stop
    // sprinting). The old hook ran after every attack and sped you up by 1/0.6 even on hits that hadn't slowed you.
    @Redirect(method = "knockbackTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;setVelocity(Lnet/minecraft/util/math/Vec3d;)V"))
    private void keepSprintVelocity(PlayerEntity player, Vec3d velocity) {
        if (player == IHolder.mc.player && keepSprint()) return;
        player.setVelocity(velocity);
    }

    @Redirect(method = "knockbackTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;setSprinting(Z)V"))
    private void keepSprintState(PlayerEntity player, boolean sprinting) {
        if (player == IHolder.mc.player && keepSprint()) return;
        player.setSprinting(sprinting);
    }

    private static boolean keepSprint() {
        AutoSprint autoSprint = Minced.getInstance().getModuleHandler().get(AutoSprint.class);
        return autoSprint.isEnabled() && autoSprint.keepSprint.isEnabled();
    }

    // Reach is attribute-based since 1.20.5: these two methods replace the old getReachDistance()
    @Inject(method = "getBlockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void reachBlocks(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != IHolder.mc.player) return;
        Reach reach = Minced.getInstance().getModuleHandler().get(Reach.class);
        if (reach.isEnabled() && reach.getBlocks()) cir.setReturnValue((double) reach.getRange());
    }

    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void reachEntities(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != IHolder.mc.player) return;
        Reach reach = Minced.getInstance().getModuleHandler().get(Reach.class);
        if (reach.isEnabled() && reach.getPlayers()) cir.setReturnValue((double) reach.getRange());
    }

    // Only your own player: in singleplayer this also ran for the server's copy of you, on the server thread,
    // so movement modules applied their effect twice.
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void onTravelhookPre(Vec3d movementInput, CallbackInfo ci) {
        if (IHolder.mc.player == null || (Object) this != IHolder.mc.player)
            return;

        final EventPlayerTravel event = new EventPlayerTravel(movementInput, true);
        EventCollects.call(event);
        if (event.isCancel()) {
            IHolder.mc.player.move(MovementType.SELF, IHolder.mc.player.getVelocity());
            ci.cancel();
        }
    }


    @Inject(method = "travel", at = @At("RETURN"), cancellable = true)
    private void onTravelhookPost(Vec3d movementInput, CallbackInfo ci) {
        if (IHolder.mc.player == null || (Object) this != IHolder.mc.player)
            return;
        final EventPlayerTravel event = new EventPlayerTravel(movementInput, false);
        EventCollects.call(event);
        if (event.isCancel()) {
            IHolder.mc.player.move(MovementType.SELF, IHolder.mc.player.getVelocity());
            ci.cancel();
        }
    }
}
