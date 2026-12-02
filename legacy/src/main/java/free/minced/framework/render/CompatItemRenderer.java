package free.minced.framework.render;

import free.minced.compat.Compat;
import free.minced.compat.MatrixStack;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/** Held-item drawing through old Minecraft's HeldItemRenderer, under KeYZ's transform. */
public final class CompatItemRenderer {
    private CompatItemRenderer() {
    }

    /** The display mode by its modern name (FIRST_PERSON_RIGHT_HAND, GROUND, ...), or NONE. */
    public static Object getMode(String modeName) {
        try {
            return ModelTransformation.Mode.valueOf(modeName);
        } catch (IllegalArgumentException e) {
            return ModelTransformation.Mode.NONE;
        }
    }

    public static void renderItem(ItemRenderer unused, LivingEntity entity, ItemStack stack, Object renderMode, boolean leftHanded, MatrixStack matrices, Object queue, int light) {
        if (Compat.isEmpty(stack) || !(renderMode instanceof ModelTransformation.Mode)) return;
        matrices.applyToGl();
        //? if >=1.12 {
        MinecraftClient.getInstance().getHeldItemRenderer().method_12333(entity, stack, (ModelTransformation.Mode) renderMode, leftHanded);
        //?} else
        /*MinecraftClient.getInstance().getHeldItemRenderer().renderItem(entity, stack, (ModelTransformation.Mode) renderMode);*/
        matrices.restoreGl();
    }
}
