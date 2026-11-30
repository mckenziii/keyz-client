package free.minced.framework.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;

/** Held-item rendering through the 1.21.11 HeldItemRenderer (ModelTransformationMode is now ItemDisplayContext). */
public final class CompatItemRenderer {
    private CompatItemRenderer() {
    }

    public static Object getMode(String modeName) {
        try {
            return ItemDisplayContext.valueOf(modeName);
        } catch (IllegalArgumentException e) {
            return ItemDisplayContext.NONE;
        }
    }

    public static void renderItem(ItemRenderer unused, LivingEntity entity, ItemStack stack, Object renderMode, boolean leftHanded, MatrixStack matrices, Object queue, int light) {
        if (stack.isEmpty() || !(renderMode instanceof ItemDisplayContext context) || !(queue instanceof OrderedRenderCommandQueue commandQueue)) return;
        MinecraftClient.getInstance().gameRenderer.firstPersonRenderer.renderItem(entity, stack, context, matrices, commandQueue, light);
    }
}
