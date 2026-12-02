package free.minced.mixin.inject;

import free.minced.compat.inject.ILivingEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Gives LivingEntity the modern-name methods of {@link ILivingEntity} at run time (Loom adds them at build time). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityInject implements ILivingEntity {
}
