package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.render.SwingAnimations;
import free.minced.modules.impl.render.ViewModel;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class MixinHeldItemRenderer {

    @Inject(method = "renderFirstPersonItem", at = @At(value = "HEAD"), cancellable = true)
    private void onRenderItemHook(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue orderedRenderCommandQueue, int light, CallbackInfo ci) {
        // SwingAnimations' renderer also applies ViewModel; with both off, vanilla draws the item
        SwingAnimations swingAnimations = Minced.getInstance().getModuleHandler().get(SwingAnimations.class);
        boolean customRender = swingAnimations.isEnabled() || Minced.getInstance().getModuleHandler().get(ViewModel.class).isEnabled();
        if (customRender && !item.isEmpty() && !(item.getItem() instanceof FilledMapItem)) {
            ci.cancel();
            swingAnimations.renderFirstPersonItem(player, tickDelta, pitch, hand, swingProgress, item, equipProgress, matrices, orderedRenderCommandQueue, light);
        }
    }
}
