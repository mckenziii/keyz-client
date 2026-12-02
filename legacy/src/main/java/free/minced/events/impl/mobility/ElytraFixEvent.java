package free.minced.events.impl.mobility;

import free.minced.events.Event;

public class ElytraFixEvent extends Event {
    float yaw;
    float pitch;

    public ElytraFixEvent(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public float getYaw() {
        return this.yaw;
    }

    public float getPitch() {
        return this.pitch;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
    }

    public void setPitch(float pitch) {
        this.pitch = pitch;
    }
}
