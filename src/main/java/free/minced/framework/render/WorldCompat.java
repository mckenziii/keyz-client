package free.minced.framework.render;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class WorldCompat {
    private WorldCompat() {
    }

    public static Level getWorld(Entity entity) {
        return entity == null ? null : entity.level();
    }
}
