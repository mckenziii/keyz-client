package free.minced.compat.inject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/** Modern Minecraft's World methods on old Minecraft (see {@link IEntity}). */
public interface IWorld {
    default World keyz$world() {
        return (World) (Object) this;
    }

    /** Every loaded entity (a copy, safe to keep while the world changes). */
    default Iterable<Entity> getEntities() { return new ArrayList<>(keyz$world().loadedEntities); }

    default List<? extends PlayerEntity> getPlayers() { return keyz$world().playerEntities; }

    default List<Entity> getOtherEntities(Entity except, Box box) { return keyz$world().getEntitiesIn(except, box); }

    default List<Entity> getOtherEntities(Entity except, Box box, Predicate<? super Entity> predicate) {
        return keyz$world().getEntitiesIn(except, box, predicate == null ? null : predicate::test);
    }

    default Chunk getWorldChunk(BlockPos pos) { return keyz$world().getChunk(pos); }

    default net.minecraft.world.Difficulty getDifficulty() { return keyz$world().getGlobalDifficulty(); }

    default int getBottomY() { return 0; }

    default int getTopY() { return 256; }
}
