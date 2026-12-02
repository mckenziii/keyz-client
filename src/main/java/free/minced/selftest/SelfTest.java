package free.minced.selftest;

import free.minced.compat.FallDistance;

import free.minced.compat.Effects;

import free.minced.compat.Compat;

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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
//? if >=1.21.9
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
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
    /** -Dkeyz.selftest.quick=true (gradle -PselftestQuick): skip the module on/off pass, run only the checks. */
    private static final boolean QUICK = Boolean.getBoolean("keyz.selftest.quick")
            // a selftest-full.txt in the game folder forces the full run (launchers like Prism keep their own JVM args)
            && !java.nio.file.Files.exists(free.minced.platform.Platform.gameDir().resolve("selftest-full.txt"));
    /** -Dkeyz.selftest.crystal=true (gradle -PselftestCrystal): only the crystal PvP checks, with gameplay screenshots. */
    private static final boolean CRYSTAL_ONLY = Boolean.getBoolean("keyz.selftest.crystal")
            // or a selftest-crystal.txt in the game folder (for launchers like Prism that keep their own JVM args)
            || java.nio.file.Files.exists(free.minced.platform.Platform.gameDir().resolve("selftest-crystal.txt"));

    private static final Logger LOG = LogManager.getLogger("KeYZ SelfTest");
    /** ClickGUI opens a screen, UnHook switches the client off, KTLeave hits yourself (gets you kicked). */
    private static final Set<String> SKIP = Set.of("ClickGUI", "UnHook", "KTLeave",
            // BseFndr's: they disconnect you on purpose (base found / no totem / no spawner) or call the DonutSMP web API
            "RTPBaseFinder", "TunnelBaseFinder", "SpawnerProtect", "AuctionSniper", "Baltagger",
            // DonutSMP's /shop: ShopBuyer sends it every few ticks, and the test world kicks you for spamming
            "ShopBuyer", "AutoShulker");

    private static final List<String> report = new ArrayList<>();
    private static final Map<String, String> errors = new LinkedHashMap<>();
    private static final Deque<Step> steps = new ArrayDeque<>();
    private static int wait;
    private static int ticks;
    private static boolean worldRequested;
    private static boolean planned;
    private static Vec3 home;

    private interface Step {
        /** @return true when the step is finished, false to run it again next tick */
        boolean run();
    }

    private SelfTest() {
    }

    /** Attack packets the client sent, counted to check attacks on the fake player (it can't take damage). */
    private static int attackPackets;
    private static final String DUMMY_NAME = "KeYZDummy";

    private static boolean started;

    /** Called at the end of every client tick by MixinMinecraftClient. */
    public static void onClientTick() {
        if (started) tick();
    }

    public static void start() {
        LOG.info("[SelfTest] active on {}", free.minced.platform.Platform.LOADER);
        started = true; // ticked from MixinMinecraftClient (end of each client tick) on every loader
        free.minced.events.EventCollects.registerListener(event -> {
            if (event instanceof free.minced.events.impl.player.PacketEvent.Send send
                    && send.getPacket() instanceof net.minecraft.network.protocol.game.ServerboundInteractPacket packet
                    && free.minced.primary.game.PlayerHandler.getInteractType(packet) == free.minced.primary.game.PlayerHandler.InteractType.ATTACK) {
                attackPackets++;
            }
            if (event instanceof free.minced.events.impl.player.PacketEvent.Send send
                    && send.getPacket() instanceof net.minecraft.network.protocol.game.ServerboundChatPacket) {
                chatPackets++;
            }
        });
        // a test relay for global chat: -Dkeyz.globalchat.url, or selftest-globalchat.txt in the game folder (Prism tests)
        try {
            java.nio.file.Path urlFile = free.minced.platform.Platform.gameDir().resolve("selftest-globalchat.txt");
            if (System.getProperty("keyz.globalchat.url") == null && java.nio.file.Files.exists(urlFile)) {
                System.setProperty("keyz.globalchat.url", java.nio.file.Files.readString(urlFile).trim());
            }
        } catch (java.io.IOException ignored) {
        }
    }

    /** Chat messages the client sent to the server (commands and global chat must not show up here). */
    private static int chatPackets;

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
            if (mc.level == null || mc.player == null) {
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
        if (!worldRequested && ticks > 100 && !(mc.screen instanceof CreateWorldScreen)) {
            worldRequested = true;
            //? if >=1.21.9 {
            CreateWorldScreen.openFresh(mc, () -> {
            });
            //?} else
            /*CreateWorldScreen.openFresh(mc, null);*/
            wait = 40;
            return;
        }
        if (mc.screen instanceof CreateWorldScreen screen) {
            for (var child : screen.children()) {
                if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents t
                        && t.getKey().equals("selectWorld.create")) {
                    //? if >=1.21.9 {
                    button.onPress(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0));
                    //?} else
                    /*button.onPress();*/
                    wait = 60;
                    return;
                }
            }
        }
    }

    // ---------------------------------------------------------------- plan

    private static void plan() {
        home = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        // flat stone platform with open air above, so terrain (trees, slopes, grass) can't get between you and a target
        command("fill " + atBlock(-6, -1, -6) + " " + atBlock(6, -1, 6) + " minecraft:stone");
        command("fill " + atBlock(-6, 0, -6) + " " + atBlock(6, 4, 6) + " minecraft:air");
        // game rules got snake_case names in 1.21.11
        //? if >=1.21.11 {
        command("gamerule advance_time false");
        command("gamerule spawn_mobs false");
        //?} else {
        /*command("gamerule doDaylightCycle false");
        command("gamerule doMobSpawning false");
        *///?}
        command("kill @e[type=!player]"); // anything that spawned before mob spawning was switched off
        command("time set day");
        command("item replace entity @p hotbar.0 with diamond_sword");
        command("summon husk " + at(3, 0, 0) + " {NoAI:1b,PersistenceRequired:1b}");
        spawnDummy(4, 3); // another player nearby, so player-only code paths run during the module checks
        steps.add(waitTicks(40));

        if (CRYSTAL_ONLY) {
            // the Crystal PvP panel's modules on/off (the full run does every module)
            steps.add(() -> {
                report.add("== Crystal PvP modules on/off");
                return true;
            });
            for (Module module : ModuleManager.modules) {
                if (module.getModuleCategory() == free.minced.modules.api.ModuleCategory.CRYSTAL) steps.add(smoke(module));
            }
            crystalTests();
            steps.add(() -> {
                finish();
                return true;
            });
            return;
        }

        if (!QUICK) {
            for (Module module : ModuleManager.modules) {
                if (!SKIP.contains(module.getName())) steps.add(smoke(module));
            }
        }

        steps.add(() -> {
            bseFndrTests();
            return true;
        });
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
        playerTests();
        steps.add(() -> {
            finish();
            return true;
        });
    }

    /** BseFndr bundled in the Fabric jar: its modules are in the Base Finding / Donut panels and follow KeYZ. */
    private static void bseFndrTests() {
        report.add("");
        report.add("== BseFndr (bundled base finding client)");
        // bundled only where a BseFndr build for this Minecraft version exists (the bsefndr constant)
        boolean bundled = /*? if bsefndr {*/true/*?} else {*//*false*//*?}*/;
        if (!bundled) {
            report.add("SKIP  BseFndr isn't bundled for this Minecraft version yet");
        } else if (!free.minced.platform.Platform.isModLoaded("bsefndr")) {
            report.add("FAIL  BseFndr isn't loaded (it should be inside the KeYZ jar)");
        } else {
            try {
                @SuppressWarnings("unchecked")
                List<String> results = (List<String>) Class.forName("free.minced.bsefndr.BseFndrBridge").getMethod("selfTest").invoke(null);
                report.addAll(results);
            } catch (Throwable t) {
                LOG.error("[SelfTest] BseFndr bridge", t);
                report.add("FAIL  BseFndr bridge self-test: " + t);
            }
        }
        try {
            // loads every mixin target now, so a hook that clashes with another mod fails here instead of mid-game
            org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
            report.add("PASS  mixin audit: every mixin applied to its target");
        } catch (Throwable t) {
            LOG.error("[SelfTest] mixin audit", t);
            report.add("FAIL  mixin audit: " + t);
        }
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
                if (mc.screen != null) mc.setScreen(null);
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
                () -> mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && Compat.selectedSlot(mc.player.getInventory()) == 0));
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
                () -> mc.player.getOffhandItem().is(Items.SHIELD) && Compat.selectedSlot(mc.player.getInventory()) == 0));
    }

    private static void autoPotionTest() {
        AutoPotion module = Minced.getInstance().getModuleHandler().get(AutoPotion.class);
        // item components from 1.20.5, NBT before
        //? if >=1.20.5 {
        prepare("item replace entity @p hotbar.4 with splash_potion[potion_contents={potion:\"minecraft:strength\"}]");
        //?} else
        /*prepare("item replace entity @p hotbar.4 with splash_potion{Potion:\"minecraft:strength\"}");*/
        steps.add(once(module::enable));
        steps.add(expect("AutoPotion: strength potion thrown via hotbar key + use", 100,
                () -> mc.player.hasEffect(Effects.STRENGTH) && Compat.selectedSlot(mc.player.getInventory()) == 0,
                () -> "enabled=" + module.isEnabled() + " shouldThrow=" + callPrivate(module, "shouldThrow")
                        + " onGround=" + mc.player.onGround() + " slot4=" + mc.player.getInventory().getItem(4).getItem()));
        steps.add(once(() -> {
            if (module.isEnabled()) module.disable();
        }));
    }

    private static void middleClickTest() {
        MiddleClick module = Minced.getInstance().getModuleHandler().get(MiddleClick.class);
        prepare("item replace entity @p hotbar.5 with ender_pearl 16");
        steps.add(once(() -> {
            mc.player.setXRot(90); // throw at your feet so it lands (and teleports) right away
            module.enable();
            mc.options.keyPickItem.setDown(true);
        }));
        steps.add(expect("MiddleClick: pearl thrown via hotbar key + use", 60,
                () -> mc.player.getInventory().getItem(5).getCount() < 16 && Compat.selectedSlot(mc.player.getInventory()) == 0));
        steps.add(once(() -> {
            mc.options.keyPickItem.setDown(false);
            module.disable();
            mc.player.setXRot(0);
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
        autoAttackCase(module, "AutoAttack (default settings, jumping): crit via the attack key", true, () -> {
        });
        autoAttackCase(module, "AutoAttack (Only Criticals off, standing): hit via the attack key", false, module.onlyCriticals::disable);
        autoAttackCase(module, "AutoAttack (default settings, standing): normal hit on the ground", false, () -> {
        });
        autoAttackCase(module, "AutoAttack (Key Presses off, Only Criticals off): hit via packets", false, () -> {
            module.keyPresses.disable();
            module.onlyCriticals.disable();
        });
        autoAttackCase(module, "AutoAttack (Key Presses off, Only Criticals on, jumping): crit via packets", true, module.keyPresses::disable);
        autoLockTest(module);
    }

    /** Fresh husk 2.5 blocks away, look at it, optionally hold jump, expect AutoAttack to hit it; settings reset after. */
    private static void autoAttackCase(AutoAttack module, String name, boolean jump, Runnable configure) {
        prepare(null);
        steps.add(once(() -> {
            configure.run();
            command("kill @e[type=husk]");
            command("summon husk " + at(2.5, 0, 0) + " {NoAI:1b,PersistenceRequired:1b}");
        }));
        steps.add(waitTicks(30)); // longer than the sword's attack cooldown
        steps.add(once(() -> {
            lookAtHusk();
            if (jump) mc.options.keyJump.setDown(true);
            module.enable();
        }));
        steps.add(expect(name, 100, () -> {
            lookAtHusk();
            if (jump) {
                LOG.info(String.format(java.util.Locale.ROOT, "[SelfTest] trace onGround=%s fall=%.3f vy=%.3f jumpHeld=%s autoCrit=%s target=%s cooldown=%.2f",
                        mc.player.onGround(), FallDistance.of(mc.player), mc.player.getDeltaMovement().y, mc.options.keyJump.isDown(),
                        callPrivate(module, "autoCrit"), mc.crosshairPickEntity != null, mc.player.getAttackStrengthScale(0.5f)));
            }
            return husksHurt();
        }, () -> "targetedEntity=" + mc.crosshairPickEntity + " autoCrit=" + callPrivate(module, "autoCrit")
                + " fallDistance=" + FallDistance.of(mc.player) + " " + crosshairDetails() + " " + combatDetails()));
        steps.add(once(() -> {
            module.disable();
            mc.options.keyJump.setDown(false);
            module.onlyCriticals.enable();
            module.keyPresses.enable();
            command("kill @e[type=husk]");
        }));
    }

    /** Husk 40 degrees off to the side; it only gets hit if Auto Lock turns the view onto it. */
    private static void autoLockTest(AutoAttack module) {
        prepare(null);
        steps.add(once(() -> {
            command("kill @e[type=husk]");
            command("summon husk " + at(1.9, 0, 2.3) + " {NoAI:1b,PersistenceRequired:1b}");
        }));
        steps.add(waitTicks(30));
        steps.add(once(() -> {
            mc.player.setYRot(0); // facing +z; the husk is 40 degrees to the left
            mc.player.setXRot(0);
            module.autoLock.enable();
            module.enable();
        }));
        steps.add(expect("AutoAttack Auto Lock: turns onto a mob 40 degrees off and hits it", 120, SelfTest::husksHurt,
                () -> String.format(java.util.Locale.ROOT, "yaw=%.1f pitch=%.1f targetedEntity=%s", mc.player.getYRot(), mc.player.getXRot(),
                        mc.crosshairPickEntity == null ? null : mc.crosshairPickEntity.getType().toShortString()) + " " + combatDetails()));
        steps.add(once(() -> {
            module.disable();
            module.autoLock.disable();
            command("kill @e[type=husk]");
        }));
    }

    // ---------------------------------------------------------------- other players

    private static void playerTests() {
        AutoAttack autoAttack = Minced.getInstance().getModuleHandler().get(AutoAttack.class);
        AttackAura aura = Minced.getInstance().getModuleHandler().get(AttackAura.class);
        steps.add(() -> {
            report.add("");
            report.add("== Other player checks (a server-side fake player, seen by the client like any other player)");
            return true;
        });
        steps.add(once(() -> command("kill @e[type=husk]")));

        playerAttackCase("AutoAttack vs player (Only Criticals off)", autoAttack, false, autoAttack.onlyCriticals::disable,
                autoAttack.onlyCriticals::enable);
        playerAttackCase("AutoAttack vs player (default settings, jumping)", autoAttack, true, () -> {
        }, () -> {
        });
        playerAttackCase("AutoAttack vs player (Key Presses off, jumping)", autoAttack, true, autoAttack.keyPresses::disable,
                autoAttack.keyPresses::enable);
        playerAttackCase("AttackAura vs player (Players + Nakeds targets)", aura, false, () -> {
            setMultiBox(aura, "targets", "Players", true);
            setMultiBox(aura, "targets", "Nakeds", true);
            aura.onlyCriticals.disable();
        }, () -> {
            setMultiBox(aura, "targets", "Players", false);
            setMultiBox(aura, "targets", "Nakeds", false);
            aura.onlyCriticals.enable();
        });
        playerVisuals(aura);
        targetHudTest();
        trajectoriesVisual();
        espVisuals();
        creativeFlightTest();
        headTrackingTest();
        chatTests();
        crystalTests();
    }

    // ---------------------------------------------------------------- crystal PvP (modules ported from Respect)

    /** Runs last: explosions crater the platform. The player gets Resistance V so they can't hurt it. */
    private static void crystalTests() {
        var handler = Minced.getInstance().getModuleHandler();
        steps.add(() -> {
            report.add("");
            report.add("== Crystal PvP checks (obsidian floor, you have Resistance V)");
            return true;
        });
        prepare(null);
        steps.add(once(() -> {
            command("kill @e[type=husk]");
            command("fill " + atBlock(-6, -1, -6) + " " + atBlock(6, -1, 6) + " minecraft:obsidian");
            command("fill " + atBlock(-6, 0, -6) + " " + atBlock(6, 4, 6) + " minecraft:air");
            command("effect give @p resistance 1000 4 true");
            command("effect give @p fire_resistance 1000 0 true");
        }));
        steps.add(waitTicks(10));

        crystalOptimizerTest(handler.get(free.minced.modules.impl.crystal.CrystalOptimizer.class));
        autoHitCrystalTest(handler.get(free.minced.modules.impl.crystal.AutoHitCrystal.class));
        autoCrystalTest(handler.get(free.minced.modules.impl.crystal.AutoCrystal.class));
        totemOffhandTest(handler.get(free.minced.modules.impl.crystal.TotemOffhand.class));
        autoInventoryTotemTest(handler.get(free.minced.modules.impl.crystal.AutoInventoryTotem.class));
        damagePredictionTest();
        steps.add(once(() -> {
            free.minced.crystal.util.KeyUtils.SIMULATED.clear();
            command("effect clear @p");
            command("kill @e[type=end_crystal]");
            command("kill @e[type=husk]");
        }));
    }

    private static void giveCrystalKit() {
        command("item replace entity @p hotbar.1 with obsidian 64");
        command("item replace entity @p hotbar.2 with end_crystal 64");
        command("item replace entity @p hotbar.3 with respawn_anchor 64");
        command("item replace entity @p hotbar.4 with glowstone 64");
        Compat.setSelectedSlot(mc.player.getInventory(), 0);
    }

    /** Sets a Respect-style setting of a ported crystal module by its display name. */
    private static void setCrystalBool(Module module, String name, boolean value) {
        for (var setting : module.getSettings()) {
            if (setting.getName().equals(name) && setting instanceof free.minced.systems.setting.impl.BooleanSetting bool) {
                bool.setEnabled(value);
                return;
            }
        }
        report.add("could not find setting " + module.getName() + "." + name);
    }

    private static int countItem(net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            var stack = mc.player.getInventory().getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void crystalOptimizerTest(free.minced.modules.impl.crystal.CrystalOptimizer module) {
        boolean[] removedSameTick = {false};
        steps.add(once(() -> {
            resetPlayer();
            command("kill @e[type=end_crystal]");
            command("summon end_crystal " + at(0, 0, -2) + " {ShowBottom:0b}");
        }));
        steps.add(waitTicks(10));
        steps.add(new Step() {
            int t, errorsBefore;
            net.minecraft.world.entity.boss.enderdragon.EndCrystal crystal;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    module.enable();
                }
                if (t == 2) {
                    for (var c : mc.level.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class, mc.player.getBoundingBox().inflate(6), e -> true)) crystal = c;
                    if (crystal != null) {
                        var target = crystal;
                        free.minced.primary.game.KeyPresser.sequence(
                                () -> free.minced.primary.game.KeyPresser.pressAttackOn(new net.minecraft.world.phys.EntityHitResult(target)),
                                // right after the attack is handled, before the server could have answered
                                () -> removedSameTick[0] = target.isRemoved());
                    }
                }
                if (++t < 10) return false;
                module.disable();
                String error = errors.get(module.getName());
                boolean pass = errors.size() == errorsBefore && crystal != null && removedSameTick[0];
                report.add((pass ? "PASS  " : "FAIL  ") + "CrystalOptimizer: crystal found=" + (crystal != null)
                        + ", gone on your screen the tick you hit it=" + removedSameTick[0] + (error == null ? "" : " ERROR " + error));
                return true;
            }
        });
        steps.add(waitTicks(10));
    }

    /** Hold the activate key (right mouse, simulated) with a sword on stone: obsidian goes down, then a crystal on it. */
    private static void autoHitCrystalTest(free.minced.modules.impl.crystal.AutoHitCrystal module) {
        steps.add(once(() -> {
            resetPlayer();
            command("kill @e[type=end_crystal]");
            command("fill " + atBlock(-6, 0, -6) + " " + atBlock(6, 4, 6) + " minecraft:air");
            giveCrystalKit();
            command("setblock " + atBlock(0, 0, 2) + " minecraft:stone");
        }));
        steps.add(waitTicks(10));
        steps.add(new Step() {
            int t, errorsBefore, crystalsBefore;

            @Override
            public boolean run() {
                BlockPos stone = BlockPos.containing(home.x, home.y, home.z + 2);
                if (t == 0) {
                    errorsBefore = errors.size();
                    crystalsBefore = countItem(net.minecraft.world.item.Items.END_CRYSTAL);
                    module.enable();
                    lookAtPoint(new Vec3(stone.getX() + 0.5, stone.getY() + 1.0, stone.getZ() + 0.5)); // top of the stone
                    free.minced.crystal.util.KeyUtils.SIMULATED.add(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
                }
                if (t == 12) screenshot("selftest-autohitcrystal.png");
                if (++t < 30) return false;
                free.minced.crystal.util.KeyUtils.SIMULATED.remove(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
                module.disable();
                boolean obsidian = mc.level.getBlockState(stone.above()).is(net.minecraft.world.level.block.Blocks.OBSIDIAN);
                int used = crystalsBefore - countItem(net.minecraft.world.item.Items.END_CRYSTAL);
                String error = errors.get(module.getName());
                boolean pass = errors.size() == errorsBefore && obsidian && used > 0;
                report.add((pass ? "PASS  " : "FAIL  ") + "AutoHitCrystal: holding right click with a sword on stone -> obsidian placed=" + obsidian
                        + ", crystals used=" + used + (error == null ? "" : " ERROR " + error));
                command("kill @e[type=end_crystal]");
                command("fill " + atBlock(-6, 0, -6) + " " + atBlock(6, 4, 6) + " minecraft:air");
                return true;
            }
        });
        steps.add(waitTicks(5));
    }

    /** Hold the activate key (right mouse, simulated) with crystals, looking at the obsidian floor next to a husk. */
    private static void autoCrystalTest(free.minced.modules.impl.crystal.AutoCrystal module) {
        steps.add(once(() -> {
            resetPlayer();
            command("kill @e[type=end_crystal]");
            command("fill " + atBlock(-6, -1, -6) + " " + atBlock(6, -1, 6) + " minecraft:obsidian");
            command("fill " + atBlock(-6, 0, -6) + " " + atBlock(6, 4, 6) + " minecraft:air");
            giveCrystalKit();
            command("summon husk " + at(0.5, 0, 3.5) + " {NoAI:1b,PersistenceRequired:1b}");
        }));
        steps.add(waitTicks(15));
        steps.add(new Step() {
            int t, errorsBefore, crystalsBefore;

            @Override
            public boolean run() {
                BlockPos floor = BlockPos.containing(home.x, home.y - 1, home.z + 2);
                if (t == 0) {
                    errorsBefore = errors.size();
                    Compat.setSelectedSlot(mc.player.getInventory(), 2); // end crystals
                    crystalsBefore = countItem(net.minecraft.world.item.Items.END_CRYSTAL);
                    lookAtPoint(new Vec3(floor.getX() + 0.5, floor.getY() + 1.0, floor.getZ() + 0.5));
                    module.enable();
                    free.minced.crystal.util.KeyUtils.SIMULATED.add(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
                }
                if (t == 3) screenshot("selftest-autocrystal.png"); // mid-fight
                if (++t < 100 && huskAlive()) return false;
                free.minced.crystal.util.KeyUtils.SIMULATED.remove(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
                module.disable();
                boolean killed = !huskAlive();
                int used = crystalsBefore - countItem(net.minecraft.world.item.Items.END_CRYSTAL);
                String error = errors.get(module.getName());
                boolean pass = errors.size() == errorsBefore && killed && used > 0;
                report.add((pass ? "PASS  " : "FAIL  ") + "AutoCrystal (hold right click) on a husk: killed=" + killed + " in " + t + " ticks, crystals used="
                        + used + ", your health=" + mc.player.getHealth() + (error == null ? "" : " ERROR " + error));
                command("kill @e[type=end_crystal]");
                return true;
            }
        });
        steps.add(waitTicks(5));
    }

    /** Empty offhand, a totem in the hotbar: the module selects it and swaps it into the offhand. */
    private static void totemOffhandTest(free.minced.modules.impl.crystal.TotemOffhand module) {
        steps.add(once(() -> {
            resetPlayer();
            command("item replace entity @p weapon.offhand with air");
            command("item replace entity @p hotbar.6 with totem_of_undying");
            Compat.setSelectedSlot(mc.player.getInventory(), 0);
        }));
        steps.add(waitTicks(10));
        steps.add(new Step() {
            int t, errorsBefore;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    module.enable();
                }
                if (++t < 30 && !mc.player.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) return false;
                module.disable();
                boolean offhand = mc.player.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
                String error = errors.get(module.getName());
                boolean pass = errors.size() == errorsBefore && offhand;
                report.add((pass ? "PASS  " : "FAIL  ") + "TotemOffhand: totem in offhand=" + offhand + " after " + t + " ticks"
                        + (error == null ? "" : " ERROR " + error));
                return true;
            }
        });
        steps.add(waitTicks(5));
    }

    /** Empty offhand, a totem deep in the inventory, Auto Open on: the inventory opens, the totem lands in the offhand. */
    private static void autoInventoryTotemTest(free.minced.modules.impl.crystal.AutoInventoryTotem module) {
        steps.add(once(() -> {
            resetPlayer();
            command("item replace entity @p weapon.offhand with air");
            command("item replace entity @p hotbar.6 with air");
            command("item replace entity @p inventory.12 with totem_of_undying");
            Compat.setSelectedSlot(mc.player.getInventory(), 0);
        }));
        steps.add(waitTicks(10));
        steps.add(new Step() {
            int t, errorsBefore;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    setCrystalBool(module, "Auto Open", true);
                    module.enable();
                }
                if (++t < 40 && !mc.player.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) return false;
                module.disable();
                setCrystalBool(module, "Auto Open", false);
                boolean offhand = mc.player.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
                if (mc.screen != null) mc.setScreen(null);
                String error = errors.get(module.getName());
                boolean pass = errors.size() == errorsBefore && offhand;
                report.add((pass ? "PASS  " : "FAIL  ") + "AutoInventoryTotem (Auto Open): totem in offhand=" + offhand + " after " + t + " ticks"
                        + (error == null ? "" : " ERROR " + error));
                return true;
            }
        });
        steps.add(waitTicks(5));
    }

    /**
     * The damage KeYZ's CrystalUtil predicts against
     * what a crystal really does: one bare husk and one in diamond armor with Blast Protection IV.
     */
    private static void damagePredictionTest() {
        steps.add(once(() -> {
            resetPlayer();
            command("kill @e[type=husk]");
            command("kill @e[type=end_crystal]");
            command("fill " + atBlock(-6, 0, -6) + " " + atBlock(6, 4, 6) + " minecraft:air");
            command("summon husk " + at(5, 0, 6) + " {NoAI:1b,PersistenceRequired:1b,Tags:[\"bare\"]}");
            command("summon husk " + at(-5, 0, 6) + " {NoAI:1b,PersistenceRequired:1b,Tags:[\"armored\"],equipment:{"
                    + "head:{id:\"minecraft:diamond_helmet\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:blast_protection\":4}}},"
                    + "chest:{id:\"minecraft:diamond_chestplate\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:blast_protection\":4}}},"
                    + "legs:{id:\"minecraft:diamond_leggings\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:blast_protection\":4}}},"
                    + "feet:{id:\"minecraft:diamond_boots\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:blast_protection\":4}}}}}");
            command("summon end_crystal " + at(0, 0, -2) + " {ShowBottom:0b}"); // within vanilla attack reach (3)
        }));
        steps.add(waitTicks(20));
        steps.add(new Step() {
            int t;
            LivingEntity bare, armored;
            float bareBefore, armoredBefore, barePredicted, armoredPredicted;

            @Override
            public boolean run() {
                if (t == 0) {
                    net.minecraft.world.entity.boss.enderdragon.EndCrystal crystal = null;
                    for (Entity e : mc.level.entitiesForRendering()) {
                        if (e instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal c) crystal = c;
                        if (e.getType() == EntityType.HUSK && e instanceof LivingEntity living) {
                            if (e.getX() > home.x) bare = living;
                            else armored = living;
                        }
                    }
                    if (crystal == null || bare == null || armored == null) {
                        report.add("FAIL  Damage prediction: setup failed (crystal=" + (crystal != null) + " husks=" + (bare != null) + "/" + (armored != null) + ")");
                        return true;
                    }
                    Vec3 pos = new Vec3(crystal.getX(), crystal.getY(), crystal.getZ());
                    bareBefore = bare.getHealth();
                    armoredBefore = armored.getHealth();
                    barePredicted = free.minced.primary.game.CrystalUtil.explosionDamage(bare, pos, free.minced.primary.game.CrystalUtil.CRYSTAL_POWER, null);
                    armoredPredicted = free.minced.primary.game.CrystalUtil.explosionDamage(armored, pos, free.minced.primary.game.CrystalUtil.CRYSTAL_POWER, null);
                    free.minced.primary.game.CrystalUtil.attack(crystal, false);
                }
                if (++t < 15) return false;
                float bareTaken = bareBefore - bare.getHealth(), armoredTaken = armoredBefore - armored.getHealth();
                boolean bareOk = Math.abs(bareTaken - barePredicted) <= Math.max(0.75f, barePredicted * 0.08f);
                boolean armoredOk = Math.abs(armoredTaken - armoredPredicted) <= Math.max(0.75f, armoredPredicted * 0.08f);
                int armorPoints = armored.getArmorValue();
                report.add((bareOk && armoredOk && bareTaken > 0 ? "PASS  " : "FAIL  ") + String.format(java.util.Locale.ROOT,
                        "Damage prediction 9.4 blocks from a crystal: bare husk predicted %.1f took %.1f; diamond + Blast Prot IV husk (armor %d) predicted %.1f took %.1f",
                        barePredicted, bareTaken, armorPoints, armoredPredicted, armoredTaken));
                return true;
            }
        });
    }

    private static void screenshot(String name) {
        //? if >=1.21.6 {
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1, text -> {
        });
        //?} else {
        /*net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), text -> {
        });
        *///?}
    }

    private static boolean huskAlive() {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getType() == EntityType.HUSK && entity instanceof LivingEntity living && living.isAlive()) return true;
        }
        return false;
    }

    private static void lookAtPoint(Vec3 target) {
        Vec3 eye = mc.player.getEyePosition();
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    /**
     * HeadTracking: Head Aim turns onto the player's head, the look line knows when a player looks at you,
     * and the Toggle Key switches Head Aim off and back on while the module stays enabled.
     */
    private static void headTrackingTest() {
        var module = Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.combat.HeadTracking.class);
        prepare(null);
        steps.add(once(() -> spawnDummy(0, 5))); // facing yaw 180: looking straight at you
        steps.add(waitTicks(30));
        steps.add(new Step() {
            int t, errorsBefore, oldKey;
            boolean watched, aimOffAfterKey, moduleStillOn, aimOnAgain;
            double aimError = 999, driftWhileOff = 999;
            String dummyRotation = "";

            @Override
            public boolean run() {
                Entity dummy = dummy();
                switch (t) {
                    case 0 -> {
                        errorsBefore = errors.size();
                        oldKey = module.toggleKey.getKey();
                        module.toggleKey.setKey(GLFW.GLFW_KEY_H);
                        module.enable();
                        mc.player.setYRot(30); // 30 degrees off the dummy, inside the 90 degree aim FOV
                        mc.player.setXRot(0);
                    }
                    case 40 -> {
                        if (dummy != null) {
                            aimError = angleTo(dummy.getEyePosition());
                            watched = module.isWatching((net.minecraft.world.entity.player.Player) dummy);
                            dummyRotation = String.format(java.util.Locale.ROOT, "dummy yaw=%.0f headYaw=%.0f pitch=%.0f",
                                    dummy.getYRot(), ((LivingEntity) dummy).getYHeadRot(), dummy.getXRot());
                        }
                    }
                    case 45 -> {
                        free.minced.systems.SharedClass.keyPress(GLFW.GLFW_KEY_H); // Toggle Key: Head Aim off
                        aimOffAfterKey = !module.features.get("Head Aim").isEnabled();
                        moduleStillOn = module.isEnabled();
                        mc.player.setYRot(30);
                    }
                    case 65 -> {
                        driftWhileOff = Math.abs(Mth.wrapDegrees(mc.player.getYRot() - 30));
                        spawnDummy(2.5, 6); // off to the side, so its look line is visible in the screenshot
                        mc.player.setYRot(0);
                        mc.player.setXRot(5);
                    }
                    case 95 -> screenshot("selftest-headtracking.png");
                    case 100 -> {
                        free.minced.systems.SharedClass.keyPress(GLFW.GLFW_KEY_H); // and back on
                        aimOnAgain = module.features.get("Head Aim").isEnabled();
                    }
                    default -> {
                    }
                }
                if (++t <= 100) return false;

                module.disable();
                module.toggleKey.setKey(oldKey);
                String error = errors.get(module.getName());
                boolean pass = errors.size() == errorsBefore && aimError < 3 && watched && aimOffAfterKey && moduleStillOn
                        && driftWhileOff < 0.5 && aimOnAgain;
                report.add((pass ? "PASS  " : "FAIL  ") + String.format(java.util.Locale.ROOT,
                        "HeadTracking: aim error from head=%.2f deg, sees player looking at you=%s (%s), toggle key -> aim off=%s (module still on=%s, view drift while off=%.2f), toggle key -> aim on=%s %s (screenshot: screenshots/selftest-headtracking.png)",
                        aimError, watched, dummyRotation, aimOffAfterKey, moduleStillOn, driftWhileOff, aimOnAgain, error == null ? "" : "ERROR " + error));
                return true;
            }
        });
    }

    // ---------------------------------------------------------------- chat, player info, global chat

    private static void chatTests() {
        steps.add(() -> {
            report.add("");
            report.add("== Chat commands, player info, global chat");
            return true;
        });
        prepare(null);

        steps.add(() -> {
            int shown = free.minced.modules.impl.display.JoinMessage.shown;
            report.add((shown > 0 ? "PASS  " : "FAIL  ") + "Join message: shown " + shown + " time(s) after joining the test world");
            return true;
        });
        steps.add(once(() -> {
            mc.gui.getChat().clearMessages(false);
            free.minced.modules.impl.display.JoinMessage.onJoin(); // show it again on a clean chat for the screenshot
        }));
        steps.add(waitTicks(70));
        //? if >=1.21.9 {
        steps.add(once(() -> mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false))));
        //?} else
        /*steps.add(once(() -> mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen(""))));*/
        steps.add(waitTicks(10));
        steps.add(once(() -> screenshot("selftest-joinmessage.png")));
        steps.add(waitTicks(5));
        steps.add(once(() -> mc.setScreen(null)));

        // The click GUI: panels, rounded rects, outlines, text and blur all go through the render pipelines,
        // so this screenshot shows whether they draw right on this Minecraft version.
        steps.add(once(() -> mc.setScreen(Minced.getInstance().getInterfaceScreen())));
        steps.add(waitTicks(40));
        steps.add(once(() -> screenshot("selftest-clickgui.png")));
        steps.add(waitTicks(5));
        steps.add(once(() -> mc.setScreen(null)));

        // ".command" and ",global" never reach the server; "..." is ordinary chat and does
        steps.add(new Step() {
            int t, before, errorsBefore;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    before = chatPackets;
                    mc.player.connection.sendChat(".help");
                    mc.player.connection.sendChat(".nosuchcommand");
                    mc.player.connection.sendChat(".");
                    mc.player.connection.sendChat(",offline global message");
                }
                if (t == 2) mc.player.connection.sendChat("...hey");
                if (++t < 20) return false;
                int sent = chatPackets - before;
                boolean pass = sent == 1 && errors.size() == errorsBefore;
                report.add((pass ? "PASS  " : "FAIL  ") + "Chat: .help, .nosuchcommand, \".\" and \",message\" handled by the client (not sent); \"...hey\" sent as chat. "
                        + "Chat packets sent: " + sent + " (expected 1)");
                return true;
            }
        });

        // a player's server role (scoreboard team prefix) and game mode
        steps.add(once(() -> {
            spawnDummy(0, 3);
            command("team add keyzadmins");
            command("team modify keyzadmins prefix {\"text\":\"[Admin] \",\"color\":\"red\"}");
            command("team join keyzadmins " + DUMMY_NAME);
            MinecraftServer server = mc.getSingleplayerServer();
            if (server != null) server.execute(() -> {
                var fake = free.minced.platform.Platform.fakePlayer(server.overworld(),
                        new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(DUMMY_NAME.getBytes(StandardCharsets.UTF_8)), DUMMY_NAME));
                fake.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });
        }));
        steps.add(waitTicks(30));
        steps.add(new Step() {
            int t, errorsBefore;
            Module esp;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    esp = Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.render.PlayerESP.class);
                    esp.enable();
                    Entity dummy = dummy();
                    if (dummy != null) lookAt(dummy);
                    mc.player.setXRot(mc.player.getXRot() - 10);
                    mc.player.connection.sendChat(".info " + DUMMY_NAME);
                }
                if (++t == 20) screenshot("selftest-playerinfo.png");
                if (t < 25) return false;
                esp.disable();
                var entry = free.minced.primary.game.PlayerInfo.entry(DUMMY_NAME);
                String role = free.minced.primary.game.PlayerInfo.rolePlain(entry), mode = free.minced.primary.game.PlayerInfo.gameMode(entry);
                boolean pass = errors.size() == errorsBefore && "Admin".equals(role) && "Creative".equals(mode);
                report.add((pass ? "PASS  " : "FAIL  ") + "Player info for " + DUMMY_NAME + ": role=" + role + " (expected Admin), game mode=" + mode
                        + " (expected Creative), .info ran (screenshot: screenshots/selftest-playerinfo.png)");
                command("team remove keyzadmins");
                return true;
            }
        });

        // global chat through a test relay (skipped unless one is configured)
        steps.add(new Step() {
            int t;
            String text;

            @Override
            public boolean run() {
                if (System.getProperty("keyz.globalchat.url") == null) {
                    report.add("INFO  Global chat: no test relay configured, skipped");
                    return true;
                }
                var chat = free.minced.systems.globalchat.GlobalChat.get();
                if (text == null) {
                    if (chat.isConnected() && chat.isVerified()) {
                        text = "selftest hello from " + free.minced.platform.Platform.LOADER + " " + System.currentTimeMillis() % 100000;
                        mc.player.connection.sendChat("," + text);
                    } else if (++t > 300) {
                        report.add("FAIL  Global chat: never connected/verified to " + System.getProperty("keyz.globalchat.url")
                                + " (connected=" + chat.isConnected() + ", verified=" + chat.isVerified() + ")");
                        return true;
                    }
                    return false;
                }
                boolean echoed = text.equals(chat.lastText);
                if (!echoed && ++t < 400) return false;
                boolean tagged = echoed && "KeYZ".equals(chat.lastTag); // the relay marks KeYZ Client users [KeYZ] (KeYZCPvP: [CPvP])
                report.add((echoed && tagged ? "PASS  " : "FAIL  ") + "Global chat: connected and verified to the test relay, sent \"," + text
                        + "\" and got it back=" + echoed + ", shown as [" + chat.lastTag + "]");
                return true;
            }
        });
    }

    /** Degrees between where you're looking and {@code point}. */
    private static double angleTo(Vec3 point) {
        Vec3 look = mc.player.getViewVector(1.0f);
        Vec3 to = point.subtract(mc.player.getEyePosition()).normalize();
        return Math.toDegrees(Math.acos(Mth.clamp(look.dot(to), -1.0, 1.0)));
    }

    /**
     * Containers, a mob and the fake player behind a stone wall, with EntityESP, MobESP, PlayerESP and the
     * ArrayList (with a keybind) on. Checks the glow outline is requested and saves a screenshot.
     */
    private static void espVisuals() {
        var handler = Minced.getInstance().getModuleHandler();
        Module[] esp = {handler.get(free.minced.modules.impl.render.EntityESP.class),
                handler.get(free.minced.modules.impl.render.MobESP.class),
                handler.get(free.minced.modules.impl.render.PlayerESP.class)};
        Module arrayList = handler.get(free.minced.modules.impl.display.hud.impl.ArrayListMod.class);
        prepare(null);
        steps.add(once(() -> {
            command("fill " + atBlock(-5, 0, 3) + " " + atBlock(5, 3, 3) + " minecraft:stone"); // the wall
            command("setblock " + atBlock(-3, 0, 5) + " minecraft:chest");
            command("setblock " + atBlock(-1, 0, 5) + " minecraft:furnace");
            command("setblock " + atBlock(1, 0, 5) + " minecraft:barrel");
            command("setblock " + atBlock(3, 0, 5) + " minecraft:ender_chest");
            command("summon husk " + at(-2, 0, 6.5) + " {NoAI:1b,PersistenceRequired:1b}");
            command("summon cow " + at(2, 0, 6.5) + " {NoAI:1b,PersistenceRequired:1b}");
            spawnDummy(0, 7);
        }));
        steps.add(waitTicks(30));
        steps.add(new Step() {
            int t;
            int errorsBefore;
            int oldKey;
            boolean arrayListWasOn;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    oldKey = esp[2].getKey();
                    esp[2].setKey(GLFW.GLFW_KEY_P); // so the ArrayList shows a keybind
                    arrayListWasOn = arrayList.isEnabled();
                    if (!arrayListWasOn) arrayList.enable();
                    for (Module m : esp) if (!m.isEnabled()) m.enable();
                    mc.player.setYRot(0);
                    mc.player.setXRot(10);
                }
                if (++t == 40) {
                    screenshot("selftest-esp.png");
                }
                if (t < 50) return false;

                Entity dummy = dummy(), husk = null, cow = null;
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e.getType() == EntityType.HUSK) husk = e;
                    if (e.getType() == EntityType.COW) cow = e;
                }
                boolean playerGlow = dummy != null && mc.shouldEntityAppearGlowing(dummy);
                boolean mobGlow = husk != null && mc.shouldEntityAppearGlowing(husk) && cow != null && mc.shouldEntityAppearGlowing(cow);
                boolean selfGlow = mc.shouldEntityAppearGlowing(mc.player);

                for (Module m : esp) m.disable();
                if (!arrayListWasOn) arrayList.disable();
                esp[2].setKey(oldKey);
                command("fill " + atBlock(-5, 0, 3) + " " + atBlock(5, 3, 7) + " minecraft:air");
                command("kill @e[type=husk]");
                command("kill @e[type=cow]");

                StringBuilder names = new StringBuilder();
                for (Module m : esp) {
                    String error = errors.get(m.getName());
                    names.append(m.getName()).append(error == null ? " ok; " : " ERROR " + error + "; ");
                }
                boolean pass = errors.size() == errorsBefore && playerGlow && mobGlow && !selfGlow;
                report.add((pass ? "PASS  " : "FAIL  ") + "ESP behind a wall: " + names
                        + "player glow=" + playerGlow + " mob glow=" + mobGlow + " own glow=" + selfGlow
                        + " (screenshot: screenshots/selftest-esp.png)");
                return true;
            }
        });
    }

    /** Survival: CreativeFlight lets you double-tap jump to fly, flies at its speed, hovers, and gives flight back on disable. */
    private static void creativeFlightTest() {
        var flight = Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.movement.CreativeFlight.class);
        prepare(null);
        steps.add(new Step() {
            int t;
            int errorsBefore;
            boolean allowed, flying;
            Vec3 start, stop;
            double hoverDrop;

            @Override
            public boolean run() {
                switch (t) {
                    case 0 -> {
                        errorsBefore = errors.size();
                        command(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f 0 0", home.x, home.y + 40, home.z));
                        flight.enable();
                    }
                    case 3 -> {
                        allowed = mc.player.getAbilities().mayfly;
                        mc.options.keyJump.setDown(true); // double-tap jump
                    }
                    case 5 -> mc.options.keyJump.setDown(false);
                    case 7 -> mc.options.keyJump.setDown(true);
                    case 9 -> mc.options.keyJump.setDown(false);
                    case 12 -> {
                        flying = mc.player.getAbilities().flying;
                        start = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
                        mc.options.keyUp.setDown(true);
                    }
                    case 22 -> {
                        mc.options.keyUp.setDown(false);
                        stop = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
                    }
                    case 30 -> hoverDrop = stop.y - mc.player.getY();
                    default -> {
                    }
                }
                if (++t <= 30) return false;

                flight.disable();
                boolean givenBack = !mc.player.getAbilities().mayfly && !mc.player.getAbilities().flying;
                double distance = Math.hypot(stop.x - start.x, stop.z - start.z);
                resetPlayer();
                String error = errors.get(flight.getName());
                // 20 blocks/s for 10 ticks is 10 blocks; vanilla creative flying would be about 5
                boolean pass = errors.size() == errorsBefore && allowed && flying && distance > 7 && Math.abs(hoverDrop) < 0.2 && givenBack;
                report.add((pass ? "PASS  " : "FAIL  ") + String.format(java.util.Locale.ROOT,
                        "CreativeFlight in survival: allowFlying=%s flyingAfterDoubleTap=%s 10-tick distance=%.2f hoverDrop=%.2f flightRemovedOnDisable=%s %s",
                        allowed, flying, distance, hoverDrop, givenBack, error == null ? "" : "ERROR " + error));
                return true;
            }
        });
    }

    /** Draws a bow with Trajectories on and saves a screenshot of the predicted arc mid-draw. */
    private static void trajectoriesVisual() {
        Module trajectories = Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.render.Trajectories.class);
        prepare("item replace entity @p hotbar.0 with bow");
        steps.add(once(() -> command("item replace entity @p hotbar.1 with arrow 64")));
        steps.add(waitTicks(10));
        steps.add(new Step() {
            int t;
            int errorsBefore;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    mc.player.setYRot(0);
                    mc.player.setXRot(-15); // a bit upwards, so the arc is long and lands on the ground ahead
                    trajectories.enable();
                    mc.options.keyUse.setDown(true);
                }
                if (++t == 25) {
                    screenshot("selftest-trajectories.png");
                    report.add(String.format(java.util.Locale.ROOT, "INFO  Trajectories: bow drawn=%s for %d ticks when the screenshot was taken",
                            mc.player.isUsingItem(), mc.player.getTicksUsingItem()));
                }
                if (t < 30) return false;
                mc.options.keyUse.setDown(false);
                trajectories.disable();
                String error = errors.get(trajectories.getName());
                report.add((errors.size() == errorsBefore ? "PASS  " : "FAIL  ") + "Trajectories with a drawn bow: "
                        + (error == null ? "no errors" : "ERROR " + error) + " (screenshot: screenshots/selftest-trajectories.png)");
                return true;
            }
        });
    }

    private static void playerAttackCase(String name, Module module, boolean jump, Runnable configure, Runnable restore) {
        prepare(null);
        steps.add(once(() -> spawnDummy(2.5, 0)));
        steps.add(waitTicks(30));
        steps.add(once(() -> {
            configure.run();
            Entity dummy = dummy();
            if (dummy != null) lookAt(dummy);
            if (jump) mc.options.keyJump.setDown(true);
            attackPackets = 0;
            module.enable();
        }));
        steps.add(expect(name, 100, () -> {
            Entity dummy = dummy();
            if (dummy != null && !(module instanceof AttackAura)) lookAt(dummy);
            return attackPackets > 0;
        }, () -> {
            Entity dummy = dummy();
            return "dummyOnClient=" + (dummy != null)
                    + (dummy == null ? "" : String.format(java.util.Locale.ROOT, " dist=%.2f canHit=%s spectator=%s", mc.player.distanceTo(dummy), dummy.isPickable(), dummy.isSpectator()))
                    + " targetedEntity=" + (mc.crosshairPickEntity == null ? null : mc.crosshairPickEntity.getType().toShortString())
                    + " " + crosshairDetails() + (module instanceof AutoAttack ? " autoCrit=" + callPrivate(module, "autoCrit") : "")
                    + " auraTarget=" + AttackAura.target;
        }));
        steps.add(once(() -> {
            module.disable();
            mc.options.keyJump.setDown(false);
            restore.run();
        }));
    }

    /** Aura on the player with the player visuals on, a screenshot, and any errors those modules throw. */
    private static void playerVisuals(AttackAura aura) {
        Module[] visuals = {
                Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.display.hud.impl.TargetHUD.class),
                Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.render.PlayerESP.class),
                Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.render.TargetESP.class),
                Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.render.Arrows.class)};
        prepare(null);
        steps.add(once(() -> spawnDummy(2.5, 2)));
        steps.add(waitTicks(30));
        steps.add(new Step() {
            int t;
            int errorsBefore;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    setMultiBox(aura, "targets", "Players", true);
                    setMultiBox(aura, "targets", "Nakeds", true);
                    setMultiBox(visuals[1], "elements", "NameTags", true);
                    setMultiBox(visuals[1], "elements", "Armor", true);
                    setMultiBox(visuals[3], "targets", "Players", true);
                    aura.enable();
                    for (Module m : visuals) if (!m.isEnabled()) m.enable();
                    Entity dummy = dummy();
                    if (dummy != null) lookAt(dummy);
                    mc.player.setXRot(mc.player.getXRot() + 15); // dummy a bit above the crosshair so its ESP isn't hidden behind TargetHUD
                }
                if (++t == 50) {
                    screenshot("selftest-players.png");
                }
                if (t < 70) return false;
                aura.disable();
                for (Module m : visuals) m.disable();
                setMultiBox(aura, "targets", "Players", false);
                setMultiBox(aura, "targets", "Nakeds", false);
                StringBuilder names = new StringBuilder();
                for (Module m : visuals) {
                    String error = errors.get(m.getName());
                    names.append(m.getName()).append(error == null ? " ok; " : " ERROR " + error + "; ");
                }
                String auraError = errors.get(aura.getName());
                report.add((errors.size() == errorsBefore ? "PASS  " : "FAIL  ") + "player visuals with AttackAura on the player: " + names
                        + "AttackAura " + (auraError == null ? "ok" : "ERROR " + auraError) + " (screenshot: screenshots/selftest-players.png)");
                return true;
            }
        });
    }

    /** TargetHUD without AttackAura: a hand hit on the player shows them, and they're dropped ~5 s after the last hit. */
    private static void targetHudTest() {
        Module hud = Minced.getInstance().getModuleHandler().get(free.minced.modules.impl.display.hud.impl.TargetHUD.class);
        prepare(null);
        steps.add(once(() -> spawnDummy(2.5, 0)));
        steps.add(waitTicks(30));
        steps.add(new Step() {
            int t, errorsBefore;
            boolean shownAfterHit, shownWithoutChat;
            Entity dummy;

            @Override
            public boolean run() {
                if (t == 0) {
                    errorsBefore = errors.size();
                    AttackAura.target = null;
                    if (!hud.isEnabled()) hud.enable();
                    dummy = dummy();
                    if (dummy != null) {
                        lookAt(dummy);
                        free.minced.primary.game.KeyPresser.pressAttackOn(new net.minecraft.world.phys.EntityHitResult(dummy));
                    }
                }
                if (t == 10) {
                    shownAfterHit = dummy != null && free.minced.modules.impl.display.hud.impl.TargetHUD.getTarget() == dummy;
                    screenshot("selftest-targethud.png");
                }
                if (++t < 130) return false; // 6.5 s
                shownWithoutChat = free.minced.modules.impl.display.hud.impl.TargetHUD.getTarget() != null;
                String error = errors.get(hud.getName());
                boolean pass = errors.size() == errorsBefore && shownAfterHit && !shownWithoutChat;
                report.add((pass ? "PASS  " : "FAIL  ") + "TargetHUD without AttackAura: shows the player you hit=" + shownAfterHit
                        + ", gone 6.5 s later=" + !shownWithoutChat + (error == null ? "" : " ERROR " + error) + " (screenshot: screenshots/selftest-targethud.png)");
                return true;
            }
        });
    }

    /** Spawns (or moves) a server-side fake player; the client gets it like any other player on a server. */
    private static void spawnDummy(double dx, double dz) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || home == null) return;
        double x = home.x + dx, y = home.y, z = home.z + dz;
        server.execute(() -> {
            net.minecraft.server.level.ServerLevel world = server.overworld();
            net.minecraft.server.level.ServerPlayer fake = free.minced.platform.Platform.fakePlayer(world,
                    new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(DUMMY_NAME.getBytes(StandardCharsets.UTF_8)), DUMMY_NAME));
            //? if >=1.21.5 {
            fake.snapTo(x, y, z, 180, 0);
            //?} else
            /*fake.moveTo(x, y, z, 180, 0);*/
            fake.setYHeadRot(180); // head faces the same way (north, toward home), like a real player looking there
            fake.setYBodyRot(180);
            if (world.getEntity(fake.getUUID()) == null) {
                server.getPlayerList().broadcastAll(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(fake)));
                //? if <1.20.2 {
                /*// 1.20.1's add-player packet has no head rotation and the server only sends head turns: turn it once
                fake.setYHeadRot(0);
                *///?}
                world.addFreshEntity(fake);
                //? if <1.20.2 {
                /*server.execute(() -> fake.setYHeadRot(180));
                *///?}
            }
        });
    }

    private static Entity dummy() {
        for (net.minecraft.world.entity.player.Player player : mc.level.players()) {
            if (player != mc.player && DUMMY_NAME.equals(Compat.profileName(player.getGameProfile()))) return player;
        }
        return null;
    }

    private static void lookAt(Entity entity) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 target = entity.getBoundingBox().getCenter();
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    /** Ticks or unticks one option of a multi-choice setting on one of our modules (by field name). */
    private static void setMultiBox(Object module, String field, String option, boolean on) {
        try {
            Field f = module.getClass().getDeclaredField(field);
            f.setAccessible(true);
            var setting = ((MultiBoxSetting) f.get(module)).get(option);
            if (on) setting.enable();
            else setting.disable();
        } catch (ReflectiveOperationException e) {
            report.add("could not set " + module.getClass().getSimpleName() + "." + field + "." + option + ": " + e);
        }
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
            Compat.setSelectedSlot(mc.player.getInventory(), 0);
        }));
        steps.add(waitTicks(30));
    }

    private static void resetPlayer() {
        if (home == null) return;
        command(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f 0 0", home.x, home.y, home.z));
        mc.player.setDeltaMovement(Vec3.ZERO);
    }

    private static String atBlock(int dx, int dy, int dz) {
        return (int) Math.floor(home.x + dx) + " " + (int) Math.floor(home.y + dy) + " " + (int) Math.floor(home.z + dz);
    }

    private static String at(double dx, double dy, double dz) {
        return String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", home.x + dx, home.y + dy, home.z + dz);
    }

    private static boolean husksHurt() {
        for (Entity entity : mc.level.entitiesForRendering()) {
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
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getType() != EntityType.HUSK || !(entity instanceof LivingEntity living)) continue;
            husks.append(String.format(java.util.Locale.ROOT, "[alive=%s hp=%.1f dist=%.2f]", living.isAlive(), living.getHealth(), mc.player.distanceTo(living)));
        }
        return String.format(java.util.Locale.ROOT, "cooldown=%.2f auraTarget=%s husks=%s player=(%.2f, %.2f, %.2f) onGround=%s",
                mc.player.getAttackStrengthScale(0.5f), AttackAura.target, husks, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.onGround());
    }

    /** What the game's crosshair says vs. a plain ray-vs-hitbox test against the husk. */
    private static String crosshairDetails() {
        Vec3 eye = mc.player.getEyePosition(1.0f);
        Vec3 look = mc.player.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(3.0));
        String boxHit = "no husk";
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getType() == EntityType.HUSK && entity.isAlive()) {
                boxHit = String.valueOf(entity.getBoundingBox().clip(eye, end).isPresent());
            }
        }
        net.minecraft.world.phys.EntityHitResult viaProjectileUtil = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                mc.player, eye, end, mc.player.getBoundingBox().expandTowards(look.scale(3.0)).inflate(1.0), e -> !e.isSpectator() && e.isPickable(), 9.0);
        return "crosshair=" + (mc.hitResult == null ? null : mc.hitResult.getType())
                + " rayHitsHuskBox=" + boxHit
                + " projectileUtil=" + (viaProjectileUtil == null ? null : viaProjectileUtil.getEntity().getType())
                + " cameraIsPlayer=" + (mc.getCameraEntity() == mc.player)
                + String.format(java.util.Locale.ROOT, " yaw=%.1f pitch=%.1f", mc.player.getYRot(), mc.player.getXRot());
    }

    private static void lookAtHusk() {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getType() != EntityType.HUSK || !entity.isAlive()) continue;
            Vec3 eye = mc.player.getEyePosition();
            Vec3 target = entity.getBoundingBox().getCenter();
            double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
            mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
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
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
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
                Item offhand = mc.player.getOffhandItem().getItem();
                report.add("FAIL  " + name + "  (offhand=" + offhand + ", selected slot=" + Compat.selectedSlot(mc.player.getInventory())
                        + ", screen=" + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName())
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
            Path file = mc.gameDirectory.toPath().resolve("selftest-report.txt");
            Files.write(file, out, StandardCharsets.UTF_8);
            LOG.info("[SelfTest] report written to {}", file.toAbsolutePath());
        } catch (Exception e) {
            LOG.error("[SelfTest] could not write report", e);
        }
        out.forEach(line -> LOG.info("[SelfTest] {}", line));
        mc.stop();
    }
}
