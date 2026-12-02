package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventPlayerTravel;
import free.minced.primary.IHolder;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.12 {
import net.minecraft.entity.MovementType;
//?}

/** The local player's travel (movement step) event. */
@Mixin(value = PlayerEntity.class, priority = 900)
public abstract class MixinPlayerEntity {

    /** Fires EventPlayerTravel; a cancelled event moves the player by its velocity and skips vanilla's step. */
    private void keyz$travel(Vec3d input, boolean pre, CallbackInfo ci) {
        if (IHolder.mc.player == null || (Object) this != IHolder.mc.player) return;
        EventPlayerTravel event = new EventPlayerTravel(input, pre);
        EventCollects.call(event);
        if (event.isCancel()) {
            LivingEntity self = (LivingEntity) (Object) this;
            //? if >=1.12 {
            self.move(MovementType.SELF, self.velocityX, self.velocityY, self.velocityZ);
            //?} else
            /*self.move(self.velocityX, self.velocityY, self.velocityZ);*/
            ci.cancel();
        }
    }

    //? if >=1.12 {
    @Inject(method = "method_2657", at = @At("HEAD"), cancellable = true)
    private void keyz$travelPre(float sideways, float upward, float forward, CallbackInfo ci) {
        keyz$travel(new Vec3d(sideways, upward, forward), true, ci);
    }

    @Inject(method = "method_2657", at = @At("RETURN"), cancellable = true)
    private void keyz$travelPost(float sideways, float upward, float forward, CallbackInfo ci) {
        keyz$travel(new Vec3d(sideways, upward, forward), false, ci);
    }
    //?} else {
    /*@Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void keyz$travelPre(float sideways, float forward, CallbackInfo ci) {
        keyz$travel(new Vec3d(sideways, 0, forward), true, ci);
    }

    @Inject(method = "travel", at = @At("RETURN"), cancellable = true)
    private void keyz$travelPost(float sideways, float forward, CallbackInfo ci) {
        keyz$travel(new Vec3d(sideways, 0, forward), false, ci);
    }
    *///?}
}
