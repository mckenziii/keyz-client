package free.minced.bsefndr;

// Only where BseFndr is bundled (see stonecutter.gradle.kts); KeYZ loads this by reflection.
//? if bsefndr {

import dev.bsefndr.api.BseFndrApi;
import dev.bsefndr.api.BseFndrApi.HostedModule;
import free.minced.events.EventCollects;
import free.minced.events.impl.crystal.EventClientTick;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Puts BseFndr's modules into KeYZ Client (Fabric only: the BseFndr jar is bundled inside KeYZ's).
 * <ul>
 *   <li>BseFndr's "Base Finding" tab -> KeYZ's Base Finding panel (ChunkFinder, StorageESP, Xray, StashFinder,
 *       TunnelBaseFinder, RTPBaseFinder)</li>
 *   <li>its "Donut" tab -> KeYZ's Donut panel</li>
 *   <li>AutoReconnect -> Misc (SpawnerProtect uses it)</li>
 * </ul>
 * BseFndr's Flight, Freecam, FullBright, ESPs and the rest aren't added: KeYZ has its own. BseFndr runs embedded:
 * its own GUI, Left Ctrl key, HUD and config file are off, and KeYZ's global chat is the only one.
 * <p>
 * Called by name from ModuleManager.initModules (this package isn't in the Forge/NeoForge builds).
 */
public final class BseFndrBridge {
    private static final Set<String> FROM_MISC = Set.of("AutoReconnect");
    private static final List<BseFndrModule> modules = new ArrayList<>();

    private BseFndrBridge() {
    }

    public static void install(ModuleManager manager) {
        BseFndrApi.embed("KeYZ Client");
        for (HostedModule module : BseFndrApi.modules(BseFndrApi.BASE_FINDING, BseFndrApi.DONUT, BseFndrApi.MISC)) {
            ModuleCategory category;
            if (BseFndrApi.BASE_FINDING.equals(module.category())) category = ModuleCategory.BASE_FINDING;
            else if (BseFndrApi.DONUT.equals(module.category())) category = ModuleCategory.DONUT;
            else if (FROM_MISC.contains(module.name())) category = ModuleCategory.MISC;
            else continue;
            BseFndrModule wrapper = new BseFndrModule(module, category);
            manager.addModule(wrapper);
            modules.add(wrapper);
        }
        // a BseFndr module throwing shows up like a KeYZ module throwing (log + self-test report)
        BseFndrApi.onModuleError((name, error) -> modules.stream().filter(m -> m.getName().equals(name)).findFirst()
                .ifPresent(m -> free.minced.selftest.SelfTest.reportError(m, "BseFndr event", error)));
        // every client tick (also on menus, for AutoReconnect): settings and on/off kept in step
        EventCollects.registerListener(event -> {
            if (event instanceof EventClientTick) {
                for (BseFndrModule module : modules) module.sync();
            }
        });
    }

    public static List<BseFndrModule> modules() {
        return modules;
    }

    /** KeYZ's self-test (by name, since this class is Fabric-only): the modules are there and follow KeYZ both ways. */
    public static List<String> selfTest() {
        List<String> out = new ArrayList<>();
        long baseFinding = modules.stream().filter(m -> m.getModuleCategory() == ModuleCategory.BASE_FINDING).count();
        long donut = modules.stream().filter(m -> m.getModuleCategory() == ModuleCategory.DONUT).count();
        out.add(line(BseFndrApi.isEmbedded() && "KeYZ Client".equals(BseFndrApi.host()), "BseFndr runs embedded in KeYZ (no own GUI/HUD/keys)"));
        out.add(line(baseFinding == 6, "Base Finding panel has BseFndr's 6 modules (" + baseFinding + ": "
                + String.join(", ", modules.stream().filter(m -> m.getModuleCategory() == ModuleCategory.BASE_FINDING).map(m -> m.getName()).toList()) + ")"));
        out.add(line(donut == 14, "Donut panel has BseFndr's 14 Donut modules (" + donut + ")"));
        out.add(line(modules.stream().anyMatch(m -> m.getName().equals("AutoReconnect") && m.getModuleCategory() == ModuleCategory.MISC),
                "AutoReconnect is in Misc"));

        BseFndrModule stash = modules.stream().filter(m -> m.getName().equals("StashFinder")).findFirst().orElse(null);
        if (stash == null) {
            out.add("FAIL  StashFinder missing");
            return out;
        }
        stash.setEnabled(true);
        out.add(line(stash.getTarget().isEnabled(), "turning StashFinder on in KeYZ turns BseFndr's on"));
        free.minced.systems.setting.impl.NumberSetting min = (free.minced.systems.setting.impl.NumberSetting) stash.getSettings().stream()
                .filter(s -> s.getName().equals("Min Storage")).findFirst().orElse(null);
        Object before = setting(stash, "Min Storage");
        if (min != null) min.setValue(20.0);
        stash.sync();
        out.add(line(Double.valueOf(20.0).equals(setting(stash, "Min Storage")), "a KeYZ setting change reaches BseFndr (Min Storage " + before + " -> " + setting(stash, "Min Storage") + ")"));
        stash.getTarget().settings().stream().filter(s -> s.name().equals("Min Storage")).findFirst().ifPresent(s -> s.setValue(12.0));
        stash.sync();
        out.add(line(min != null && min.getValue().doubleValue() == 12.0, "BseFndr changing its own setting shows in KeYZ (" + (min == null ? null : min.getValue()) + ")"));
        stash.getTarget().setEnabled(false); // like a base finder switching itself off
        stash.sync();
        out.add(line(!stash.isEnabled(), "a BseFndr module switching itself off switches off in KeYZ"));
        if (min != null) min.setValue(8.0);
        stash.sync();
        return out;
    }

    private static Object setting(BseFndrModule module, String name) {
        return module.getTarget().settings().stream().filter(s -> s.name().equals(name)).findFirst().map(s -> s.value()).orElse(null);
    }

    private static String line(boolean ok, String what) {
        return (ok ? "PASS  " : "FAIL  ") + what;
    }
}
//?}
