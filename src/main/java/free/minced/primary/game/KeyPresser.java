package free.minced.primary.game;

import free.minced.mixin.accesors.IKeyBinding;
import free.minced.primary.IHolder;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Lets modules act through Minecraft's own key handling instead of hand-built packets.
 * <p>
 * A press bumps a key binding's press counter, the same thing a real key-down does. The game
 * consumes it on its next input pass ({@code MinecraftClient.handleInputEvents}), which handles
 * hotbar keys first, then swap-hands, then attack/use. So "hotbar 3 + use" in one step selects
 * slot 3 and uses it in the same tick, through the vanilla code path and packets.
 * <p>
 * {@link #sequence} runs its first step now and each later step right after the next input pass,
 * so every step sees the result of the presses made by the step before it.
 */
public final class KeyPresser implements IHolder {
    private static final Deque<Runnable> pending = new ArrayDeque<>();
    private static final Set<KeyBinding> pressedKeys = new HashSet<>();
    private static int ticksBlockedByScreen;
    private static float[] useRotation;

    private KeyPresser() {
    }

    /** True when key presses will be handled next tick: in game, with no screen open. */
    public static boolean canPress() {
        return mc.player != null && mc.world != null && mc.currentScreen == null;
    }

    public static boolean isBusy() {
        return !pending.isEmpty();
    }

    public static void press(KeyBinding key) {
        IKeyBinding binding = (IKeyBinding) key;
        binding.setTimesPressed(binding.getTimesPressed() + 1);
        pressedKeys.add(key);
        if (free.minced.selftest.SelfTest.ACTIVE) {
            org.apache.logging.log4j.LogManager.getLogger("KeYZ KeyPresser").info("press {} (selected slot {})", key.getBoundKeyTranslationKey(), mc.player == null ? -1 : mc.player.getInventory().getSelectedSlot());
        }
    }

    /** Whether the key this binding is bound to is physically held down right now. */
    public static boolean isPhysicallyHeld(KeyBinding key) {
        InputUtil.Key bound = InputUtil.fromTranslationKey(key.getBoundKeyTranslationKey());
        if (bound.getCode() < 0) return false;
        if (bound.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), bound.getCode()) == GLFW.GLFW_PRESS;
        }
        return InputUtil.isKeyPressed(mc.getWindow(), bound.getCode());
    }

    /** Presses the hotbar key for {@code slot} (0-8), unless that slot is already selected. */
    public static void selectHotbar(int slot) {
        if (mc.player == null || slot < 0 || slot > 8) return;
        if (mc.player.getInventory().getSelectedSlot() == slot) return;
        press(mc.options.hotbarKeys[slot]);
    }

    /** Presses use; the use-item packet carries this rotation instead of where the camera looks. */
    public static void pressUse(float yaw, float pitch) {
        useRotation = new float[]{yaw, pitch};
        press(mc.options.useKey);
    }

    // ------------------------------------------------ clicks on a chosen block or entity

    private static final Deque<net.minecraft.util.hit.HitResult> useTargets = new ArrayDeque<>();
    private static final Deque<net.minecraft.util.hit.HitResult> attackTargets = new ArrayDeque<>();
    private static net.minecraft.util.hit.HitResult savedCrosshair;
    private static boolean overriding;

    /**
     * Presses use, aimed at {@code target} (a block face or entity) instead of whatever the crosshair is on.
     * The click still goes through the game's own right-click code; several can be queued in one tick.
     */
    public static void pressUseOn(net.minecraft.util.hit.HitResult target) {
        useTargets.add(target);
        press(mc.options.useKey);
    }

    /** Presses attack, aimed at {@code target} instead of whatever the crosshair is on. */
    public static void pressAttackOn(net.minecraft.util.hit.HitResult target) {
        attackTargets.add(target);
        press(mc.options.attackKey);
    }

    /** Called at the start of doItemUse / doAttack: points the crosshair at the next queued target for this one click. */
    public static void beginClick(boolean attack) {
        net.minecraft.util.hit.HitResult target = (attack ? attackTargets : useTargets).poll();
        if (target == null) return;
        savedCrosshair = mc.crosshairTarget;
        overriding = true;
        mc.crosshairTarget = target;
    }

    /** Called at the end of doItemUse / doAttack: puts the real crosshair target back. */
    public static void endClick() {
        if (!overriding) return;
        mc.crosshairTarget = savedCrosshair;
        savedCrosshair = null;
        overriding = false;
    }

    /** Read by the interactItem hook; returns null when no rotation was requested. */
    public static float[] takeUseRotation() {
        float[] rotation = useRotation;
        useRotation = null;
        return rotation;
    }

    public static void sequence(Runnable... steps) {
        if (steps.length == 0) return;
        ticksBlockedByScreen = 0;
        steps[0].run();
        for (int i = 1; i < steps.length; i++) {
            if (steps[i] != null) pending.add(steps[i]);
        }
    }

    /** Called right after the game has processed this tick's key presses. */
    public static void onInputHandled() {
        pressedKeys.clear();
        useRotation = null; // a use press that didn't go through must not rotate a later right-click
        useTargets.clear(); // nor aim a later click
        attackTargets.clear();
        ticksBlockedByScreen = 0;
        if (pending.isEmpty()) return;
        if (mc.player == null) {
            pending.clear();
            return;
        }
        pending.poll().run();
    }

    /** Called at the end of every client tick. Input passes don't run while a screen is open. */
    public static void onClientTick() {
        if (pending.isEmpty() && pressedKeys.isEmpty()) return;
        if (mc.player == null || mc.currentScreen != null) {
            if (++ticksBlockedByScreen > 20) cancel();
        }
    }

    /** Drops queued steps and unconsumed presses, so they don't fire after a screen closes. */
    public static void cancel() {
        pending.clear();
        for (KeyBinding key : pressedKeys) ((IKeyBinding) key).setTimesPressed(0);
        pressedKeys.clear();
        useRotation = null;
        useTargets.clear();
        attackTargets.clear();
        ticksBlockedByScreen = 0;
    }
}
