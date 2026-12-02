package free.minced.compat.inject;

import java.util.Optional;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Modern Minecraft's Box methods on old Minecraft (see {@link IEntity}). */
public interface IBox {
    default Box keyz$box() {
        return (Box) (Object) this;
    }

    default double getXLength() { return keyz$box().maxX - keyz$box().minX; }
    default double getYLength() { return keyz$box().maxY - keyz$box().minY; }
    default double getZLength() { return keyz$box().maxZ - keyz$box().minZ; }

    default double getMin(Direction.Axis axis) {
        return axis == Direction.Axis.X ? keyz$box().minX : axis == Direction.Axis.Y ? keyz$box().minY : keyz$box().minZ;
    }

    default double getMax(Direction.Axis axis) {
        return axis == Direction.Axis.X ? keyz$box().maxX : axis == Direction.Axis.Y ? keyz$box().maxY : keyz$box().maxZ;
    }

    //? if <1.12 {
    /*default Vec3d getCenter() {
        return new Vec3d((keyz$box().minX + keyz$box().maxX) / 2.0, (keyz$box().minY + keyz$box().maxY) / 2.0, (keyz$box().minZ + keyz$box().maxZ) / 2.0);
    }
    *///?}

    /** Where the segment from {@code from} to {@code to} first enters this box, if it does. */
    default Optional<Vec3d> raycast(Vec3d from, Vec3d to) {
        BlockHitResult hit = keyz$box().method_585(from, to);
        return hit == null ? Optional.empty() : Optional.of(hit.pos);
    }
}
