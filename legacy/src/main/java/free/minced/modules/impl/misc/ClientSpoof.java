package free.minced.modules.impl.misc;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.StringSetting;

/** Tells servers another client brand (the "MC|Brand" the game sends on join); the hook is free.minced.mixin.misc.MixinClientBrandRetriever. */
@ModuleDescriptor(name = "ClientSpoof", category = ModuleCategory.MISC)
public class ClientSpoof extends Module {
    public final ModeSetting mode = new ModeSetting("Mode",  this, "Vanilla",  "Vanilla", "Lunar1_20_4", "Lunar1_20_1", "Custom");
    private final StringSetting name = new StringSetting("Message", this, "KeYZ Client", 12, () -> !mode.is("Custom"));

    /** The brand to send instead of the game's own, or null (off, or KeYZ hasn't started: the game asks early). */
    public static String spoofedBrand() {
        ClientSpoof module = MiscHooks.module(ClientSpoof.class);
        return module != null && module.isEnabled() ? module.getClientName() : null;
    }

    public String getClientName() {
        switch (mode.getCurrentMode()) {
            case "Vanilla" -> {
                return "vanilla";
            }
            case "Lunar1_20_4" -> {
                return "lunarclient:1.21.4";
            }
            case "Lunar1_20_1" -> {
                return "lunarclient:1.20.1";
            }
            case "Custom" -> {
                return name.getText();
            }
            default ->
            {
                return null;
            }
        }
    }
}
