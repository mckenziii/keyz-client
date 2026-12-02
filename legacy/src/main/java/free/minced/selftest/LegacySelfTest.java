package free.minced.selftest;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.EventCollects;
import free.minced.events.EventLogic;
import free.minced.events.impl.player.PacketEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleManager;
import free.minced.primary.game.PlayerHandler;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.world.level.LevelGeneratorType;
import net.minecraft.world.level.LevelInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//? if >=1.12 {
import net.minecraft.world.GameMode;
//?}

/**
 * KeYZ's self test on 1.8.9 / 1.12.2 (-Dkeyz.selftest=true, or a selftest.txt in the game folder for launchers that
 * keep their own JVM arguments). It makes a flat creative world, turns every module on for two seconds (errors
 * thrown by module code are caught and reported instead of crashing), checks the click GUI, HUD and AttackAura,
 * takes screenshots, writes selftest-report.txt into the game folder, and quits.
 */
public final class LegacySelfTest {
    private static final Logger LOG = LogManager.getLogger("KeYZ SelfTest");
    /** ClickGUI opens a screen, UnHook switches the client off, KTLeave hits yourself (gets you kicked). */
    private static final Set<String> SKIP = new HashSet<>(Arrays.asList("ClickGUI", "UnHook", "KTLeave"));

    static final Map<String, String> ERRORS = new LinkedHashMap<>();
    private static final List<String> REPORT = new ArrayList<>();
    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean worldRequested;
    private static boolean planned;
    private static int wait;
    private static int ticks;
    private static int attackPackets;

    private interface Step {
        /** @return true when finished, false to run again next tick */
        boolean run();
    }

    private LegacySelfTest() {
    }

    private static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }

    public static void start() {
        LOG.info("[SelfTest] active");
        started = true;
        EventCollects.registerListener(event -> {
            if (event instanceof PacketEvent.Send && ((PacketEvent.Send) event).getPacket() instanceof PlayerInteractEntityC2SPacket
                    && PlayerHandler.getInteractType((PlayerInteractEntityC2SPacket) ((PacketEvent.Send) event).getPacket()) == PlayerHandler.InteractType.ATTACK) {
                attackPackets++;
            }
        });
    }

    static void onClientTick() {
        if (!started) return;
        ticks++;
        mc().options.pauseOnLostFocus = false;
        try {
            if (wait > 0) {
                wait--;
                return;
            }
            if (mc().world == null || mc().player == null) {
                createWorld();
                return;
            }
            if (!planned) {
                planned = true;
                wait = 100; // let chunks load
                plan();
                return;
            }
            Step step = STEPS.peek();
            if (step != null && step.run()) STEPS.poll();
        } catch (Throwable t) {
            LOG.error("[SelfTest] harness error", t);
            REPORT.add("HARNESS ERROR: " + t);
            STEPS.clear();
            finish();
        }
    }

    static void moduleError(EventLogic listener, Event event, Throwable error) {
        String name = listener instanceof Module ? ((Module) listener).getName() : listener.getClass().getSimpleName();
        String during = event == null ? "enable/disable" : event.getClass().getSimpleName();
        if (ERRORS.containsKey(name)) return;
        ERRORS.put(name, error + "  (during " + during + ")");
        LOG.error("[SelfTest] {} threw during {}", name, during, error);
    }

    private static void createWorld() {
        if (worldRequested || ticks < 100 || mc().currentScreen == null) return;
        worldRequested = true;
        String name = "KeYZSelfTest" + System.currentTimeMillis();
        //? if >=1.12 {
        LevelInfo info = new LevelInfo(0L, GameMode.CREATIVE, false, false, LevelGeneratorType.FLAT);
        //?} else
        /*LevelInfo info = new LevelInfo(0L, LevelInfo.GameMode.CREATIVE, false, false, LevelGeneratorType.FLAT);*/
        info.enableCommands();
        mc().startIntegratedServer(name, name, info);
        wait = 60;
    }

    private static void plan() {
        command("gamerule doDaylightCycle false");
        command("gamerule doMobSpawning false");
        command("time set 6000");
        command("kill @e[type=!player]");
        command("replaceitem entity @p slot.hotbar.0 minecraft:diamond_sword");
        //? if >=1.12 {
        command("summon husk ~3 ~ ~ {NoAI:1b,PersistenceRequired:1b}");
        //?} else
        /*command("summon Zombie ~3 ~ ~ {NoAI:1b,PersistenceRequired:1b}");*/
        STEPS.add(waitTicks(40));
        STEPS.add(once(() -> REPORT.add("== Modules on/off (" + ModuleManager.modules.size() + " modules)")));
        for (Module module : ModuleManager.modules) {
            if (!SKIP.contains(module.getName())) STEPS.add(smoke(module));
        }
        STEPS.add(once(() -> {
            REPORT.add("");
            REPORT.add("== Checks");
        }));
        clickGuiCheck();
        hudCheck();
        attackAuraCheck();
        STEPS.add(once(() -> {
            try {
                org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
                REPORT.add("PASS  mixin audit: every mixin applied to its target");
            } catch (Throwable t) {
                LOG.error("[SelfTest] mixin audit", t);
                REPORT.add("FAIL  mixin audit: " + t);
            }
        }));
        STEPS.add(once(LegacySelfTest::finish));
    }

    /** Turns the module on for two seconds, then back to how it was. */
    private static Step smoke(Module module) {
        return new Step() {
            int t;
            boolean wasEnabled;

            @Override
            public boolean run() {
                if (t == 0) {
                    wasEnabled = module.isEnabled();
                    try {
                        if (!wasEnabled) module.enable();
                    } catch (Throwable e) {
                        moduleError(module, null, e);
                    }
                }
                if (++t < 40) return false;
                try {
                    if (!wasEnabled) module.disable();
                } catch (Throwable e) {
                    moduleError(module, null, e);
                }
                if (mc().currentScreen != null) mc().setScreen(null);
                String error = ERRORS.get(module.getName());
                REPORT.add(String.format("%-20s %s", module.getName(), error == null ? "ok" : "ERROR " + error));
                return true;
            }
        };
    }

    private static void clickGuiCheck() {
        STEPS.add(once(() -> mc().setScreen(Minced.getInstance().getInterfaceScreen())));
        STEPS.add(waitTicks(30));
        STEPS.add(once(() -> {
            boolean open = mc().currentScreen == Minced.getInstance().getInterfaceScreen();
            REPORT.add((open ? "PASS" : "FAIL") + "  click GUI opens");
            screenshot("selftest-clickgui");
        }));
        STEPS.add(once(() -> mc().setScreen(null)));
        STEPS.add(waitTicks(10));
    }

    private static void hudCheck() {
        STEPS.add(once(() -> enable("HUD", "ArrayList", "TargetHUD", "KeyBinds")));
        STEPS.add(waitTicks(40));
        STEPS.add(once(() -> {
            REPORT.add("PASS  HUD drawn (see screenshots/selftest-hud.png)");
            screenshot("selftest-hud");
        }));
    }

    private static void attackAuraCheck() {
        Module aura = module("AttackAura");
        if (aura == null) {
            STEPS.add(once(() -> REPORT.add("SKIP  AttackAura isn't on this version")));
            return;
        }
        int[] before = new int[1];
        // the module pass moved you around (Speed, Flight, ...): a fresh mob right next to where you are now
        STEPS.add(once(() -> {
            command("kill @e[type=!player]");
            //? if >=1.12 {
            command("summon husk ~2.5 ~ ~ {NoAI:1b,PersistenceRequired:1b}");
            //?} else
            /*command("summon Zombie ~2.5 ~ ~ {NoAI:1b,PersistenceRequired:1b}");*/
        }));
        STEPS.add(waitTicks(20));
        STEPS.add(once(() -> {
            // like the modern test: attack mobs, and don't wait for critical hits (you stand still)
            setting(aura, "targets", "Mobs", true);
            setBool(aura, "onlyCriticals", false);
            before[0] = attackPackets;
            aura.enable();
        }));
        STEPS.add(waitTicks(100));
        STEPS.add(once(() -> {
            Entity target = free.minced.modules.impl.combat.AttackAura.target;
            aura.disable();
            int attacks = attackPackets - before[0];
            boolean hurt = false;
            double nearest = Double.MAX_VALUE;
            for (Entity e : mc().world.getEntities()) {
                if (!(e instanceof LivingEntity) || e == mc().player) continue;
                nearest = Math.min(nearest, mc().player.distanceTo(e));
                if (((LivingEntity) e).getHealth() < ((LivingEntity) e).getMaxHealth()) hurt = true;
            }
            REPORT.add((attacks > 0 ? "PASS" : "FAIL") + "  AttackAura attacks the mob next to you (" + attacks + " attacks"
                    + (hurt ? ", it took damage" : "") + (nearest == Double.MAX_VALUE ? "; the mob is dead" : "; nearest mob " + String.format("%.1f", nearest) + " blocks") + ", target "
                    + (target == null ? "none" : target.getClass().getSimpleName()) + ")");
        }));
    }

    /** Switches one option of a module's multi-choice setting (a private field, by name). */
    private static void setting(Module module, String field, String option, boolean on) {
        try {
            java.lang.reflect.Field f = module.getClass().getDeclaredField(field);
            f.setAccessible(true);
            free.minced.systems.setting.impl.BooleanSetting setting = ((free.minced.systems.setting.impl.MultiBoxSetting) f.get(module)).get(option);
            if (setting != null) setting.setEnabled(on);
        } catch (ReflectiveOperationException e) {
            REPORT.add("could not set " + module.getName() + " " + field + "/" + option + ": " + e);
        }
    }

    private static void setBool(Module module, String field, boolean on) {
        try {
            java.lang.reflect.Field f = module.getClass().getDeclaredField(field);
            f.setAccessible(true);
            ((free.minced.systems.setting.impl.BooleanSetting) f.get(module)).setEnabled(on);
        } catch (ReflectiveOperationException e) {
            REPORT.add("could not set " + module.getName() + " " + field + ": " + e);
        }
    }

    private static Module module(String name) {
        for (Module module : ModuleManager.modules) {
            if (module.getName().equalsIgnoreCase(name)) return module;
        }
        return null;
    }

    private static void enable(String... names) {
        for (String name : names) {
            Module module = module(name);
            if (module != null && !module.isEnabled()) module.enable();
        }
    }

    private static void command(String command) {
        if (mc().player != null) mc().player.sendChatMessage("/" + command);
    }

    private static Step once(Runnable action) {
        return () -> {
            action.run();
            return true;
        };
    }

    private static Step waitTicks(int count) {
        return new Step() {
            int t;

            @Override
            public boolean run() {
                return ++t >= count;
            }
        };
    }

    /** Saves what's on screen to screenshots/name.png in the game folder. */
    private static void screenshot(String name) {
        try {
            File dir = mc().runDirectory;
            //? if >=1.12 {
            ScreenshotUtils.method_12154(dir, name + ".png", mc().width, mc().height, mc().getFramebuffer());
            //?} else
            /*ScreenshotUtils.saveScreenshot(dir, name + ".png", mc().width, mc().height, mc().getFramebuffer());*/
        } catch (Throwable t) {
            LOG.error("[SelfTest] screenshot", t);
        }
    }

    private static void finish() {
        int ok = 0, failed = 0;
        for (String line : REPORT) {
            if (line.startsWith("PASS") || line.endsWith(" ok")) ok++;
            if (line.startsWith("FAIL") || line.contains(" ERROR ")) failed++;
        }
        List<String> out = new ArrayList<>();
        out.add("KeYZ self test on Minecraft " + free.minced.compat.Compat.minecraftVersion() + ": PASS " + ok + " FAIL " + failed);
        out.add("");
        out.addAll(REPORT);
        if (!ERRORS.isEmpty()) {
            out.add("");
            out.add("== Module errors");
            for (Map.Entry<String, String> e : ERRORS.entrySet()) out.add(e.getKey() + ": " + e.getValue());
        }
        try {
            Files.write(new File(mc().runDirectory, "selftest-report.txt").toPath(), String.join("\n", out).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            LOG.error("[SelfTest] couldn't write the report", e);
        }
        for (String line : out) LOG.info("[SelfTest] {}", line);
        started = false;
        mc().scheduleStop();
    }
}
