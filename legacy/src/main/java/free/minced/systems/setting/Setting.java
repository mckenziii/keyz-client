package free.minced.systems.setting;

import com.google.gson.JsonElement;
import free.minced.modules.Module;
import free.minced.primary.IHolder;
import java.util.function.BooleanSupplier;

/**
 * @author jbk
 * @since 27.10.2023
 */
public abstract class Setting implements IHolder {
    /**
     * name of the setting
     */
    protected String name;
    /**
     * setting hide condition
     */
    protected BooleanSupplier hideCondition;
    /**
     * the module to which the settings will be applied
     */
    protected Module parent;

    /**
     * Setting save method
     *
     * @return element
     */
    public abstract JsonElement save();

    /**
     * Setting load method
     *
     * @param element jsonElement
     */
    public abstract void load(JsonElement element);

    /**
     * name of the setting
     */
    public String getName() {
        return this.name;
    }

    /**
     * setting hide condition
     */
    public BooleanSupplier getHideCondition() {
        return this.hideCondition;
    }

    /**
     * the module to which the settings will be applied
     */
    public Module getParent() {
        return this.parent;
    }

    /**
     * name of the setting
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * setting hide condition
     */
    public void setHideCondition(BooleanSupplier hideCondition) {
        this.hideCondition = hideCondition;
    }

    /**
     * the module to which the settings will be applied
     */
    public void setParent(Module parent) {
        this.parent = parent;
    }

    public Setting() {
    }
}
