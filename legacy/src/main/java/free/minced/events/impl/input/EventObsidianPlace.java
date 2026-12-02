package free.minced.events.impl.input;

import free.minced.events.Event;
import net.minecraft.util.math.BlockPos;

public class EventObsidianPlace extends Event {
    private final BlockPos pos;

    public EventObsidianPlace(BlockPos pos) {
        this.pos = pos;
    }

    public BlockPos getPos() {
        return this.pos;
    }
}
