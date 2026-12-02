package free.minced.compat;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Modern Minecraft's option object (SimpleOption), over one of old Minecraft's plain option fields. */
public final class Option<T> {
    private final Supplier<T> getter;
    private final Consumer<T> setter;

    public Option(Supplier<T> getter, Consumer<T> setter) {
        this.getter = getter;
        this.setter = setter;
    }

    public T getValue() {
        return this.getter.get();
    }

    public void setValue(T value) {
        this.setter.accept(value);
    }
}
