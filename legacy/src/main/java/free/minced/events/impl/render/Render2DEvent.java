package free.minced.events.impl.render;

import free.minced.compat.DrawContext;
import free.minced.compat.GuiMatrix;
import free.minced.events.Event;

public class Render2DEvent extends Event {
    private final GuiMatrix stack;
    private final DrawContext context;
    private final float partialTicks;

    public GuiMatrix getStack() {
        return this.stack;
    }

    public DrawContext getContext() {
        return this.context;
    }

    public float getPartialTicks() {
        return this.partialTicks;
    }

    public Render2DEvent(GuiMatrix stack, DrawContext context, float partialTicks) {
        this.stack = stack;
        this.context = context;
        this.partialTicks = partialTicks;
    }
}
