package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.input.EventMouse;
import free.minced.systems.SharedClass;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static free.minced.primary.IHolder.mc;

@Mixin(MouseHandler.class)
public class MixinMouse {
    @Inject(method = "onButton", at = @At("HEAD"))
    public void onMouseButtonHook(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (window == mc.getWindow().handle()) {
            int btn = button.button();
            if (action == 0) SharedClass.onMouseKeyReleased(btn);
            if (action == 1) SharedClass.onMouseKeyPressed(btn);

            EventCollects.call(new EventMouse(btn, action));
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void onMouseScrollHook(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (window == mc.getWindow().handle()) {
            EventCollects.call(new EventMouse((int) vertical, 2));
        }
    }
}