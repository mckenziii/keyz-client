package free.minced.modules.api;

import com.google.gson.JsonObject;
import free.minced.primary.UnknownModuleException;
import free.minced.Minced;
import free.minced.modules.Module;
import free.minced.modules.impl.display.ClickGUI;
import java.util.ArrayList;
import java.util.List;

/**
 * @author jbk
 * @since 05.10.2023
 * Менеджер модулей
 */
public class ModuleManager {
    // список с модулями
    public static final List<Module> modules = new ArrayList<>();
    private static boolean initialized;

    /**
     * Every module, in click GUI order, by class name: a module that doesn't exist for this Minecraft version (its
     * class is left out of the build, e.g. totem and crystal modules on 1.8.9) is skipped.
     */
    private static final String[] MODULE_CLASSES = {
            "free.minced.modules.impl.display.hud.HUD",
            "free.minced.modules.impl.display.JoinMessage",
            "free.minced.modules.impl.display.ClickGUI",
            "free.minced.modules.impl.display.hud.impl.StaffHUD",
            "free.minced.modules.impl.display.hud.impl.KeyBinds",
            "free.minced.modules.impl.display.hud.impl.TargetHUD",
            "free.minced.modules.impl.display.hud.impl.PotionHUD",
            "free.minced.modules.impl.display.hud.impl.ArrayListMod",
            "free.minced.modules.impl.combat.Reach",
            "free.minced.modules.impl.combat.HitBox",
            "free.minced.modules.impl.combat.AntiBot",
            "free.minced.modules.impl.combat.AutoSwap",
            "free.minced.modules.impl.combat.AutoTotem",
            "free.minced.modules.impl.combat.TPAura",
            "free.minced.modules.impl.combat.BackTrack",
            "free.minced.modules.impl.combat.AutoPotion",
            "free.minced.modules.impl.combat.AutoAttack",
            "free.minced.modules.impl.combat.HeadTracking",
            "free.minced.modules.impl.crystal.AutoCrystal",
            "free.minced.modules.impl.crystal.AutoHitCrystal",
            "free.minced.modules.impl.crystal.CrystalOptimizer",
            "free.minced.modules.impl.crystal.AnchorMacro",
            "free.minced.modules.impl.crystal.SafeAnchor",
            "free.minced.modules.impl.crystal.DoubleAnchor",
            "free.minced.modules.impl.crystal.AutoDoubleHand",
            "free.minced.modules.impl.crystal.AutoInventoryTotem",
            "free.minced.modules.impl.crystal.TotemOffhand",
            "free.minced.modules.impl.crystal.HoverTotem",
            "free.minced.modules.impl.crystal.Prevent",
            "free.minced.modules.impl.crystal.AutoXP",
            "free.minced.modules.impl.combat.AttackAura",
            "free.minced.modules.impl.movement.Speed",
            "free.minced.modules.impl.movement.NoClip",
            "free.minced.modules.impl.movement.Strafe",
            "free.minced.modules.impl.movement.Flight",
            "free.minced.modules.impl.combat.Velocity",
            "free.minced.modules.impl.movement.Scaffold",
            "free.minced.modules.impl.movement.AutoSprint",
            "free.minced.modules.impl.movement.NoSlowDown",
            "free.minced.modules.impl.movement.TimerModule",
            "free.minced.modules.impl.movement.ElytraBounce",
            "free.minced.modules.impl.movement.CreativeFlight",
            "free.minced.modules.impl.misc.UnHook",
            "free.minced.modules.impl.misc.NoPush",
            "free.minced.modules.impl.movement.NoDelay",
            "free.minced.modules.impl.misc.GuiMove",
            "free.minced.modules.impl.misc.AutoTool",
            "free.minced.modules.impl.misc.FreeCam",
            "free.minced.modules.impl.misc.ItemsFix",
            "free.minced.modules.impl.misc.AutoWalk",
            "free.minced.modules.impl.misc.ItemTimer",
            "free.minced.modules.impl.misc.PingSpoof",
            "free.minced.modules.impl.misc.ElytraFix",
            "free.minced.modules.impl.misc.NoInteract",
            "free.minced.modules.impl.misc.ElytraUtils",
            "free.minced.modules.impl.misc.ClientSpoof",
            "free.minced.modules.impl.misc.NameProtect",
            "free.minced.modules.impl.misc.GlobalChatModule",
            "free.minced.modules.impl.misc.KTLeave",
            "free.minced.modules.impl.misc.MiddleClick",
            "free.minced.modules.impl.misc.ItemScroller",
            "free.minced.modules.impl.misc.Optimization",
            "free.minced.modules.impl.misc.PluginsInspector",
            "free.minced.modules.impl.misc.ContainerStealer",
            "free.minced.modules.impl.render.Trails",
            "free.minced.modules.impl.render.Arrows",
            "free.minced.modules.impl.render.NoRender",
            "free.minced.modules.impl.render.ViewModel",
            "free.minced.modules.impl.render.EntityESP",
            "free.minced.modules.impl.render.PlayerESP",
            "free.minced.modules.impl.render.MobESP",
            "free.minced.modules.impl.render.TargetESP",
            "free.minced.modules.impl.render.ItemPhysic",
            "free.minced.modules.impl.render.FullBright",
            "free.minced.modules.impl.render.CustomWorld",
            "free.minced.modules.impl.render.Trajectories",
            "free.minced.modules.impl.render.BlowParticles",
            "free.minced.modules.impl.render.WorldParticles",
            "free.minced.modules.impl.render.SwingAnimations"
    };

    /**
     * Creates every module once; later calls do nothing.
     */
    public void initModules() {
        if (initialized) return;
        initialized = true;
        for (String name : MODULE_CLASSES) {
            Class<?> type;
            try {
                type = Class.forName(name);
            } catch (ClassNotFoundException absent) {
                continue;
            }
            if (!Module.class.isAssignableFrom(type)) continue;
            try {
                addModule((Module) type.getDeclaredConstructor().newInstance());
            } catch (ReflectiveOperationException e) {
                Minced.LOGGER.error("Couldn't create module " + name, e);
            }
        }

        /* Category - Base Finding + Donut: BseFndr's modules (BseFndr is bundled in the jar) */
        if (free.minced.platform.Platform.isModLoaded("bsefndr")) {
            try {
                free.minced.bsefndr.BseFndrBridge.install(this);
            } catch (Throwable t) {
                Minced.LOGGER.warn("Couldn't add BseFndr's modules", t);
            }
        }
    }

    /**
     * Добавляет модуль в список
     *
     * @param module модуль который будет добавлен
     */
    public void addModule(Module module) {
        modules.add(module);
    }

    /**
     * Get module by class
     */
    public <T extends Module> T get(final Class<T> clazz) {
        // on Forge/NeoForge KeYZ starts after Minecraft has built its renderers, and some hooks ask for a module
        // while that happens (e.g. NoRender in the screen-overlay renderer), so the list builds itself on first use
        if (!initialized) initModules();
        return (T) modules.stream().filter(module -> module.getClass().equals(clazz)).findFirst().orElseThrow(() -> new UnknownModuleException(clazz.getSimpleName()));
    }

    public JsonObject save() {
        JsonObject json = new JsonObject();
        for (Module module : modules) {
            try {
                String moduleName = module.getName().toLowerCase().replace(" ", "");
                json.add(moduleName, module.save());
            } catch (Exception e) {
                Minced.LOGGER.error("[{}] Failed to save modules data", "MODULE-MANAGER");
                e.printStackTrace();
            }
        }
        return json;
    }

    public void load(JsonObject json) {
        for (Module module : modules) {
            // для избежания проблем с этим ебнутым говном
            try {
                String moduleName = module.getName().toLowerCase().replace(" ", "");
                if (!json.has(moduleName)) continue;
                module.load(json.getAsJsonObject(moduleName));
            } catch (Exception e) {
                Minced.LOGGER.error("[{}] Failed to load modules data", "MODULE-MANAGER");
                e.printStackTrace();
            }
        }
    }

    public static void onKeyPress(int key) {
        for (Module module : modules) {
            if (module == Minced.getInstance().getModuleHandler().get(ClickGUI.class)) continue;
            if (key == module.getKey()) {
                module.toggle();
            }
        }
    }

    public ArrayList<Module> getEnabledModules() {
        ArrayList<Module> enabledModules = new ArrayList<>();
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            enabledModules.add(module);
        }
        return enabledModules;
    }
}
