package free.minced.mixin.inject;

import free.minced.compat.inject.IEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Gives Entity the modern-name methods of {@link IEntity} at run time (Loom adds them at build time). */
@Mixin(Entity.class)
public abstract class EntityInject implements IEntity {
}
