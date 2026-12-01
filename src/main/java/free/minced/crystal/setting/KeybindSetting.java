package free.minced.crystal.setting;

import free.minced.modules.Module;
import free.minced.systems.setting.Setting;
import free.minced.systems.setting.impl.BindSetting;

/**
 * Key setting. Respect uses -1 for "no key" and 0-7 for mouse buttons; KeYZ stores no key as 0
 * and mouse buttons 1-7 the same way, so only "no key" needs translating.
 */
public final class KeybindSetting extends AbstractCrystalSetting<KeybindSetting> {
    private int key;
    private boolean listening;
    private final boolean moduleKey;
    private BindSetting handle;

    public KeybindSetting(CharSequence name, int key) {
        this(name, key, false);
    }

    public KeybindSetting(CharSequence name, int key, boolean moduleKey) {
        super(name);
        this.key = key;
        this.moduleKey = moduleKey;
    }

    @Override
    public void attach(Module parent) {
        if (handle == null) {
            handle = new BindSetting(name, parent, key < 0 ? 0 : key);
            handle.setHideCondition(hideCondition());
        }
    }

    @Override
    protected Setting handle() {
        return handle;
    }

    public int getKey() {
        int k = handle != null ? handle.getKey() : key;
        return k <= 0 ? -1 : k;
    }

    public void setKey(int key) {
        this.key = key;
        if (handle != null) handle.setKey(key < 0 ? 0 : key);
    }

    public boolean isModuleKey() {
        return moduleKey;
    }

    public boolean isListening() {
        return listening;
    }

    public void setListening(boolean listening) {
        this.listening = listening;
    }

    public void toggleListening() {
        listening = !listening;
    }
}
