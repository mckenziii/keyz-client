package free.minced.mixin;

import free.minced.compat.GLFW;
import free.minced.events.EventCollects;
import free.minced.events.impl.crystal.EventAttackKey;
import free.minced.events.impl.crystal.EventBlockBreaking;
import free.minced.events.impl.crystal.EventClientTick;
import free.minced.events.impl.crystal.EventItemUse;
import free.minced.events.impl.input.EventMouse;
import free.minced.framework.font.Fonts;
import free.minced.primary.game.KeyPresser;
import free.minced.selftest.SelfTest;
import free.minced.systems.SharedClass;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** KeYZ's game-loop hooks: startup, ticks, clicks, and key/mouse binds. */
@Mixin(MinecraftClient.class)
public abstract class MixinMinecraftClient {

    /** Fonts need the OpenGL context, which exists once the game has started up. */
    @Inject(method = "initializeGame", at = @At("TAIL"))
    private void keyz$initFonts(CallbackInfo ci) {
        try {
            Fonts.initFonts();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void keyz$tickHead(CallbackInfo ci) {
        if (((MinecraftClient) (Object) this).world != null) {
            EventCollects.call(new EventClientTick());
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void keyz$tickReturn(CallbackInfo ci) {
        KeyPresser.onClientTick();
        if (SelfTest.ACTIVE) SelfTest.onClientTick();
    }

    @Inject(method = "doUse", at = @At("HEAD"), cancellable = true)
    private void keyz$useHead(CallbackInfo ci) {
        EventItemUse event = new EventItemUse();
        EventCollects.call(event);
        if (event.isCancel()) {
            ci.cancel();
            return;
        }
        KeyPresser.beginClick(false);
    }

    @Inject(method = "doUse", at = @At("RETURN"))
    private void keyz$useReturn(CallbackInfo ci) {
        KeyPresser.endClick();
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void keyz$attackHead(CallbackInfo ci) {
        EventAttackKey event = new EventAttackKey();
        EventCollects.call(event);
        if (event.isCancel()) {
            ci.cancel();
            return;
        }
        KeyPresser.beginClick(true);
    }

    @Inject(method = "doAttack", at = @At("RETURN"))
    private void keyz$attackReturn(CallbackInfo ci) {
        KeyPresser.endClick();
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void keyz$blockBreaking(boolean breaking, CallbackInfo ci) {
        EventBlockBreaking event = new EventBlockBreaking();
        EventCollects.call(event);
        if (event.isCancel()) ci.cancel();
    }

    /** Block breaking is handled last in the tick's key binding pass: the presses KeyPresser made are used by now. */
    @Inject(method = "handleBlockBreaking", at = @At("RETURN"))
    private void keyz$afterInput(boolean breaking, CallbackInfo ci) {
        KeyPresser.onInputHandled();
    }

    // Each key and mouse event in the game's input loops (1.12.2: tickKeyboard/tickMouse; 1.8.9: inline in tick).

    //? if >=1.12 {
    @Inject(method = "tickKeyboard", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;getEventKeyState()Z", ordinal = 0, remap = false))
    //?} else
    /*@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;getEventKeyState()Z", ordinal = 0, remap = false))*/
    private void keyz$keyEvent(CallbackInfo ci) {
        if (((MinecraftClient) (Object) this).currentScreen != null || !Keyboard.getEventKeyState()) return;
        int key = GLFW.fromLwjgl(Keyboard.getEventKey());
        if (key != GLFW.GLFW_KEY_UNKNOWN) SharedClass.keyPress(key);
    }

    //? if >=1.12 {
    @Inject(method = "tickMouse", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;getEventButtonState()Z", ordinal = 0, remap = false))
    //?} else
    /*@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;getEventButtonState()Z", ordinal = 0, remap = false))*/
    private void keyz$mouseEvent(CallbackInfo ci) {
        int button = Mouse.getEventButton();
        if (button >= 0) {
            boolean pressed = Mouse.getEventButtonState();
            if (pressed) SharedClass.onMouseKeyPressed(button);
            else SharedClass.onMouseKeyReleased(button);
            EventCollects.call(new EventMouse(button, pressed ? 1 : 0));
        }
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) EventCollects.call(new EventMouse(wheel > 0 ? 1 : -1, 2));
    }
}
