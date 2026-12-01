package free.minced.mixin;

import free.minced.framework.render.shaders.WindowResizeCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.RunArgs;
import free.minced.framework.font.Fonts;
import free.minced.primary.game.KeyPresser;

import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MixinMinecraftClient {

    @Shadow
    @Final
    private Window window;

    @Inject(method = "<init>", at = @At("TAIL"))
    void postWindowInit(RunArgs args, CallbackInfo ci) {
        // Forge/NeoForge have no Fabric-style entrypoint: the client starts here there (no-op on Fabric)
        free.minced.platform.Platform.onClientConstructed();
        try {
            Fonts.initFonts();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    @Inject(method = "onResolutionChanged", at = @At("TAIL"))
    private void captureResize(CallbackInfo ci) {
        WindowResizeCallback.EVENT.invoker().onResized((MinecraftClient) (Object) this, this.window);
    }

    /** PlayerESP / MobESP glow outlines. */
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void espOutline(net.minecraft.entity.Entity entity, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (free.minced.modules.impl.render.EspGlow.color(entity) != -1) cir.setReturnValue(true);
    }

    // ---- Crystal PvP (modules ported from Respect). Declared before the KeyPresser hooks below so a
    // cancelled click skips KeyPresser.beginClick as well and its endClick never runs unpaired.

    @Inject(method = "tick", at = @At("HEAD"))
    private void crystalTick(CallbackInfo ci) {
        if (((MinecraftClient) (Object) this).world != null) {
            free.minced.events.EventCollects.call(new free.minced.events.impl.crystal.EventClientTick());
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void crystalItemUse(CallbackInfo ci) {
        free.minced.events.impl.crystal.EventItemUse event = new free.minced.events.impl.crystal.EventItemUse();
        free.minced.events.EventCollects.call(event);
        if (event.isCancel()) {
            ci.cancel();
        } else if (free.minced.crystal.util.MouseSimulation.isMouseButtonPressed(1)) {
            free.minced.crystal.util.MouseSimulation.mouseButtons.put(1, false);
            ci.cancel();
        }
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void crystalAttack(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        free.minced.events.impl.crystal.EventAttackKey event = new free.minced.events.impl.crystal.EventAttackKey();
        free.minced.events.EventCollects.call(event);
        if (event.isCancel()) {
            cir.setReturnValue(false);
        } else if (free.minced.crystal.util.MouseSimulation.isMouseButtonPressed(0)) {
            free.minced.crystal.util.MouseSimulation.mouseButtons.put(0, false);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void crystalBlockBreaking(boolean breaking, CallbackInfo ci) {
        free.minced.events.impl.crystal.EventBlockBreaking event = new free.minced.events.impl.crystal.EventBlockBreaking();
        free.minced.events.EventCollects.call(event);
        if (event.isCancel()) {
            ci.cancel();
        } else if (free.minced.crystal.util.MouseSimulation.isMouseButtonPressed(0)) {
            free.minced.crystal.util.MouseSimulation.mouseButtons.put(0, false);
            ci.cancel();
        }
    }

    /** Key-press clicks aimed at a chosen block/entity (KeyPresser.pressUseOn / pressAttackOn). */
    @Inject(method = "doItemUse", at = @At("HEAD"))
    private void aimUseClick(CallbackInfo ci) {
        KeyPresser.beginClick(false);
    }

    @Inject(method = "doItemUse", at = @At("RETURN"))
    private void endUseClick(CallbackInfo ci) {
        KeyPresser.endClick();
    }

    @Inject(method = "doAttack", at = @At("HEAD"))
    private void aimAttackClick(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        KeyPresser.beginClick(true);
    }

    @Inject(method = "doAttack", at = @At("RETURN"))
    private void endAttackClick(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        KeyPresser.endClick();
    }

    @Inject(method = "handleInputEvents", at = @At("RETURN"))
    private void afterInputEvents(CallbackInfo ci) {
        KeyPresser.onInputHandled();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void afterTick(CallbackInfo ci) {
        KeyPresser.onClientTick();
        if (free.minced.selftest.SelfTest.ACTIVE) free.minced.selftest.SelfTest.onClientTick();
    }

}