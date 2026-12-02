package free.minced.events.impl.render;

import free.minced.events.Event;
import free.minced.compat.MatrixStack;
import net.minecraft.item.ItemStack;
//? if >=1.12 {
import net.minecraft.util.Hand;
//?}

/** A held item about to be drawn in first person; {@link #getStack()} transforms it. 1.8 has one hand. */
public class EventHeldItemRenderer extends Event {
    //? if >=1.12 {
    private final Hand hand;
    //?}
    private final ItemStack item;
    private final float ep;
    private final MatrixStack stack;

    //? if >=1.12 {
    public EventHeldItemRenderer(Hand hand, ItemStack item, float equipProgress, MatrixStack stack) {
        this.hand = hand;
    //?} else {
    /*public EventHeldItemRenderer(ItemStack item, float equipProgress, MatrixStack stack) {
    *///?}
        this.item = item;
        this.ep = equipProgress;
        this.stack = stack;
    }

    //? if >=1.12 {
    public Hand getHand() {
        return this.hand;
    }
    //?}

    public ItemStack getItem() {
        return this.item;
    }

    public float getEp() {
        return this.ep;
    }

    public MatrixStack getStack() {
        return this.stack;
    }
}
