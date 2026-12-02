package free.minced.mixin.misc;

import free.minced.compat.Compat;
import free.minced.compat.SlotActionType;
import free.minced.modules.impl.misc.ItemScroller;
import free.minced.modules.impl.misc.MiscHooks;
import free.minced.primary.time.TimerHandler;
import free.minced.systems.SharedClass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.inventory.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class MixinHandledScreen {
    @Shadow
    protected int x;
    @Shadow
    protected int y;

    @Unique
    private final TimerHandler keyz$delayTimer = new TimerHandler();

    /** ItemScroller: with Shift and the mouse button held, every slot you sweep over is quick-moved. */
    @Inject(method = "render", at = @At("HEAD"))
    private void keyz$itemScroller(int mouseX, int mouseY, float tickDelta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        ItemScroller module = MiscHooks.module(ItemScroller.class);
        if (module == null || !module.isEnabled()) return;
        if (!(Compat.isKeyDown(340) || Compat.isKeyDown(344)) || !SharedClass.holdMouse) return; // GLFW left/right shift
        if (!keyz$delayTimer.passedMs(module.delay.getValue().longValue())) return;
        for (Slot slot : mc.player.openScreenHandler.slots) {
            if (keyz$isPointOverSlot(slot, mouseX, mouseY)) {
                // what the screen's own click does (onMouseClick), without its private method
                mc.interactionManager.clickSlot(mc.player.openScreenHandler.syncId, slot.id, 0, SlotActionType.QUICK_MOVE, mc.player);
                keyz$delayTimer.reset();
            }
        }
    }

    /** The screen's isPointOverSlot (private): within the 16x16 slot, plus a pixel around it. */
    @Unique
    private boolean keyz$isPointOverSlot(Slot slot, int pointX, int pointY) {
        pointX -= this.x;
        pointY -= this.y;
        return pointX >= slot.x - 1 && pointX < slot.x + 16 + 1 && pointY >= slot.y - 1 && pointY < slot.y + 16 + 1;
    }
}
