package free.minced.bsefndr;

import dev.bsefndr.api.BseFndrApi;
import dev.bsefndr.api.BseFndrApi.HostedModule;
import free.minced.compat.J8;
import free.minced.events.EventCollects;
import free.minced.events.impl.crystal.EventClientTick;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleManager;
import free.minced.systems.setting.impl.NumberSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Puts BseFndr's modules into KeYZ Client on 1.8.9 / 1.12.2, like the modern versions do (the BseFndr jar for this
 * Minecraft version is bundled inside KeYZ's).
 * <ul>
 *   <li>BseFndr's "Base Finding" tab -> KeYZ's Base Finding panel (ChunkFinder, StorageESP, Xray, StashFinder,
 *       TunnelBaseFinder, RTPBaseFinder)</li>
 *   <li>its "Donut" tab -> KeYZ's Donut panel (without the modules BseFndr can't have on this version:
 *       LegitTridentFly needs tridents (1.13), AutoShulker shulker boxes (1.11, so not on 1.8.9))</li>
 *   <li>AutoReconnect -> Misc (SpawnerProtect uses it)</li>
 * </ul>
 * BseFndr's Flight, Freecam, FullBright, ESPs and the rest aren't added: KeYZ has its own. BseFndr runs embedded:
 * its own GUI, Left Ctrl key, HUD and config file are off, and KeYZ's global chat is the only one.
 * <p>
 * Called from ModuleManager.initModules.
 */
public final class BseFndrBridge {
    private static final Set<String> FROM_MISC = J8.setOf("AutoReconnect");
    /** BseFndr's Donut modules on the modern versions that can't exist on this one. */
    //? if >=1.12 {
    private static final List<String> NOT_ON_THIS_VERSION = J8.listOf("LegitTridentFly");
    //?} else
    /*private static final List<String> NOT_ON_THIS_VERSION = J8.listOf("LegitTridentFly", "AutoShulker");*/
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

    /** KeYZ's self-test: the modules are there and follow KeYZ both ways. */
    public static List<String> selfTest() {
        List<String> out = new ArrayList<>();
        List<String> baseFinding = names(ModuleCategory.BASE_FINDING);
        List<String> donut = names(ModuleCategory.DONUT);
        int expectedDonut = 14 - NOT_ON_THIS_VERSION.size(); // 14 on the modern versions
        out.add(line(BseFndrApi.isEmbedded() && "KeYZ Client".equals(BseFndrApi.host()), "BseFndr runs embedded in KeYZ (no own GUI/HUD/keys)"));
        out.add(line(baseFinding.size() == 6, "Base Finding panel has BseFndr's 6 modules (" + baseFinding.size() + ": "
                + String.join(", ", baseFinding) + ")"));
        out.add(line(donut.size() == expectedDonut, "Donut panel has BseFndr's " + expectedDonut + " Donut modules for this version ("
                + donut.size() + ": " + String.join(", ", donut) + ")"));
        boolean noneMissing = true;
        for (String name : NOT_ON_THIS_VERSION) {
            if (donut.contains(name)) noneMissing = false;
        }
        out.add(line(noneMissing, "modules BseFndr can't have on this version are left out (" + String.join(", ", NOT_ON_THIS_VERSION) + ")"));
        int offered = BseFndrApi.modules(BseFndrApi.BASE_FINDING, BseFndrApi.DONUT).size();
        out.add(line(offered == baseFinding.size() + donut.size(), "every Base Finding / Donut module BseFndr has here is in KeYZ ("
                + (baseFinding.size() + donut.size()) + " of " + offered + ")"));
        out.add(line(modules.stream().anyMatch(m -> m.getName().equals("AutoReconnect") && m.getModuleCategory() == ModuleCategory.MISC),
                "AutoReconnect is in Misc"));

        BseFndrModule stash = modules.stream().filter(m -> m.getName().equals("StashFinder")).findFirst().orElse(null);
        if (stash == null) {
            out.add("FAIL  StashFinder missing");
            return out;
        }
        stash.setEnabled(true);
        out.add(line(stash.getTarget().isEnabled(), "turning StashFinder on in KeYZ turns BseFndr's on"));
        NumberSetting min = (NumberSetting) stash.getSettings().stream()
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

    /**
     * BseFndr's own global chat stays off next to KeYZ's (KeYZ is installed, since BseFndr is inside it): one
     * connection per game, and ",message" is sent by KeYZ only.
     */
    public static List<String> globalChatCheck() {
        List<String> out = new ArrayList<>();
        out.add(line(dev.bsefndr.globalchat.GlobalChat.keyzClientPresent() && !dev.bsefndr.globalchat.GlobalChat.handlesChatInput(),
                "BseFndr leaves \",message\" to KeYZ's global chat"));
        out.add(line(!dev.bsefndr.globalchat.GlobalChat.get().isConnected(),
                "BseFndr's own global chat connection is off (KeYZ's is the only one)"));
        return out;
    }

    private static List<String> names(ModuleCategory category) {
        return modules.stream().filter(m -> m.getModuleCategory() == category).map(m -> m.getName()).collect(Collectors.toList());
    }

    private static Object setting(BseFndrModule module, String name) {
        return module.getTarget().settings().stream().filter(s -> s.name().equals(name)).findFirst().map(s -> s.value()).orElse(null);
    }

    private static String line(boolean ok, String what) {
        return (ok ? "PASS  " : "FAIL  ") + what;
    }
}
