package free.minced.events.impl.mobility;

import net.minecraft.util.math.Vec3d;
import free.minced.events.Event;

public class EventPlayerTravel extends Event {
    private final Vec3d mVec;
    private final boolean pre;

    public EventPlayerTravel(Vec3d mVec, boolean pre) {
        this.mVec = mVec;
        this.pre = pre;
    }

    public Vec3d getMVec() {
        return this.mVec;
    }

    public boolean isPre() {
        return this.pre;
    }
}
