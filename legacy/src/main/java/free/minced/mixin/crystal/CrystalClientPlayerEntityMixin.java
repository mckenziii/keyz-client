package free.minced.mixin.crystal;

import free.minced.crystal.rotation.RotationHandler;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crystal PvP silent rotations (RotationHandler): set up at the start of the player tick, ended once the movement packet is out. */
@Mixin(ClientPlayerEntity.class)
public abstract class CrystalClientPlayerEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void keyz$crystalRotationStart(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        RotationHandler.startTick();
        RotationHandler.setOriginal(self.yaw, self.pitch);
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void keyz$crystalRotationEnd(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        if (RotationHandler.isSilentActive()) {
            self.headYaw = RotationHandler.getRenderYaw();
            self.bodyYaw = RotationHandler.getRenderYaw();
        }
        RotationHandler.endTick();
    }
}
