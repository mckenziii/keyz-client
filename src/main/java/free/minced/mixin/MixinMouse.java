package free.minced.mixin;

import free.minced.compat.Compat;

import free.minced.events.EventCollects;
import free.minced.events.impl.input.EventMouse;
import free.minced.systems.SharedClass;
import net.minecraft.client.MouseHandler;
//? if >=1.21.9
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static free.minced.primary.IHolder.mc;

@Mixin(MouseHandler.class)
public class MixinMouse {
    //? if >=1.21.9 {
    @Inject(method = "onButton", at = @At("HEAD"))
    public void onMouseButtonHook(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        int btn = free.minced.compat.Keys.mouseFromGame(button.button());
    //?} else {
    /*@Inject(method = "onPress", at = @At("HEAD"))
    public void onMouseButtonHook(long window, int btn, int action, int mods, CallbackInfo ci) {
    *///?}
        if (window == Compat.window()) {
            if (action == 0) SharedClass.onMouseKeyReleased(btn);
            if (action == 1) SharedClass.onMouseKeyPressed(btn);

            EventCollects.call(new EventMouse(btn, action));
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void onMouseScrollHook(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (window == Compat.window()) {
            EventCollects.call(new EventMouse((int) vertical, 2));
        }
    }
}