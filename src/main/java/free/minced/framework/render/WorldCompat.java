package free.minced.framework.render;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

public final class WorldCompat {
    private WorldCompat() {
    }

    public static World getWorld(Entity entity) {
        return entity == null ? null : entity.getEntityWorld();
    }
}
