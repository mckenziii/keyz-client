package free.minced.compat.inject;

import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Modern Minecraft's hit result methods on old Minecraft's one hit result class (which modern Minecraft split into
 * block and entity hits; see {@link IEntity}).
 */
public interface IHitResult {
    default BlockHitResult keyz$hit() {
        return (BlockHitResult) (Object) this;
    }

    default BlockHitResult.Type getType() { return keyz$hit().type; }
    default Vec3d getPos() { return keyz$hit().pos; }
    default Direction getSide() { return keyz$hit().direction; }
    default net.minecraft.entity.Entity getEntity() { return keyz$hit().entity; }
}
