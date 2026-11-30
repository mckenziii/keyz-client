package free.minced.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import free.minced.Minced;
import free.minced.systems.SharedClass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.lwjgl.glfw.GLFW;

import static free.minced.primary.IHolder.mc;

@Mixin(Keyboard.class)
public class MixinKeyboard {

    @Inject(method = "onKey", at = @At("HEAD"))
    private void onKey(long windowPointer, int action, KeyInput input, CallbackInfo ci) {
        boolean whitelist = mc.currentScreen == null;
        if (!whitelist) return;
        if (action != GLFW.GLFW_PRESS) return;

        SharedClass.keyPress(input.key());
    }
}
