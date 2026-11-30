package free.minced.framework.render;

import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.client.render.OverlayTexture;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Small reflection helper to call ItemRenderer.renderItem without depending on
 * the compile-time location/name of ModelTransformationMode.
 */
public final class CompatItemRenderer {
    private static Field worldField;

    static {
        try {
            // Entity.world field might be named differently in various mappings
            for (Field f : net.minecraft.entity.Entity.class.getDeclaredFields()) {
                if (World.class.isAssignableFrom(f.getType())) {
                    worldField = f;
                    worldField.setAccessible(true);
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static World getEntityWorld(net.minecraft.entity.Entity entity) {
        if (worldField != null) {
            try {
                return (World) worldField.get(entity);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private CompatItemRenderer() {}

    public static void renderItem(ItemRenderer itemRenderer, ItemStack itemstack, String modeName, int light, int overlay, MatrixStack matrices, Object vertexConsumers, World world, int seed) {
        try {
            Class<?> enumClass = Class.forName("net.minecraft.client.render.model.json.ModelTransformationMode");
            Object mode = Enum.valueOf((Class) enumClass.asSubclass(Enum.class), modeName);

            for (Method m : itemRenderer.getClass().getMethods()) {
                if (!m.getName().equals("renderItem")) continue;
                Class<?>[] pts = m.getParameterTypes();
                if (pts.length == 8 && pts[0].isAssignableFrom(itemstack.getClass())) {
                    // (ItemStack, Mode, int light, int overlay, MatrixStack, VertexConsumerProvider, World, int seed)
                    m.invoke(itemRenderer, itemstack, mode, light, overlay, matrices, vertexConsumers, world, seed);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static Object getMode(String modeName) {
        try {
            Class<?> enumClass = Class.forName("net.minecraft.client.render.model.json.ModelTransformationMode");
            return Enum.valueOf((Class) enumClass.asSubclass(Enum.class), modeName);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void renderItem(ItemRenderer itemRenderer, LivingEntity entity, ItemStack stack, Object renderMode, boolean leftHanded, MatrixStack matrices, Object vertexConsumers, int light) {
        try {
            // find method renderItem(LivingEntity, ItemStack, Mode, boolean, MatrixStack, VertexConsumerProvider, World, int, int, int)
            for (Method m : itemRenderer.getClass().getMethods()) {
                if (!m.getName().equals("renderItem")) continue;
                Class<?>[] pts = m.getParameterTypes();
                if (pts.length == 10 && pts[0].isAssignableFrom(entity.getClass())) {
                    int overlay = OverlayTexture.DEFAULT_UV;
                    int ordinal = renderMode instanceof Enum ? ((Enum<?>) renderMode).ordinal() : 0;
                    int seed = entity.getId() + ordinal;
                    m.invoke(itemRenderer, entity, stack, renderMode, leftHanded, matrices, vertexConsumers, getEntityWorld(entity), light, overlay, seed);
                    return;
                }
                if (pts.length == 9 && pts[0].isAssignableFrom(entity.getClass())) {
                    // Some mappings have a 9-arg variant (no overlay)
                    int ordinal = renderMode instanceof Enum ? ((Enum<?>) renderMode).ordinal() : 0;
                    int seed = entity.getId() + ordinal;
                    m.invoke(itemRenderer, entity, stack, renderMode, leftHanded, matrices, vertexConsumers, getEntityWorld(entity), light, seed);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
