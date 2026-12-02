package free.minced.mixin.inject;

import free.minced.compat.inject.IStatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;

/** Gives StatusEffectInstance the modern-name methods of {@link IStatusEffectInstance} at run time (Loom adds them at build time). */
@Mixin(StatusEffectInstance.class)
public abstract class StatusEffectInstanceInject implements IStatusEffectInstance {
}
