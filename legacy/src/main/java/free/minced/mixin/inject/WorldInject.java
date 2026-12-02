package free.minced.mixin.inject;

import free.minced.compat.inject.IWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

/** Gives World the modern-name methods of {@link IWorld} at run time (Loom adds them at build time). */
@Mixin(World.class)
public abstract class WorldInject implements IWorld {
}
