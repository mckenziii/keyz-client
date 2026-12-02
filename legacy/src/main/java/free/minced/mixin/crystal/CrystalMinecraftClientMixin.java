package free.minced.mixin.crystal;

import free.minced.crystal.util.MouseSimulation;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crystal PvP "Click Simulation": a click the crystal modules simulated (MouseSimulation) is consumed by the next
 * right click / left click / block breaking pass instead of doing anything in the world.
 * <p>
 * Priority below the default so these run before the core hooks at the same spots (KeyPresser's aimed clicks set
 * the crosshair at HEAD and put it back at RETURN; a click cancelled here must not start one).
 */
@Mixin(value = MinecraftClient.class, priority = 900)
public abstract class CrystalMinecraftClientMixin {
    @Inject(method = "doUse", at = @At("HEAD"), cancellable = true)
    private void keyz$crystalSimulatedUse(CallbackInfo ci) {
        if (MouseSimulation.consume(1)) ci.cancel();
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void keyz$crystalSimulatedAttack(CallbackInfo ci) {
        if (MouseSimulation.consume(0)) ci.cancel();
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void keyz$crystalSimulatedBreaking(boolean breaking, CallbackInfo ci) {
        if (MouseSimulation.consume(0)) ci.cancel();
    }
}
