package free.minced.crystal.event;

public interface AttackListener {
    void onAttack(AttackEvent event);

    class AttackEvent extends CancellableEvent {
    }
}
