package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.misc.Optimization;
import free.minced.modules.impl.render.ItemPhysic;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class MixinItemEntityRenderer {

    @Shadow
    @Final
    private Random random;

    @Shadow
    @Final
    private ItemRenderer itemRenderer;

    // я ебанутый хаха
    @Unique
    private int getRenderedAmount(ItemStack stack) {
        Optimization a1 = Minced.getInstance().getModuleHandler().get(Optimization.class);
        int i = 1;
        if (stack.getCount() > 48) {
            i = 5;
        } else if (stack.getCount() > 32) {
            i = 4;
        } else if (stack.getCount() > 16) {
            i = 3;
        } else if (stack.getCount() > 1) {
            i = 2;
        }

        return a1.isEnabled() && a1.getLimits().get("Dropped Items").isEnabled() ? 1 : i;
    }

    @Unique
    public void render2(ItemEntity pEntity, float pEntityYaw, float pPartialTicks, MatrixStack pMatrixStack, VertexConsumerProvider pBuffer, int pPackedLight) {
        pMatrixStack.push();
        ItemStack itemstack = pEntity.getStack();
        int i = itemstack.isEmpty() ? 187 : Item.getRawId(itemstack.getItem()) + itemstack.getDamage();

        this.random.setSeed(i);
        int j = this.getRenderedAmount(itemstack);
        float f1 = MathHelper.sin(((float)pEntity.getItemAge() + pPartialTicks) / 10.0F + pEntity.uniqueOffset) * 0.1F + 0.1F;



        ItemPhysic module = Minced.getInstance().getModuleHandler().get(ItemPhysic.class);

        boolean moduleEnabled = module != null && module.isEnabled();


        if (!moduleEnabled)  pMatrixStack.translate(0.0F, f1 + 0.25F, 0.0F);
        float f3 = pEntity.getRotation(pPartialTicks, 0.0F);
        if (!moduleEnabled)  pMatrixStack.multiply(RotationAxis.POSITIVE_Y.rotation(f3));
        if (moduleEnabled) pMatrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pEntity.isOnGround() ? 90 : f3 * 300));

        for (int k = 0; k < j; ++k) {
            pMatrixStack.push();
            if (k > 0) {
                float f11 = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                float f13 = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                float f10 = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                pMatrixStack.translate(f11, f13, f10);
            }

            // use compatibility helper to avoid compile-time dependency on ModelTransformationMode
            free.minced.framework.render.CompatItemRenderer.renderItem(this.itemRenderer, itemstack, "GROUND", pPackedLight, OverlayTexture.DEFAULT_UV, pMatrixStack, pBuffer, free.minced.framework.render.WorldCompat.getWorld(pEntity), pEntity.getId());
            pMatrixStack.pop();
            pMatrixStack.translate(0.0F, 0.0F, 0.09375F);
        }

        pMatrixStack.pop();
    }

    @Inject(method = "render(Lnet/minecraft/entity/ItemEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"), cancellable = true)
    private void render(ItemEntity itemEntity, float f, float g, MatrixStack matrixStack, VertexConsumerProvider vertexConsumerProvider, int i, CallbackInfo ci) {
        ci.cancel();

        render2(itemEntity, f, g, matrixStack, vertexConsumerProvider, i);
    }
}
