package free.minced.mixin.inject;

import free.minced.compat.inject.IPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Gives PlayerEntity the modern-name methods of {@link IPlayerEntity} at run time (Loom adds them at build time). */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityInject implements IPlayerEntity {
}
