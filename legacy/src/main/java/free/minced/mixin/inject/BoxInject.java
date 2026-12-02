package free.minced.mixin.inject;

import free.minced.compat.inject.IBox;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;

/** Gives Box the modern-name methods of {@link IBox} at run time (Loom adds them at build time). */
@Mixin(Box.class)
public abstract class BoxInject implements IBox {
}
