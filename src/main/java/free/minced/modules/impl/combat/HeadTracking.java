package free.minced.modules.impl.combat;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.input.binds.InputEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.font.Fonts;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.game.PlayerHandler;
import free.minced.systems.setting.impl.*;
import java.awt.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Head tracking:
 * - Look Lines: a line from each player's eyes showing where they're looking (orange when it points at you).
 * - Head Aim: smoothly turns your view onto the nearest target's head.
 * The Toggle Key switches Head Aim (or the lines) on and off while the module stays enabled.
 */
@ModuleDescriptor(name = "HeadTracking", category = ModuleCategory.COMBAT)
public class HeadTracking extends Module {

    public final MultiBoxSetting features = new MultiBoxSetting("Features", this, "Look Lines", "Head Aim");

    public final BindSetting toggleKey = new BindSetting("Toggle Key", this, -1);
    public final ModeSetting toggles = new ModeSetting("Toggle Key Controls", this, "Head Aim", "Head Aim", "Look Lines", "Both");

    public final NumberSetting lineLength = new NumberSetting("Line Length", this, 20, 3, 64, 1, () -> !features.get("Look Lines").isEnabled());
    public final BooleanSetting warnWatched = new BooleanSetting("Orange If Watching You", this, true, () -> !features.get("Look Lines").isEnabled());

    public final NumberSetting aimRange = new NumberSetting("Aim Range", this, 6, 3, 30, 0.5, () -> !features.get("Head Aim").isEnabled());
    public final NumberSetting aimFov = new NumberSetting("Aim FOV", this, 90, 10, 180, 5, () -> !features.get("Head Aim").isEnabled());
    public final NumberSetting aimSpeed = new NumberSetting("Aim Speed", this, 5, 1, 10, 1, () -> !features.get("Head Aim").isEnabled());
    public final MultiBoxSetting aimTargets = new MultiBoxSetting("Aim Targets", this, () -> !features.get("Head Aim").isEnabled(), "Players", "Mobs", "Animals");
    public final BooleanSetting onlyWhileAttacking = new BooleanSetting("Only While Attacking", this, false, () -> !features.get("Head Aim").isEnabled());
    public final BooleanSetting throughWalls = new BooleanSetting("Aim Through Walls", this, false, () -> !features.get("Head Aim").isEnabled());

    private static final Color WATCHED = new Color(255, 120, 30);

    private LivingEntity aimTarget;
    private long lastFrame;
    /** When the toggle key was last pressed (for the on-screen "on/off" label). */
    private long toggledAt;
    private String toggledText = "";
    private boolean toggledOn;

    public HeadTracking() {
        features.get("Look Lines").setEnabled(true);
        features.get("Head Aim").setEnabled(true);
        aimTargets.get("Players").setEnabled(true);
    }

    @Override
    public void onEvent(Event event) {
        if (mc.player == null || mc.level == null) return;

        if (event instanceof InputEvent input) {
            int key = toggleKey.getKey();
            if (key > 0 && input.getButtonOrKey() == key && (input.getType() == 0) == (key <= 4)) onToggleKey();
        } else if (event instanceof UpdatePlayerEvent) {
            aimTarget = features.get("Head Aim").isEnabled() && mc.screen == null ? findTarget() : null;
        } else if (event instanceof Render3DEvent) {
            if (features.get("Look Lines").isEnabled()) drawLookLines();
            aimAtHead();
        } else if (event instanceof Render2DEvent e) {
            drawToggleLabel(e);
        }
    }

    // ---------------------------------------------------------------- toggle key

    private void onToggleKey() {
        var aim = features.get("Head Aim");
        var lines = features.get("Look Lines");
        if (toggles.is("Head Aim")) {
            aim.toggle();
            toggledOn = aim.isEnabled();
            toggledText = "Head Aim";
        } else if (toggles.is("Look Lines")) {
            lines.toggle();
            toggledOn = lines.isEnabled();
            toggledText = "Look Lines";
        } else {
            toggledOn = !(aim.isEnabled() || lines.isEnabled());
            aim.setEnabled(toggledOn);
            lines.setEnabled(toggledOn);
            toggledText = "Head Tracking";
        }
        if (!aim.isEnabled()) aimTarget = null;
        toggledAt = System.currentTimeMillis();
    }

    /** Shows "Head Aim ON/OFF" under the crosshair for a moment after the toggle key is pressed. */
    private void drawToggleLabel(Render2DEvent e) {
        long age = System.currentTimeMillis() - toggledAt;
        if (toggledAt == 0 || age > 1500) return;
        int alpha = (int) (255 * Math.min(1.0, (1500 - age) / 300.0));
        if (alpha < 8) return;
        String text = toggledText + (toggledOn ? " ON" : " OFF");
        Color color = toggledOn ? new Color(80, 255, 120, alpha) : new Color(255, 80, 80, alpha);
        float x = mc.getWindow().getGuiScaledWidth() / 2f, y = mc.getWindow().getGuiScaledHeight() / 2f + 12;
        Fonts.SEMI_15.drawCenteredString(e.getStack(), text, x, y, color.getRGB());
    }

    // ---------------------------------------------------------------- look lines

    private void drawLookLines() {
        float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double length = lineLength.getValue().doubleValue();
        for (Player player : mc.level.players()) {
            if (player == mc.player || !player.isAlive()) continue;

            Vec3 eye = player.getPosition(delta).add(0, player.getEyeHeight(), 0);
            Vec3 end = eye.add(lookVec(player, delta).scale(length));
            BlockHitResult block = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            boolean hitBlock = block != null && block.getType() == HitResult.Type.BLOCK;
            if (hitBlock) end = block.getLocation();

            Color color = warnWatched.isEnabled() && isLookingAtYou(eye, end) ? WATCHED : getTheme().getAccentColor();
            DrawHandler.drawLine(eye, end, color);
            if (hitBlock) {
                DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(new AABB(end, end).inflate(0.08), color, 2f));
            }
        }
    }

    /**
     * Where a player's head is facing. Uses the head yaw (what the game draws), not the body yaw,
     * which can lag behind or differ from where they're actually looking.
     */
    private static Vec3 lookVec(Player player, float delta) {
        float yaw = Mth.rotLerp(delta, player.yHeadRotO, player.yHeadRot);
        return Vec3.directionFromRotation(player.getViewXRot(delta), yaw);
    }

    /** Does the look ray from {@code eye} to {@code end} pass through you? */
    private boolean isLookingAtYou(Vec3 eye, Vec3 end) {
        return mc.player.getBoundingBox().inflate(0.3).clip(eye, end).isPresent();
    }

    /** True if {@code player}'s look line currently points at you (used by the self-test). */
    public boolean isWatching(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(lookVec(player, 1.0f).scale(lineLength.getValue().doubleValue()));
        BlockHitResult block = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (block != null && block.getType() == HitResult.Type.BLOCK) end = block.getLocation();
        return isLookingAtYou(eye, end);
    }

    // ---------------------------------------------------------------- head aim

    /** The valid target whose head is closest to your crosshair, within range and the aim FOV. */
    private LivingEntity findTarget() {
        LivingEntity best = null;
        double bestAngle = aimFov.getValue().doubleValue() / 2.0;
        double range = aimRange.getValue().doubleValue();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0f);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive() || living instanceof ArmorStand) continue;
            if (!isTarget(living)) continue;
            Vec3 head = living.getEyePosition();
            if (eye.distanceToSqr(head) > range * range) continue;
            if (!throughWalls.isEnabled() && !mc.player.hasLineOfSight(living)) continue;
            double angle = Math.toDegrees(Math.acos(Mth.clamp(look.dot(head.subtract(eye).normalize()), -1.0, 1.0)));
            if (angle < bestAngle) {
                bestAngle = angle;
                best = living;
            }
        }
        return best;
    }

    private boolean isTarget(LivingEntity entity) {
        if (Minced.getInstance().getPartnerHandler().isFriend(entity)) return false;
        if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(entity)) return false;
        return (entity instanceof Player && aimTargets.get("Players").isEnabled())
                || (entity instanceof Enemy && aimTargets.get("Mobs").isEnabled())
                || (entity instanceof Animal && aimTargets.get("Animals").isEnabled());
    }

    /** Runs every frame: eases your view onto the target's head through the game's own mouse-look method. */
    private void aimAtHead() {
        long now = System.nanoTime();
        double frameSeconds = lastFrame == 0 ? 0.0 : Math.min((now - lastFrame) / 1.0E9, 0.1);
        lastFrame = now;
        if (aimTarget == null || mc.screen != null || !aimTarget.isAlive() || !features.get("Head Aim").isEnabled()) return;
        if (onlyWhileAttacking.isEnabled() && !mc.options.keyAttack.isDown()) return;

        float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 head = aimTarget.getPosition(delta).add(0, aimTarget.getEyeHeight(), 0);
        float[] angles = PlayerHandler.calcAngle(head);
        if (angles == null) return;
        float yawDelta = Mth.wrapDegrees(angles[0] - mc.player.getYRot());
        float pitchDelta = angles[1] - mc.player.getXRot();
        if (Math.abs(yawDelta) < 0.3f && Math.abs(pitchDelta) < 0.3f) return;

        // fraction of the remaining turn covered per tick (speed 1 = 8%, 10 = 80%), scaled to this frame's length
        double perTick = aimSpeed.getValue().doubleValue() * 0.08;
        double fraction = 1.0 - Math.pow(1.0 - perTick, frameSeconds * 20.0);
        // changeLookDirection takes mouse movement and multiplies it by 0.15 to get degrees
        mc.player.turn(yawDelta * fraction / 0.15, pitchDelta * fraction / 0.15);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        aimTarget = null;
        lastFrame = 0;
    }
}
