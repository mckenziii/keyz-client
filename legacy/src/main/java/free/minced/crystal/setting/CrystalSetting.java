package free.minced.crystal.setting;

import free.minced.modules.Module;

/**
 * Respect-style setting. It is declared as a field before the module exists and becomes a real
 * KeYZ setting (shown in the ClickGUI, saved in configs) once the module adds it with addSettings.
 */
public interface CrystalSetting {
    void attach(Module parent);
}
