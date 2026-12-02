package free.minced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import free.minced.Minced;
import free.minced.modules.impl.render.SwingAnimations;
import free.minced.modules.impl.render.ViewModel;
import net.minecraft.client.player.AbstractClientPlayer;
// (26.3: FirstPersonHandsAndItemsRenderer, working from the player's render state)
//? if >=26.3 {
/*import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
*///?} else
import net.minecraft.client.renderer.ItemInHandRenderer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else
/*import net.minecraft.client.renderer.MultiBufferSource;*/
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.3 {
/*@Mixin(FirstPersonHandsAndItemsRenderer.class)
*///?} else
@Mixin(ItemInHandRenderer.class)
public abstract class MixinHeldItemRenderer {

    //? if >=26.2 {
    /*@Inject(method = "submitArmWithItem", at = @At(value = "HEAD"), cancellable = true)
    *///?} else
    @Inject(method = "renderArmWithItem", at = @At(value = "HEAD"), cancellable = true)
    //? if >=26.3 {
    /*private void onRenderItemHook(net.minecraft.client.renderer.state.level.PlayerRenderState playerState, net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState handsState, float tickDelta, float pitch, InteractionHand hand, float swingProgress, ItemStack item, float equipProgress, PoseStack matrices, SubmitNodeCollector orderedRenderCommandQueue, int light, CallbackInfo ci) {
        AbstractClientPlayer player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) return;
    *///?} else if >=1.21.9 {
    private void onRenderItemHook(AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swingProgress, ItemStack item, float equipProgress, PoseStack matrices, SubmitNodeCollector orderedRenderCommandQueue, int light, CallbackInfo ci) {
    //?} else
    /*private void onRenderItemHook(AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swingProgress, ItemStack item, float equipProgress, PoseStack matrices, MultiBufferSource orderedRenderCommandQueue, int light, CallbackInfo ci) {*/
        // SwingAnimations' renderer also applies ViewModel; with both off, vanilla draws the item
        SwingAnimations swingAnimations = Minced.getInstance().getModuleHandler().get(SwingAnimations.class);
        boolean customRender = swingAnimations.isEnabled() || Minced.getInstance().getModuleHandler().get(ViewModel.class).isEnabled();
        if (customRender && !item.isEmpty() && !(item.getItem() instanceof MapItem)) {
            ci.cancel();
            swingAnimations.renderFirstPersonItem(player, tickDelta, pitch, hand, swingProgress, item, equipProgress, matrices, orderedRenderCommandQueue, light);
        }
    }
}
