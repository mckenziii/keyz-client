package free.minced.events;

public class Event {
    private String name;
    private boolean cancel;

    public String getName() {
        return this.name;
    }

    public boolean isCancel() {
        return this.cancel;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCancel(boolean cancel) {
        this.cancel = cancel;
    }
}
