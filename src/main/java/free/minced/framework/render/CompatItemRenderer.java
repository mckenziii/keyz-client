package free.minced.framework.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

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

    public static void renderItem(ItemRenderer unused, LivingEntity entity, ItemStack stack, Object renderMode, boolean leftHanded, PoseStack matrices, Object queue, int light) {
        if (stack.isEmpty() || !(renderMode instanceof ItemDisplayContext context) || !(queue instanceof SubmitNodeCollector commandQueue)) return;
        Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(entity, stack, context, matrices, commandQueue, light);
    }
}
