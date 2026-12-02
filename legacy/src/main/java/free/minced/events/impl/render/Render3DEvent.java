package free.minced.events.impl.render;

import free.minced.compat.MatrixStack;
import free.minced.events.Event;

public class Render3DEvent extends Event {
    private final MatrixStack stack;
    private final float partialTicks;

    public MatrixStack getStack() {
        return this.stack;
    }

    public float getPartialTicks() {
        return this.partialTicks;
    }

    public Render3DEvent(MatrixStack stack, float partialTicks) {
        this.stack = stack;
        this.partialTicks = partialTicks;
    }
}
