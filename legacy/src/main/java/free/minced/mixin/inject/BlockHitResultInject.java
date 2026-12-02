package free.minced.mixin.inject;

import free.minced.compat.inject.IHitResult;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/** Gives BlockHitResult the modern-name methods of {@link IHitResult} at run time (Loom adds them at build time). */
@Mixin(BlockHitResult.class)
public abstract class BlockHitResultInject implements IHitResult {
}
