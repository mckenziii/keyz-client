package free.minced.framework.render;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import java.lang.reflect.Field;

public final class WorldCompat {
    private static Field worldField;

    static {
        try {
            for (Field f : Entity.class.getDeclaredFields()) {
                if (World.class.isAssignableFrom(f.getType())) {
                    worldField = f;
                    worldField.setAccessible(true);
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static World getWorld(Entity entity) {
        if (worldField != null) {
            try {
                return (World) worldField.get(entity);
            } catch (Throwable ignored) {}
        }
        return null;
    }
}
