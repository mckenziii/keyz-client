package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.movement.TimerModule;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DeltaTracker.Timer.class)
public class MixinRenderTickCounter {

    @Shadow
    private float deltaTicks;

    @Shadow private long lastMs;

    @Shadow @Final
    private float msPerTick;

    @Shadow private float deltaTickResidual;

    @Shadow @Final
    private it.unimi.dsi.fastutil.floats.FloatUnaryOperator targetMsptProvider;

    // Only takes over while Timer is on (it used to replace the vanilla timer always), and keeps the
    // world's tick rate (/tick rate, servers that slow ticks) like vanilla's beginRenderTick does.
    @Inject(method = "advanceGameTime(J)I", at = @At("HEAD"), cancellable = true)
    public void modifyTimerSpeed(long timeMillis, CallbackInfoReturnable<Integer> cir) {

        TimerModule timerModule = Minced.getInstance().getModuleHandler().get(TimerModule.class);
        if (timerModule == null || !timerModule.isEnabled()) return;

        float speed = timerModule.speed.getValue().floatValue();

        this.deltaTicks = ((float)(timeMillis - this.lastMs) / this.targetMsptProvider.apply(this.msPerTick)) * speed;
        this.lastMs = timeMillis;
        this.deltaTickResidual += this.deltaTicks;
        int i = (int)this.deltaTickResidual;
        this.deltaTickResidual -= (float)i;
        cir.setReturnValue(i);
    }

}
