package free.minced.mixin;

import free.minced.compat.GuiMatrix;

import free.minced.framework.interfaces.InterfaceScreen;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.impl.misc.UnHook;
import free.minced.modules.impl.render.NoRender;
import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.systems.draggable.Draggable;
//? if >=1.21
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
//? if >=26.2 {
/*import net.minecraft.client.gui.Hud;
*///?}
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static free.minced.primary.IHolder.fullNullCheck;
import static free.minced.primary.IHolder.mc;

//? if >=26.2 {
/*@Mixin(Hud.class)
*///?} else
@Mixin(Gui.class)
public abstract class MixinInGameHud {

    //? if >=26.1 {
    /*@Inject(at = @At(value = "HEAD"), method = "extractRenderState")
    *///?} else
    @Inject(at = @At(value = "HEAD"), method = "render")
    // Gui.render takes a DeltaTracker from 1.21, the partial tick before
    //? if >=1.21 {
    public void renderHook(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        float tickDelta = tickCounter.getGameTimeDeltaPartialTick(false);
    //?} else
    /*public void renderHook(GuiGraphics context, float tickDelta, CallbackInfo ci) {*/
        if (fullNullCheck() || (mc.options.hideGui || free.minced.compat.Compat.debugScreenShown()) || Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled()) return;
        EventCollects.call(new Render2DEvent(GuiMatrix.of(context), context, tickDelta));
        DrawHandler.drawGPS(context);
        if (mc.screen instanceof ChatScreen) {
            for (Draggable draggable : Minced.getInstance().getDraggableHandler().draggables.values()) {
                draggable.onRender((int) mc.mouseHandler.xpos(), (int) mc.mouseHandler.ypos());
            }
        }

    }

    @Inject(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V", at = @At(value = "HEAD"), cancellable = true)
    private void renderScoreboardSidebarHook(GuiGraphics context, Objective objective, CallbackInfo ci) {
        if (Minced.getInstance().getModuleHandler().get(NoRender.class).canRemoveScoreBoard()){
            ci.cancel();
        }
    }
    
    //? if >=26.1 {
    /*@Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    *///?} else
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void onRenderCrosshair(CallbackInfo ci) {
        // Disable crosshair when InterfaceScreen is open
        if (mc.screen instanceof InterfaceScreen) {
            ci.cancel();
        }
    }
}
