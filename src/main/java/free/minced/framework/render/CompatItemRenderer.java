package free.minced.framework.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else
/*import net.minecraft.client.renderer.MultiBufferSource;*/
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
        // queue: the submit collector from 1.21.9, the buffer source before
        //? if >=1.21.9 {
        if (stack.isEmpty() || !(renderMode instanceof ItemDisplayContext context) || !(queue instanceof SubmitNodeCollector commandQueue)) return;
        //?} else
        /*if (stack.isEmpty() || !(renderMode instanceof ItemDisplayContext context) || !(queue instanceof MultiBufferSource commandQueue)) return;*/
        //? if >=1.21.5 {
        Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(entity, stack, context, matrices, commandQueue, light);
        //?} else
        /*Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(entity, stack, context, leftHanded, matrices, commandQueue, light);*/
    }
}
