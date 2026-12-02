package free.minced.mixin;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.modules.impl.misc.ItemScroller;
import free.minced.primary.time.TimerHandler;
import free.minced.systems.SharedClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static free.minced.primary.IHolder.mc;

import com.mojang.blaze3d.platform.InputConstants;

@Mixin(value = {AbstractContainerScreen.class})
public abstract class MixinHandledScreen<T extends AbstractContainerMenu> extends Screen implements MenuAccess<T> {

    @Unique
    private final TimerHandler delayTimer = new TimerHandler();

    @Unique
    private Runnable postRender;

    protected MixinHandledScreen(Component title) {
        super(title);
    }

    @Shadow
    protected abstract boolean isHovering(Slot slotIn, double mouseX, double mouseY);

    @Shadow
    protected abstract void slotClicked(Slot slotIn, int slotId, int mouseButton, ClickType type);

    //? if >=26.1 {
    /*@Inject(method = "extractRenderState", at = @At("HEAD"))
    *///?} else
    @Inject(method = "render", at = @At("HEAD"))
    private void drawScreenHook(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (mc.player == null || mc.level == null) return;
        for (int i1 = 0; i1 < mc.player.containerMenu.slots.size(); ++i1) {
            Slot slot = mc.player.containerMenu.slots.get(i1);
            if (isHovering(slot, mouseX, mouseY) && slot.isActive()) {
                ItemScroller m = Minced.getInstance().getModuleHandler().get(ItemScroller.class);
                if (m.isEnabled() && shit() && attack() && delayTimer.passedMs(m.delay.getValue().longValue())) {
                    this.slotClicked(slot, slot.index, 0, ClickType.QUICK_MOVE);
                    delayTimer.reset();
                }
            }
        }
    }

    @Unique
    private boolean shit() {
        return Compat.isKeyDown(340) || Compat.isKeyDown(344);
    }

    @Unique
    private boolean attack() {
        return SharedClass.holdMouse;
    }
}