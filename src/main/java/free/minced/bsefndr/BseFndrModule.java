package free.minced.bsefndr;

// Only where BseFndr is bundled (see stonecutter.gradle.kts); KeYZ loads this by reflection.
//? if bsefndr {

import dev.bsefndr.api.BseFndrApi.HostedModule;
import dev.bsefndr.api.BseFndrApi.HostedSetting;
import free.minced.events.Event;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.Setting;
import free.minced.systems.setting.impl.BindSetting;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.NumberSetting;
import free.minced.systems.setting.impl.StringSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * One of BseFndr's modules as a KeYZ module: on/off, keybind and saving are KeYZ's; BseFndr runs the module.
 * Its settings are KeYZ settings kept in step with BseFndr's both ways (the GUI or a loaded config changes BseFndr's
 * value; a module changing its own value shows up in the GUI). Colors are shown as #AARRGGBB text.
 * <p>
 * The annotation is only a placeholder; the real name and category come from BseFndr.
 */
@ModuleDescriptor(name = "BseFndr", category = ModuleCategory.BASE_FINDING)
public class BseFndrModule extends Module {
    private final HostedModule target;
    private final List<Link> links = new ArrayList<>();

    BseFndrModule(HostedModule target, ModuleCategory category) {
        super(target.name(), category);
        this.target = target;
        for (HostedSetting setting : target.settings()) {
            Setting keyz = create(setting);
            if (keyz != null) links.add(new Link(setting, keyz));
        }
    }

    public HostedModule getTarget() {
        return target;
    }

    public String getDescription() {
        return target.description();
    }

    private Setting create(HostedSetting s) {
        BooleanSupplier hide = () -> !s.isVisible();
        Object value = s.value();
        return switch (s.kind()) {
            case BOOLEAN -> new BooleanSetting(s.name(), this, Boolean.TRUE.equals(value), hide);
            case NUMBER -> new NumberSetting(s.name(), this, (Number) value, s.min(), s.max(), s.step(), hide);
            case MODE -> new ModeSetting(s.name(), this, String.valueOf(value), hide, s.modes().toArray(new String[0]));
            case TEXT -> new StringSetting(s.name(), this, String.valueOf(value), 256, hide);
            case COLOR -> new StringSetting(s.name(), this, toHex((Integer) value), 9, hide);
            case KEY -> new BindSetting(s.name(), this, value instanceof Integer key ? key : -1);
        };
    }

    @Override
    public void onEnable() {
        super.onEnable();
        sync(); // start with KeYZ's (saved) settings
        target.setEnabled(true);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        target.setEnabled(false);
    }

    @Override
    public void onEvent(Event event) {
    }

    /** Called every client tick by BseFndrBridge. */
    void sync() {
        for (Link link : links) link.sync();
        // BseFndr modules switch themselves off (a base finder found a base): follow that
        if (target.isEnabled() != isEnabled()) setEnabled(target.isEnabled());
    }

    // ---------------------------------------------------------------- settings in step

    private static final class Link {
        final HostedSetting bse;
        final Setting keyz;
        /** The value both sides agreed on last time, in BseFndr's form. */
        Object last;

        Link(HostedSetting bse, Setting keyz) {
            this.bse = bse;
            this.keyz = keyz;
            this.last = bse.value();
        }

        void sync() {
            Object fromKeyz = read();
            if (fromKeyz != null && !same(fromKeyz, last)) {
                // changed in KeYZ (GUI or config): BseFndr follows
                bse.setValue(fromKeyz);
                last = bse.value();
                if (!same(read(), last)) write(last); // e.g. a number BseFndr rounded to its step
            } else if (!same(bse.value(), last)) {
                // the module changed its own setting: show it in KeYZ
                last = bse.value();
                write(last);
            }
        }

        private Object read() {
            if (keyz instanceof BooleanSetting b) return b.isEnabled();
            if (keyz instanceof NumberSetting n) return n.getValue().doubleValue();
            if (keyz instanceof ModeSetting m) return m.getCurrentMode();
            if (keyz instanceof BindSetting k) return k.getKey();
            if (keyz instanceof StringSetting t) {
                return bse.kind() == HostedSetting.Kind.COLOR ? fromHex(t.getText()) : t.getText();
            }
            return null;
        }

        private void write(Object value) {
            if (value == null) return;
            if (keyz instanceof BooleanSetting b && value instanceof Boolean v) b.setEnabled(v);
            else if (keyz instanceof NumberSetting n && value instanceof Number v) n.setValue(v.doubleValue());
            else if (keyz instanceof ModeSetting m) m.setCurrentMode(String.valueOf(value));
            else if (keyz instanceof BindSetting k && value instanceof Number v) k.setKey(v.intValue());
            else if (keyz instanceof StringSetting t) {
                t.setText(bse.kind() == HostedSetting.Kind.COLOR && value instanceof Integer argb ? toHex(argb) : String.valueOf(value));
            }
        }

        private static boolean same(Object a, Object b) {
            if (a instanceof Number x && b instanceof Number y) return Math.abs(x.doubleValue() - y.doubleValue()) < 1e-9;
            return Objects.equals(a, b);
        }
    }

    private static String toHex(Integer argb) {
        return String.format(Locale.ROOT, "#%08X", argb == null ? 0xFFFFFFFF : argb);
    }

    /** "#AARRGGBB" or "#RRGGBB" to ARGB; null while the text isn't a whole color yet (someone is typing). */
    private static Integer fromHex(String text) {
        if (text == null) return null;
        String hex = text.trim().replace("#", "");
        try {
            if (hex.length() == 6) return 0xFF000000 | Integer.parseUnsignedInt(hex, 16);
            if (hex.length() == 8) return (int) Long.parseLong(hex, 16);
        } catch (NumberFormatException ignored) {
        }
        return null;
    }
}
//?}
