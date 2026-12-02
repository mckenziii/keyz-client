package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.input.EventKeyboardInput;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** EventKeyboardInput: after the movement keys are read into the player's input each tick. */
@Mixin(KeyboardInput.class)
public abstract class MixinKeyboardInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void keyz$afterInput(CallbackInfo ci) {
        EventCollects.call(new EventKeyboardInput());
    }
}
