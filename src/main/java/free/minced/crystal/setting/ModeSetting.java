package free.minced.crystal.setting;

import free.minced.modules.Module;
import free.minced.systems.setting.Setting;

import java.util.Arrays;
import java.util.List;

/** Enum backed mode setting, shown in KeYZ as a normal mode dropdown with the enum constant names. */
public final class ModeSetting<T extends Enum<T>> extends AbstractCrystalSetting<ModeSetting<T>> {
    private final List<T> values;
    private T mode;
    private free.minced.systems.setting.impl.ModeSetting handle;

    public ModeSetting(CharSequence name, T defaultValue, Class<T> type) {
        super(name);
        this.values = Arrays.asList(type != null ? type.getEnumConstants() : defaultValue.getDeclaringClass().getEnumConstants());
        this.mode = defaultValue;
    }

    @Override
    public void attach(Module parent) {
        if (handle == null) {
            String[] names = values.stream().map(Enum::name).toArray(String[]::new);
            handle = new free.minced.systems.setting.impl.ModeSetting(name, parent, mode.name(), hideCondition(), names);
        }
    }

    @Override
    protected Setting handle() {
        return handle;
    }

    public T getMode() {
        if (handle != null) {
            for (T value : values) {
                if (handle.is(value.name())) return value;
            }
        }
        return mode;
    }

    public void setMode(T mode) {
        this.mode = mode;
        if (handle != null) handle.setCurrentMode(mode.name());
    }

    public int getModeIndex() {
        return values.indexOf(getMode());
    }

    public void setModeIndex(int index) {
        setMode(values.get(Math.max(0, Math.min(values.size() - 1, index))));
    }

    public void cycle() {
        setModeIndex((getModeIndex() + 1) % values.size());
    }

    public boolean isMode(T mode) {
        return getMode() == mode;
    }
}
