package free.minced.compat;

import net.minecraft.entity.Entity;

/** How far an entity has fallen. Old versions track it on the client for every entity, so it's just the field. */
public final class FallDistance {
    private FallDistance() {
    }

    public static double of(Entity entity) {
        return entity.fallDistance;
    }
}
