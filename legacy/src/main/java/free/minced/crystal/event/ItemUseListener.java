package free.minced.crystal.event;

public interface ItemUseListener {
    void onItemUse(ItemUseEvent event);

    class ItemUseEvent extends CancellableEvent {
    }
}
