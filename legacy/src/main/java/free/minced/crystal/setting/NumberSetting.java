package free.minced.crystal.setting;

import free.minced.modules.Module;
import free.minced.systems.setting.Setting;

public final class NumberSetting extends AbstractCrystalSetting<NumberSetting> {
    private final double min, max, increment, defaultValue;
    private double value;
    private free.minced.systems.setting.impl.NumberSetting handle;

    public NumberSetting(CharSequence name, double min, double max, double value, double increment) {
        super(name);
        this.min = min;
        this.max = max;
        this.increment = increment;
        this.defaultValue = value;
        this.value = value;
    }

    @Override
    public void attach(Module parent) {
        if (handle == null) {
            handle = new free.minced.systems.setting.impl.NumberSetting(name, parent, value, min, max, increment, hideCondition());
        }
    }

    @Override
    protected Setting handle() {
        return handle;
    }

    public double getValue() {
        return handle != null ? handle.getValue().doubleValue() : value;
    }

    public void setValue(double value) {
        double precision = 1.0 / increment;
        double v = Math.round(Math.max(min, Math.min(max, value)) * precision) / precision;
        this.value = v;
        if (handle != null) handle.setValue(v);
    }

    public int getValueInt() {
        return (int) getValue();
    }

    public float getValueFloat() {
        return (float) getValue();
    }

    public long getValueLong() {
        return (long) getValue();
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getIncrement() {
        return increment;
    }

    public double getOriginalValue() {
        return defaultValue;
    }
}
