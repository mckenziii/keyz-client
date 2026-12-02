package free.minced.systems.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import free.minced.modules.Module;
import free.minced.systems.setting.Setting;

/**
 * @author jbk
 * @since 27.10.2023
 */
public class BindSetting extends Setting {
    private int key;

    /**
     * Constructor
     *
     * @param name         name of the setting
     * @param parent       the module to which the settings will be applied
     */
    public BindSetting(String name, Module parent, int defaultKey) {
        this.parent = parent;
        this.name = name;
        this.key = defaultKey;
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
        return new JsonPrimitive(key);
    }

    /**
     * Setting load method
     *
     * @param element jsonElement
     */
    @Override
    public void load(JsonElement element) {
        setKey(element.getAsInt()); // меняем кнопку
    }

    public int getKey() {
        return this.key;
    }

    public void setKey(int key) {
        this.key = key;
    }
}
