package free.minced.mixin.inject;

import free.minced.compat.inject.IItemStack;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Gives ItemStack the modern-name methods of {@link IItemStack} at run time (Loom adds them at build time). */
@Mixin(ItemStack.class)
public abstract class ItemStackInject implements IItemStack {
}
