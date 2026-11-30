package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.movement.TimerModule;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderTickCounter.Dynamic.class)
public class MixinRenderTickCounter {

    @Shadow
    private float dynamicDeltaTicks;

    @Shadow private long lastTimeMillis;

    @Shadow @Final
    private float tickTime;

    @Shadow private float tickProgress;
    @Inject(method = "beginRenderTick(J)I", at = @At("HEAD"), cancellable = true)
    public void modifyTimerSpeed(long timeMillis, CallbackInfoReturnable<Integer> cir) {

        TimerModule timerModule = Minced.getInstance().getModuleHandler().get(TimerModule.class);
        if (timerModule == null) return;

        float speed = 1.0F;
        if (timerModule.isEnabled()) {
            speed = timerModule.speed.getValue().floatValue();
        }

        this.dynamicDeltaTicks = ((float)(timeMillis - this.lastTimeMillis) / this.tickTime) * speed;
        this.lastTimeMillis = timeMillis;
        this.tickProgress += this.dynamicDeltaTicks;
        int i = (int)this.tickProgress;
        this.tickProgress -= (float)i;
        cir.setReturnValue(i);
    }

}
