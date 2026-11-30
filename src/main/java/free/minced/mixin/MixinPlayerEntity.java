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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerEntity.class, priority = 900)
public class MixinPlayerEntity {

    @Inject(method = "attack", at = @At("RETURN"))
    public void attackAHook(CallbackInfo callbackInfo) {
        if (Minced.getInstance().getModuleHandler().get(AutoSprint.class).isEnabled() && Minced.getInstance().getModuleHandler().get(AutoSprint.class).keepSprint.isEnabled()) {
            final float multiplier = 0.6f + 0.4f * 1;
            if (IHolder.mc.player != null) {
                IHolder.mc.player.setVelocity(IHolder.mc.player.getVelocity().x / 0.6 * multiplier, IHolder.mc.player.getVelocity().y, IHolder.mc.player.getVelocity().z / 0.6 * multiplier);
            }
            IHolder.mc.player.setSprinting(true);
        }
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

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void onTravelhookPre(Vec3d movementInput, CallbackInfo ci) {
        if (IHolder.mc.player == null)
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
        if (IHolder.mc.player == null)
            return;
        final EventPlayerTravel event = new EventPlayerTravel(movementInput, false);
        EventCollects.call(event);
        if (event.isCancel()) {
            IHolder.mc.player.move(MovementType.SELF, IHolder.mc.player.getVelocity());
            ci.cancel();
        }
    }
}
