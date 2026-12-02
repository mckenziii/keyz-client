package free.minced.events.impl.input;

import free.minced.events.Event;
import lombok.Getter;
import net.minecraft.world.inventory.ClickType;

@Getter
public class EventClickSlot extends Event {

    private final ClickType slotActionType;
    private final int slot, button, id;

    public EventClickSlot(ClickType slotActionType, int slot, int button, int id) {
        this.slot = slot;
        this.button = button;
        this.id = id;
        this.slotActionType = slotActionType;
    }

}
