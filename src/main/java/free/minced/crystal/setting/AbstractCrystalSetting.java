package free.minced.crystal.setting;

import free.minced.systems.setting.Setting;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

@SuppressWarnings("unchecked")
abstract class AbstractCrystalSetting<S extends AbstractCrystalSetting<S>> implements CrystalSetting {
    protected final String name;
    protected CharSequence description;
    protected Supplier<Boolean> visibility;

    AbstractCrystalSetting(CharSequence name) {
        this.name = name.toString();
    }

    public CharSequence getName() {
        return name;
    }

    public CharSequence getDescription() {
        return description;
    }

    public S setDescription(CharSequence description) {
        this.description = description;
        return (S) this;
    }

    public S setVisible(Supplier<Boolean> visibility) {
        this.visibility = visibility;
        Setting handle = handle();
        if (handle != null) handle.setHideCondition(hideCondition());
        return (S) this;
    }

    public boolean isVisible() {
        return visibility == null || visibility.get();
    }

    protected BooleanSupplier hideCondition() {
        return visibility == null ? null : () -> !visibility.get();
    }

    protected abstract Setting handle();
}
