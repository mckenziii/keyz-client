package free.minced.systems.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import free.minced.modules.Module;
import free.minced.systems.setting.Setting;
import java.util.function.BooleanSupplier;

/**
 * @author jbk
 * @since 27.10.2023
 */
public class NumberSetting extends Setting {
    private Number min;
    private Number max;
    private Number step;
    private Number value;

    /**
     * Constructor
     *
     * @param name         name of the setting
     * @param parent       the module to which the settings will be applied
     * @param defaultValue default slider value
     * @param max          max slider value
     * @param min          min slider value
     * @param step         slider step
     */
    public NumberSetting(String name, Module parent, Number defaultValue, Number min, Number max, Number step) {
        this.name = name;
        this.parent = parent;
        this.step = step;
        this.min = min;
        this.max = max;
        this.value = defaultValue;
        // регестрируем настройку
        parent.getSettings().add(this);
    }

    public NumberSetting(String name, Module parent, Number defaultValue, Number min, Number max, Number step, BooleanSupplier hideCondition) {
        this.name = name;
        this.parent = parent;
        this.step = step;
        this.min = min;
        this.max = max;
        this.value = defaultValue;
        this.hideCondition = hideCondition;
        // регестрируем настройку
        parent.getSettings().add(this);
    }

    /**
     * Setting save method
     *
     * @return element
     */
    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    /**
     * Setting load method
     *
     * @param element jsonElement
     */
    @Override
    public void load(JsonElement element) {
        setValue(element.getAsNumber());
    }

    public Number getMin() {
        return this.min;
    }

    public Number getMax() {
        return this.max;
    }

    public Number getStep() {
        return this.step;
    }

    public Number getValue() {
        return this.value;
    }

    public void setMin(Number min) {
        this.min = min;
    }

    public void setMax(Number max) {
        this.max = max;
    }

    public void setStep(Number step) {
        this.step = step;
    }

    public void setValue(Number value) {
        this.value = value;
    }
}
