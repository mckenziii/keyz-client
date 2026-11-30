package free.minced.selftest;

import free.minced.Minced;
import free.minced.events.EventLogic;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleManager;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.modules.impl.combat.AutoAttack;
import free.minced.modules.impl.combat.AutoPotion;
import free.minced.modules.impl.combat.AutoSwap;
import free.minced.modules.impl.combat.AutoTotem;
import free.minced.modules.impl.misc.MiddleClick;
import free.minced.primary.IHolder;
import free.minced.systems.setting.impl.MultiBoxSetting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Automated in-game check. Only active when the game runs with -Dkeyz.selftest=true
 * (./gradlew prodClient -Pselftest). It creates a test world, turns every module on and off while
 * catching their errors, runs functional checks of the key-press modules, writes
 * selftest-report.txt into the game folder and closes the game.
 */
public final class SelfTest implements IHolder {
    public static final boolean ACTIVE = Boolean.getBoolean("keyz.selftest");

    private static final Logger LOG = LogManager.getLogger("KeYZ SelfTest");
    /** ClickGUI opens a screen, UnHook switches the client off, KTLeave hits yourself (gets you kicked). */
    private static final Set<String> SKIP = Set.of("ClickGUI", "UnHook", "KTLeave");

    private static final List<String> report = new ArrayList<>();
    private static final Map<String, String> errors = new LinkedHashMap<>();
    private static final Deque<Step> steps = new ArrayDeque<>();
    private static int wait;
    private static int ticks;
    private static boolean worldRequested;
    private static boolean planned;
    private static Vec3d home;

    private interface Step {
        /** @return true when the step is finished, false to run it again next tick */
        boolean run();
    }

    private SelfTest() {
    }

    public static void start() {
        LOG.info("[SelfTest] active");
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
    }

    /** Called by EventCollects for an exception thrown by a module's event handler. */
    public static void reportError(EventLogic listener, Object event, Throwable t) {
        String name = listener instanceof Module m ? m.getName() : listener.getClass().getSimpleName();
        String during = event instanceof String label ? label : event.getClass().getSimpleName();
        if (errors.containsKey(name)) return;
        errors.put(name, t + "  (during " + during + ")");
        LOG.error("[SelfTest] {} threw during {}", name, during, t);
    }

    private static void tick() {
        ticks++;
        // clicking another window must not pause the game (singleplayer stops ticking while paused)
        mc.options.pauseOnLostFocus = false;
        try {
            if (wait > 0) {
                wait--;
                return;
            }
            if (mc.world == null || mc.player == null) {
                createWorld();
                return;
            }
            if (!planned) {
                planned = true;
                wait = 100; // let chunks load
                plan();
                return;
            }
            Step step = steps.peek();
            if (step != null && step.run()) steps.poll();
        } catch (Throwable t) {
            LOG.error("[SelfTest] harness error", t);
            report.add("HARNESS ERROR: " + t);
            steps.clear();
            finish();
        }
    }

    private static void createWorld() {
        if (mc.getOverlay() != null) return;
        if (!worldRequested && ticks > 100 && !(mc.currentScreen instanceof CreateWorldScreen)) {
            worldRequested = true;
            CreateWorldScreen.show(mc, () -> {
            });
            wait = 40;
            return;
        }
        if (mc.currentScreen instanceof CreateWorldScreen screen) {
            for (var child : screen.children()) {
                if (child instanceof ButtonWidget button && button.getMessage().getContent() instanceof TranslatableTextContent t
                        && t.getKey().equals("selectWorld.create")) {
                    button.onPress(new KeyInput(GLFW.GLFW_KEY_ENTER, 0, 0));
                    wait = 60;
                    return;
                }
            }
        }
    }

    // ---------------------------------------------------------------- plan

    private static void plan() {
        home = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        command("gamerule advance_time false");
        command("gamerule spawn_mobs false");
        command("time set day");
        command("item replace entity @p hotbar.0 with diamond_sword");
        command("summon husk " + at(3, 0, 0) + " {NoAI:1b,PersistenceRequired:1b}");
        steps.add(waitTicks(40));

        for (Module module : ModuleManager.modules) {
            if (!SKIP.contains(module.getName())) steps.add(smoke(module));
        }

        steps.add(() -> {
            report.add("");
            report.add("== Key-press checks");
            return true;
        });
        autoTotemTest();
        autoSwapTest();
        autoPotionTest();
        middleClickTest();
        attackAuraTest();
        autoAttackTest();
        steps.add(() -> {
            finish();
            return true;
        });
    }

    /** Turns the module on for two seconds, then back to how it was. */
    private static Step smoke(Module module) {
        return new Step() {
            int t;
            boolean wasEnabled;
            int errorsBefore;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    wasEnabled = module.isEnabled();
                    try {
                        if (!wasEnabled) module.enable();
                    } catch (Throwable e) {
                        reportError(module, "enable", e);
                    }
                }
                if (++t < 40) return false;
                try {
                    if (!wasEnabled) module.disable();
                } catch (Throwable e) {
                    reportError(module, "disable", e);
                }
                if (mc.currentScreen != null) mc.setScreen(null);
                String error = errors.get(module.getName());
                report.add(String.format("%-18s %s", module.getName(), error == null ? "ok" : "ERROR " + error));
                if (errors.size() == errorsBefore) resetPlayer();
                return true;
            }
        };
    }

    // ---------------------------------------------------------------- key-press checks

    private static void autoTotemTest() {
        AutoTotem module = Minced.getInstance().getModuleHandler().get(AutoTotem.class);
        prepare("item replace entity @p hotbar.3 with totem_of_undying");
        steps.add(once(() -> command("damage @p 17")));
        steps.add(waitTicks(5));
        steps.add(once(module::enable));
        steps.add(expect("AutoTotem: low health -> totem to offhand via hotbar key + F", 60,
                () -> mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) && mc.player.getInventory().getSelectedSlot() == 0));
        steps.add(once(() -> {
            module.disable();
            command("effect give @p instant_health 1 10");
        }));
    }

    private static void autoSwapTest() {
        AutoSwap module = Minced.getInstance().getModuleHandler().get(AutoSwap.class);
        prepare("item replace entity @p hotbar.6 with shield");
        steps.add(once(() -> module.swapItem(36 + 6)));
        steps.add(expect("AutoSwap (Keys): shield to offhand via hotbar key + F", 60,
                () -> mc.player.getOffHandStack().isOf(Items.SHIELD) && mc.player.getInventory().getSelectedSlot() == 0));
    }

    private static void autoPotionTest() {
        AutoPotion module = Minced.getInstance().getModuleHandler().get(AutoPotion.class);
        prepare("item replace entity @p hotbar.4 with splash_potion[potion_contents={potion:\"minecraft:strength\"}]");
        steps.add(once(module::enable));
        steps.add(expect("AutoPotion: strength potion thrown via hotbar key + use", 100,
                () -> mc.player.hasStatusEffect(StatusEffects.STRENGTH) && mc.player.getInventory().getSelectedSlot() == 0,
                () -> "enabled=" + module.isEnabled() + " shouldThrow=" + callPrivate(module, "shouldThrow")
                        + " onGround=" + mc.player.isOnGround() + " slot4=" + mc.player.getInventory().getStack(4).getItem()));
        steps.add(once(() -> {
            if (module.isEnabled()) module.disable();
        }));
    }

    private static void middleClickTest() {
        MiddleClick module = Minced.getInstance().getModuleHandler().get(MiddleClick.class);
        prepare("item replace entity @p hotbar.5 with ender_pearl 16");
        steps.add(once(() -> {
            mc.player.setPitch(90); // throw at your feet so it lands (and teleports) right away
            module.enable();
            mc.options.pickItemKey.setPressed(true);
        }));
        steps.add(expect("MiddleClick: pearl thrown via hotbar key + use", 60,
                () -> mc.player.getInventory().getStack(5).getCount() < 16 && mc.player.getInventory().getSelectedSlot() == 0));
        steps.add(once(() -> {
            mc.options.pickItemKey.setPressed(false);
            module.disable();
            mc.player.setPitch(0);
        }));
        steps.add(waitTicks(40)); // let the pearl land
    }

    private static void attackAuraTest() {
        AttackAura module = Minced.getInstance().getModuleHandler().get(AttackAura.class);
        prepare(null);
        steps.add(once(() -> {
            enableTarget(module, "Mobs");
            module.onlyCriticals.disable();
            command("kill @e[type=husk]");
            command("summon husk " + at(2.5, 0, 0) + " {NoAI:1b,PersistenceRequired:1b}");
        }));
        steps.add(waitTicks(20));
        steps.add(once(module::enable));
        steps.add(expect("AttackAura: hits a mob in range", 120, () -> husksHurt(), SelfTest::combatDetails));
        steps.add(once(() -> {
            module.disable();
            module.onlyCriticals.enable();
        }));
    }

    private static void autoAttackTest() {
        AutoAttack module = Minced.getInstance().getModuleHandler().get(AutoAttack.class);
        prepare(null);
        steps.add(once(() -> {
            module.onlyCriticals.disable();
            command("kill @e[type=husk]");
            command("summon husk " + at(2.5, 0, 0) + " {NoAI:1b,PersistenceRequired:1b}");
        }));
        steps.add(waitTicks(20));
        steps.add(once(() -> {
            lookAtHusk();
            module.enable();
        }));
        steps.add(expect("AutoAttack: hits the crosshair target via the attack key", 80, () -> {
            lookAtHusk();
            return husksHurt();
        }, () -> "enabled=" + module.isEnabled() + " targetedEntity=" + mc.targetedEntity + " autoCrit=" + callPrivate(module, "autoCrit")
                + " crosshair=" + (mc.crosshairTarget == null ? null : mc.crosshairTarget.getType()) + " " + combatDetails()));
        steps.add(once(() -> {
            module.disable();
            module.onlyCriticals.enable();
            command("kill @e[type=husk]");
        }));
    }

    // ---------------------------------------------------------------- helpers

    /** Clears the inventory, heals, puts a sword in hotbar slot 0, selects it, optionally runs a setup command. */
    private static void prepare(String setupCommand) {
        steps.add(once(() -> {
            resetPlayer();
            command("clear @p");
            command("effect clear @p");
            command("effect give @p instant_health 1 10");
            command("item replace entity @p hotbar.0 with diamond_sword");
            if (setupCommand != null) command(setupCommand);
            mc.player.getInventory().setSelectedSlot(0);
        }));
        steps.add(waitTicks(30));
    }

    private static void resetPlayer() {
        if (home == null) return;
        command(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f 0 0", home.x, home.y, home.z));
        mc.player.setVelocity(Vec3d.ZERO);
    }

    private static String at(double dx, double dy, double dz) {
        return String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", home.x + dx, home.y + dy, home.z + dz);
    }

    private static boolean husksHurt() {
        for (Entity entity : mc.world.getEntities()) {
            // alive only: a husk killed by the test's own cleanup stays visible for a moment while dying
            if (entity.getType() == EntityType.HUSK && entity instanceof LivingEntity living && living.isAlive()
                    && (living.hurtTime > 0 || living.getHealth() < living.getMaxHealth())) {
                return true;
            }
        }
        return false;
    }

    private static String combatDetails() {
        StringBuilder husks = new StringBuilder();
        for (Entity entity : mc.world.getEntities()) {
            if (entity.getType() != EntityType.HUSK || !(entity instanceof LivingEntity living)) continue;
            husks.append(String.format(java.util.Locale.ROOT, "[alive=%s hp=%.1f dist=%.2f]", living.isAlive(), living.getHealth(), mc.player.distanceTo(living)));
        }
        return String.format(java.util.Locale.ROOT, "cooldown=%.2f auraTarget=%s husks=%s player=(%.2f, %.2f, %.2f) onGround=%s",
                mc.player.getAttackCooldownProgress(0.5f), AttackAura.target, husks, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.isOnGround());
    }

    private static void lookAtHusk() {
        for (Entity entity : mc.world.getEntities()) {
            if (entity.getType() != EntityType.HUSK || !entity.isAlive()) continue;
            Vec3d eye = mc.player.getEyePos();
            Vec3d target = entity.getBoundingBox().getCenter();
            double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
            mc.player.setYaw((float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
            mc.player.setPitch((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            return;
        }
    }

    private static void enableTarget(AttackAura aura, String target) {
        try {
            Field field = AttackAura.class.getDeclaredField("targets");
            field.setAccessible(true);
            ((MultiBoxSetting) field.get(aura)).get(target).enable();
        } catch (ReflectiveOperationException e) {
            report.add("could not enable AttackAura target " + target + ": " + e);
        }
    }

    private static void command(String command) {
        MinecraftServer server = mc.getServer();
        if (server == null) return;
        server.execute(() -> server.getCommandManager().parseAndExecute(server.getCommandSource(), command));
    }

    private static Step once(Runnable action) {
        return () -> {
            action.run();
            return true;
        };
    }

    private static Step waitTicks(int count) {
        return () -> {
            wait = count;
            return true;
        };
    }

    private static Step expect(String name, int timeoutTicks, BooleanSupplier check) {
        return expect(name, timeoutTicks, check, () -> "");
    }

    private static Step expect(String name, int timeoutTicks, BooleanSupplier check, java.util.function.Supplier<String> details) {
        return new Step() {
            int t;

            @Override
            public boolean run() {
                if (check.getAsBoolean()) {
                    report.add("PASS  " + name + "  (" + t + " ticks)");
                    return true;
                }
                if (++t < timeoutTicks) return false;
                Item offhand = mc.player.getOffHandStack().getItem();
                report.add("FAIL  " + name + "  (offhand=" + offhand + ", selected slot=" + mc.player.getInventory().getSelectedSlot()
                        + ", screen=" + (mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getSimpleName())
                        + ", keyPresserBusy=" + free.minced.primary.game.KeyPresser.isBusy() + " " + details.get() + ")");
                return true;
            }
        };
    }

    /** Calls a private no-argument method of one of our own modules (their names aren't remapped). */
    private static Object callPrivate(Object target, String method) {
        try {
            java.lang.reflect.Method m = target.getClass().getDeclaredMethod(method);
            m.setAccessible(true);
            return m.invoke(target);
        } catch (Throwable t) {
            return "(" + t + ")";
        }
    }

    private static void finish() {
        List<String> out = new ArrayList<>();
        out.add("KeYZ Client self test");
        out.add("== Module on/off check (2 seconds each, errors from their event handlers)");
        out.addAll(report);
        out.add("");
        out.add("Module errors: " + (errors.isEmpty() ? "none" : errors.size()));
        errors.forEach((name, error) -> out.add("  " + name + ": " + error));
        try {
            Path file = mc.runDirectory.toPath().resolve("selftest-report.txt");
            Files.write(file, out, StandardCharsets.UTF_8);
            LOG.info("[SelfTest] report written to {}", file.toAbsolutePath());
        } catch (Exception e) {
            LOG.error("[SelfTest] could not write report", e);
        }
        out.forEach(line -> LOG.info("[SelfTest] {}", line));
        mc.scheduleStop();
    }
}
