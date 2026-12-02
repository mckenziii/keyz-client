package free.minced.mixin;

import free.minced.Minced;
import free.minced.compat.Compat;
import free.minced.compat.DrawContext;
import free.minced.compat.GuiMatrix;
import free.minced.events.EventCollects;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.impl.misc.UnHook;
import free.minced.primary.IHolder;
import free.minced.systems.draggable.Draggable;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** KeYZ's HUD (Render2DEvent), drawn over the vanilla HUD. */
@Mixin(InGameHud.class)
public abstract class MixinInGameHud {

    @Inject(method = "render", at = @At("RETURN"))
    private void keyz$renderHud(float tickDelta, CallbackInfo ci) {
        if (IHolder.fullNullCheck() || IHolder.mc.options.hudHidden || Compat.debugScreenShown()
                || Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled()) return;
        DrawContext context = new DrawContext(IHolder.mc);
        EventCollects.call(new Render2DEvent(GuiMatrix.of(context), context, tickDelta));
        DrawHandler.drawGPS(context);
        if (IHolder.mc.currentScreen instanceof ChatScreen) {
            // draggable HUD elements while chat is open, with the mouse in window pixels
            int mouseX = Mouse.getX();
            int mouseY = IHolder.mc.height - Mouse.getY() - 1;
            for (Draggable draggable : Minced.getInstance().getDraggableHandler().draggables.values()) {
                draggable.onRender(mouseX, mouseY);
            }
        }
    }
}
