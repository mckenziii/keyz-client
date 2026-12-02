package free.minced.mixin.inject;

import free.minced.compat.inject.IInventory;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;

/** Gives PlayerInventory the modern-name methods of {@link IInventory} at run time (Loom adds them at build time). */
@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryInject implements IInventory {
}
