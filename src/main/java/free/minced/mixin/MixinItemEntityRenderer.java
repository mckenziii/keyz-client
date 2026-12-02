package free.minced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import free.minced.Minced;
import free.minced.modules.impl.misc.Optimization;
import free.minced.modules.impl.render.ItemPhysic;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
//?} else
/*import net.minecraft.client.renderer.MultiBufferSource;*/
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if <1.21.4 {
/*import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
*///?}

@Mixin(ItemEntityRenderer.class)
public abstract class MixinItemEntityRenderer {

    @Shadow
    @Final
    private RandomSource random;

    // before 1.21.4 the render state holds the stack and its baked model, and drawing needs the item renderer
    //? if <1.21.4 {
    /*@Shadow
    @Final
    private ItemRenderer itemRenderer;
    *///?}

    // 1.21.9 replaced render(..., MultiBufferSource, light) with submit(..., SubmitNodeCollector, CameraRenderState)
    //? if >=1.21.9 {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void onRender(ItemEntityRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState cameraState, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void onRender(ItemEntityRenderState state, PoseStack matrices, MultiBufferSource queue, int light, CallbackInfo ci) {
    *///?}
        Optimization optimization = Minced.getInstance().getModuleHandler().get(Optimization.class);
        if (optimization.isEnabled() && optimization.getLimits().get("Dropped Items").isEnabled()) {
            //? if >=1.21.4 {
            state.count = 1;
            //?} else
            /*if (state.item.getCount() > 1) state.item = state.item.copyWithCount(1);*/
        }

        ItemPhysic itemPhysic = Minced.getInstance().getModuleHandler().get(ItemPhysic.class);
        if (!itemPhysic.isEnabled() || state.item.isEmpty()) return;

        // Lie flat on the ground, at a fixed random-looking angle, instead of bobbing and spinning
        ci.cancel();
        //? if >=1.21.6 {
        AABB box = state.item.getModelBoundingBox();
        //?} else if >=1.21.5 {
        /*AABB.Builder bounds = new AABB.Builder();
        state.item.visitExtents(bounds::include);
        AABB box = bounds.build();
        *///?}
        matrices.pushPose();
        //? if >=1.21.5 {
        matrices.translate(0.0F, (float) box.maxZ, 0.0F); // the model's z extent becomes height once laid flat
        //?} else if >=1.21.4 {
        /*// no model bounds before 1.21.5: half a block model's depth, or an item sprite's 1/16, at the ground scale
        float depth = state.item.isGui3d() ? 0.5F : 0.0625F;
        matrices.translate(0.0F, depth * state.item.transform().scale.z() / 2.0F, 0.0F);
        *///?} else {
        /*float depth = state.itemModel.isGui3d() ? 0.5F : 0.0625F;
        matrices.translate(0.0F, depth * state.itemModel.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.z() / 2.0F, 0.0F);
        *///?}
        matrices.mulPose(Axis.YP.rotation(state.bobOffset));
        matrices.mulPose(Axis.XP.rotationDegrees(90.0F));
        //? if >=1.21.9 {
        ItemEntityRenderer.submitMultipleFromCount(matrices, queue, state.lightCoords, state, this.random, box);
        //?} else if >=1.21.5 {
        /*ItemEntityRenderer.renderMultipleFromCount(matrices, queue, light, state, this.random, box);
        *///?} else if >=1.21.4 {
        /*ItemEntityRenderer.renderMultipleFromCount(matrices, queue, light, state, this.random);
        *///?} else {
        /*this.random.setSeed(ItemEntityRenderer.getSeedForItemStack(state.item));
        ItemEntityRenderer.renderMultipleFromCount(this.itemRenderer, matrices, queue, light, state.item, state.itemModel, state.itemModel.isGui3d(), this.random);
        *///?}
        matrices.popPose();
    }
}
