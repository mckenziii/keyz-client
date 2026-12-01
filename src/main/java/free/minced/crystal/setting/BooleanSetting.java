package free.minced.crystal.setting;

import free.minced.modules.Module;
import free.minced.systems.setting.Setting;

public final class BooleanSetting extends AbstractCrystalSetting<BooleanSetting> {
    private final boolean defaultValue;
    private boolean value;
    private free.minced.systems.setting.impl.BooleanSetting handle;

    public BooleanSetting(CharSequence name, boolean value) {
        super(name);
        this.defaultValue = value;
        this.value = value;
    }

    @Override
    public void attach(Module parent) {
        if (handle == null) handle = new free.minced.systems.setting.impl.BooleanSetting(name, parent, value, hideCondition());
    }

    @Override
    protected Setting handle() {
        return handle;
    }

    public boolean getValue() {
        return handle != null ? handle.isEnabled() : value;
    }

    public void setValue(boolean value) {
        this.value = value;
        if (handle != null) handle.setEnabled(value);
    }

    public void toggle() {
        setValue(!getValue());
    }

    public boolean getOriginalValue() {
        return defaultValue;
    }
}
