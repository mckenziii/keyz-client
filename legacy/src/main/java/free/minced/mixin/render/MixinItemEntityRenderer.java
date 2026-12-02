package free.minced.mixin.render;

import com.mojang.blaze3d.platform.GlStateManager;
import free.minced.modules.impl.render.RenderHooks;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ItemPhysic: dropped items lie flat on the ground at a fixed angle instead of bobbing and spinning. Replaces the
 * transform step of the item entity renderer (it positions the item and returns how many copies of the model to
 * draw); vanilla then draws the copies.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class MixinItemEntityRenderer {

    @Shadow
    protected abstract int method_10222(ItemStack stack);

    @Inject(method = "method_10221", at = @At("HEAD"), cancellable = true)
    private void keyz$itemPhysic(ItemEntity itemEntity, double x, double y, double z, float tickDelta, BakedModel model,
                                 CallbackInfoReturnable<Integer> cir) {
        if (!RenderHooks.itemPhysic()) return;
        ItemStack stack = itemEntity.getItemStack();
        if (stack == null || stack.getItem() == null) return;

        int copies = this.method_10222(stack);
        boolean blocky = model.hasDepth();
        float depthScale = model.getTransformation().getTransformation(ModelTransformation.Mode.GROUND).scale.z;
        // the model's depth becomes its height once laid flat: half a block model, or an item sprite's 1/16
        GlStateManager.translate((float) x, (float) y + (blocky ? 0.5F : 0.0625F) * depthScale / 2.0F, (float) z);
        GlStateManager.rotate(itemEntity.hoverHeight * (180.0F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
        //? if <1.12 {
        /*if (!blocky) GlStateManager.translate(0.0F, 0.0F, -0.046875F * (copies - 1) * 0.5F);
        *///?}
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        cir.setReturnValue(copies);
    }
}
