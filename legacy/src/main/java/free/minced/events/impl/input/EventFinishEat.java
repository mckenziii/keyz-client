package free.minced.events.impl.input;

import free.minced.events.Event;
import net.minecraft.item.Item;

public class EventFinishEat extends Event {
    private final Item item;

    public Item getItem() {
        return this.item;
    }

    public EventFinishEat(Item item) {
        this.item = item;
    }
}
