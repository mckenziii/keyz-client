package free.minced.mixin;

import free.minced.Minced;
import free.minced.systems.SharedClass;
import net.minecraft.client.KeyboardHandler;
//? if >=1.21.9
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.lwjgl.glfw.GLFW;

import static free.minced.primary.IHolder.mc;

@Mixin(KeyboardHandler.class)
public class MixinKeyboard {

    @Inject(method = "keyPress", at = @At("HEAD"))
    //? if >=1.21.9 {
    private void onKey(long windowPointer, int action, KeyEvent input, CallbackInfo ci) {
        int key = free.minced.compat.Keys.fromGame(input.key());
    //?} else {
    /*private void onKey(long windowPointer, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
    *///?}
        boolean whitelist = mc.screen == null;
        if (!whitelist) return;
        if (action != GLFW.GLFW_PRESS) return;

        SharedClass.keyPress(key);
    }
}
