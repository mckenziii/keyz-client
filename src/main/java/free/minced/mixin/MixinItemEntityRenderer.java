package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.misc.Optimization;
import free.minced.modules.impl.render.ItemPhysic;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class MixinItemEntityRenderer {

    @Shadow
    @Final
    private Random random;

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void onRender(ItemEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState, CallbackInfo ci) {
        Optimization optimization = Minced.getInstance().getModuleHandler().get(Optimization.class);
        if (optimization.isEnabled() && optimization.getLimits().get("Dropped Items").isEnabled()) {
            state.renderedAmount = 1;
        }

        ItemPhysic itemPhysic = Minced.getInstance().getModuleHandler().get(ItemPhysic.class);
        if (!itemPhysic.isEnabled() || state.itemRenderState.isEmpty()) return;

        // Lie flat on the ground, at a fixed random-looking angle, instead of bobbing and spinning
        ci.cancel();
        Box box = state.itemRenderState.getModelBoundingBox();
        matrices.push();
        matrices.translate(0.0F, (float) box.maxZ, 0.0F); // the model's z extent becomes height once laid flat
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(state.uniqueOffset));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
        ItemEntityRenderer.render(matrices, queue, state.light, state, this.random, box);
        matrices.pop();
    }
}
