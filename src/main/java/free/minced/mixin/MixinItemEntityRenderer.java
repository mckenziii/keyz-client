package free.minced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import free.minced.Minced;
import free.minced.modules.impl.misc.Optimization;
import free.minced.modules.impl.render.ItemPhysic;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
//?} else {
/*import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
*///?}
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

    // 1.21.9 replaced render(..., MultiBufferSource, light) with submit(..., SubmitNodeCollector, CameraRenderState);
    // before 1.21.2 there's no render state and render takes the item entity itself (see the end of the class)
    //? if >=1.21.2 {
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
    //?}

    //? if <1.21.2 {
    /*@Inject(method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void onRender(ItemEntity entity, float yaw, float partialTick, PoseStack matrices, MultiBufferSource buffers, int light, CallbackInfo ci) {
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) return;
        Optimization optimization = Minced.getInstance().getModuleHandler().get(Optimization.class);
        boolean single = optimization.isEnabled() && optimization.getLimits().get("Dropped Items").isEnabled() && stack.getCount() > 1;
        boolean physic = Minced.getInstance().getModuleHandler().get(ItemPhysic.class).isEnabled();
        if (!single && !physic) return;

        // drawn here: as one item (Optimization), or lying flat at a fixed angle (ItemPhysic)
        ci.cancel();
        if (single) stack = stack.copyWithCount(1);
        BakedModel model = this.itemRenderer.getModel(stack, entity.level(), null, entity.getId());
        boolean blocky = model.isGui3d();
        var ground = model.getTransforms().getTransform(ItemDisplayContext.GROUND);
        matrices.pushPose();
        if (physic) {
            matrices.translate(0.0F, (blocky ? 0.5F : 0.0625F) * ground.scale.z() / 2.0F, 0.0F);
            matrices.mulPose(Axis.YP.rotation(entity.bobOffs));
            matrices.mulPose(Axis.XP.rotationDegrees(90.0F));
        } else {
            float bob = Mth.sin((entity.getAge() + partialTick) / 10.0F + entity.bobOffs) * 0.1F + 0.1F;
            matrices.translate(0.0F, bob + 0.25F * ground.scale.y(), 0.0F);
            matrices.mulPose(Axis.YP.rotation(entity.getSpin(partialTick)));
        }
        drawCopies(matrices, buffers, light, stack, model, blocky);
        matrices.popPose();
    }
    *///?}

    // the stack as 1-5 models, like vanilla (its helper for this exists from 1.20.5)
    //? if >=1.20.5 <1.21.2 {
    /*private void drawCopies(PoseStack matrices, MultiBufferSource buffers, int light, ItemStack stack, BakedModel model, boolean blocky) {
        this.random.setSeed(ItemEntityRenderer.getSeedForItemStack(stack));
        ItemEntityRenderer.renderMultipleFromCount(this.itemRenderer, matrices, buffers, light, stack, model, blocky, this.random);
    }
    *///?}
    //? if <1.20.5 {
    /*private void drawCopies(PoseStack matrices, MultiBufferSource buffers, int light, ItemStack stack, BakedModel model, boolean blocky) {
        int count = stack.getCount();
        int copies = count > 48 ? 5 : count > 32 ? 4 : count > 16 ? 3 : count > 1 ? 2 : 1;
        this.random.setSeed(stack.isEmpty() ? 187 : net.minecraft.world.item.Item.getId(stack.getItem()) + stack.getDamageValue());
        for (int i = 0; i < copies; i++) {
            matrices.pushPose();
            if (i > 0) {
                float spread = blocky ? 0.15F : 0.075F;
                matrices.translate((this.random.nextFloat() * 2.0F - 1.0F) * spread, (this.random.nextFloat() * 2.0F - 1.0F) * spread,
                        blocky ? (this.random.nextFloat() * 2.0F - 1.0F) * spread : 0.0F);
            }
            this.itemRenderer.render(stack, ItemDisplayContext.GROUND, false, matrices, buffers, light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, model);
            matrices.popPose();
            if (!blocky) matrices.translate(0.0F, 0.0F, 0.09375F);
        }
    }
    *///?}
}
