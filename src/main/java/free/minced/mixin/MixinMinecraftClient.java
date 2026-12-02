package free.minced.mixin;

import free.minced.framework.render.shaders.WindowResizeCallback;
import com.mojang.blaze3d.platform.Window;
import free.minced.framework.font.Fonts;
import free.minced.primary.game.KeyPresser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.main.GameConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinMinecraftClient {

    @Shadow
    @Final
    private Window window;

    @Inject(method = "<init>", at = @At("TAIL"))
    void postWindowInit(GameConfig args, CallbackInfo ci) {
        // Forge/NeoForge have no Fabric-style entrypoint: the client starts here there (no-op on Fabric)
        free.minced.platform.Platform.onClientConstructed();
        try {
            Fonts.initFonts();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    //? if >=26.1 {
    /*@Inject(method = "resizeGui", at = @At("TAIL"))
    *///?} else
    @Inject(method = "resizeDisplay", at = @At("TAIL"))
    private void captureResize(CallbackInfo ci) {
        WindowResizeCallback.EVENT.invoker().onResized((Minecraft) (Object) this, this.window);
    }

    /** PlayerESP / MobESP glow outlines. */
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void espOutline(net.minecraft.world.entity.Entity entity, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (free.minced.modules.impl.render.EspGlow.color(entity) != -1) cir.setReturnValue(true);
    }

    // ---- Crystal PvP (modules ported from Respect). Declared before the KeyPresser hooks below so a
    // cancelled click skips KeyPresser.beginClick as well and its endClick never runs unpaired.

    @Inject(method = "tick", at = @At("HEAD"))
    private void crystalTick(CallbackInfo ci) {
        if (((Minecraft) (Object) this).level != null) {
            free.minced.events.EventCollects.call(new free.minced.events.impl.crystal.EventClientTick());
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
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

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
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

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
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
    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void aimUseClick(CallbackInfo ci) {
        KeyPresser.beginClick(false);
    }

    @Inject(method = "startUseItem", at = @At("RETURN"))
    private void endUseClick(CallbackInfo ci) {
        KeyPresser.endClick();
    }

    @Inject(method = "startAttack", at = @At("HEAD"))
    private void aimAttackClick(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        KeyPresser.beginClick(true);
    }

    @Inject(method = "startAttack", at = @At("RETURN"))
    private void endAttackClick(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        KeyPresser.endClick();
    }

    @Inject(method = "handleKeybinds", at = @At("RETURN"))
    private void afterInputEvents(CallbackInfo ci) {
        KeyPresser.onInputHandled();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void afterTick(CallbackInfo ci) {
        KeyPresser.onClientTick();
        if (free.minced.selftest.SelfTest.ACTIVE) free.minced.selftest.SelfTest.onClientTick();
    }

}