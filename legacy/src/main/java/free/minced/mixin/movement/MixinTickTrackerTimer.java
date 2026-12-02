package free.minced.mixin.movement;

import free.minced.modules.impl.movement.TimerModule;
import net.minecraft.client.render.ClientTickTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.12 {
import org.objectweb.asm.Opcodes;
//?}

/** Timer: the game's tick clock runs at the Speed setting while Timer is on. */
@Mixin(ClientTickTracker.class)
public abstract class MixinTickTrackerTimer {

    //? if >=1.12 {
    // 1.12.2: scale this frame's share of a tick, right after the clock works it out
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/ClientTickTracker;lastFrameDuration:F", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void keyz$timerSpeed(CallbackInfo ci) {
        float speed = TimerModule.gameSpeed();
        if (speed != 1.0F) ((ClientTickTracker) (Object) this).lastFrameDuration *= speed;
    }
    //?} else {
    /*// 1.8.9's clock has a speed of its own (vanilla always leaves it at 1)
    @Inject(method = "tick", at = @At("HEAD"))
    private void keyz$timerSpeed(CallbackInfo ci) {
        ((ClientTickTracker) (Object) this).speed = TimerModule.gameSpeed();
    }
    *///?}
}
