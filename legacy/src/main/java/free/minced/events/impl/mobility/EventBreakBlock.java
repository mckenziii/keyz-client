package free.minced.events.impl.mobility;

import free.minced.events.Event;
import net.minecraft.util.math.BlockPos;

public class EventBreakBlock extends Event {
    private final BlockPos bp;

    public EventBreakBlock(BlockPos bp) {
        this.bp = bp;
    }

    public BlockPos getPos() {
        return bp;
    }
}
