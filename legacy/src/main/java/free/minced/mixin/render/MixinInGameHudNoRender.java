package free.minced.mixin.render;

import free.minced.modules.impl.render.RenderHooks;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NoRender's "Score Board": the sidebar objective. */
@Mixin(InGameHud.class)
public abstract class MixinInGameHudNoRender {

    @Inject(method = "renderScoreboardObjective", at = @At("HEAD"), cancellable = true)
    private void keyz$noScoreboard(CallbackInfo ci) {
        if (RenderHooks.noScoreboard()) ci.cancel();
    }
}
