package free.minced.events.impl.input;

import free.minced.events.Event;

public class EventMouse extends Event {
    final int button;
    final int action;

    public EventMouse(int b, int action) {
        button = b;
        this.action = action;
    }

    public int getButton() {
        return this.button;
    }

    public int getAction() {
        return this.action;
    }
}
