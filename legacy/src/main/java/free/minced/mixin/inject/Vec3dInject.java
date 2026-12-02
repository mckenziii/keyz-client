package free.minced.mixin.inject;

import free.minced.compat.inject.IVec3d;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;

/** Gives Vec3d the modern-name methods of {@link IVec3d} at run time (Loom adds them at build time). */
@Mixin(Vec3d.class)
public abstract class Vec3dInject implements IVec3d {
}
