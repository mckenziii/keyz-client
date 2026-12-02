package free.minced.crystal.event;

public interface BlockBreakingListener {
    void onBlockBreaking(BlockBreakingEvent event);

    class BlockBreakingEvent extends CancellableEvent {
    }
}
