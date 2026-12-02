package free.minced.modules.impl.combat;

import free.minced.compat.Effects;
import free.minced.compat.FallDistance;


import free.minced.events.impl.render.Render3DEvent;
import free.minced.modules.impl.movement.Flight;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.game.PlayerHandler;
import free.minced.systems.setting.impl.BooleanSetting;

@ModuleDescriptor(name = "AutoAttack", category = ModuleCategory.COMBAT)

public class AutoAttack extends Module {
    public final BooleanSetting pauseEating = new BooleanSetting("Pause If Eating", this, true);
    /** Crits while you're jumping or in the air; normal hits while you're on the ground and not jumping. */
    public final BooleanSetting onlyCriticals = new BooleanSetting("Only Criticals", this, true);
    public final BooleanSetting keyPresses = new BooleanSetting("Key Presses", this, true);

    /** Turns your view onto the nearest target so the crosshair stays on it. */
    public final BooleanSetting autoLock = new BooleanSetting("Auto Lock", this, false);
    public final NumberSetting lockRange = new NumberSetting("Lock Range", this, 4.5f, 3f, 8f, 0.5f, () -> !autoLock.isEnabled());
    public final NumberSetting lockFov = new NumberSetting("Lock FOV", this, 90, 20, 180, 5, () -> !autoLock.isEnabled());
    public final NumberSetting lockSpeed = new NumberSetting("Lock Speed", this, 5, 1, 10, 1, () -> !autoLock.isEnabled());
    public final MultiBoxSetting lockTargets = new MultiBoxSetting("Lock Targets", this, () -> !autoLock.isEnabled(), "Players", "Mobs", "Animals");

    {
        lockTargets.get("Players").enable();
        lockTargets.get("Mobs").enable();
    }

    private int delay;
    private LivingEntity lockTarget;
    private long lastLockFrame;

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent) {
            lockTarget = autoLock.isEnabled() && mc.currentScreen == null ? findLockTarget() : null;

            if (mc.player.isUsingItem() && pauseEating.isEnabled()) {
                return;
            }

            if (delay > 0) {
                delay--;
                return;
            }

            if (!autoCrit()) return;

            Entity ent = mc.targetedEntity;
            if (ent != null) {
                boolean isBeforeSprint = mc.player.isSprinting();
                boolean crit = onlyCriticals.isEnabled() && !mc.player.isOnGround();
                if (keyPresses.isEnabled() && KeyPresser.canPress()) {
                    if (KeyPresser.isBusy()) return;
                    if (crit) {
                        PlayerHandler.disableSprint();
                    }
                    // the attack key runs the game's own attack: crosshair target, swing, cooldown
                    KeyPresser.sequence(
                            () -> KeyPresser.press(mc.options.attackKey),
                            () -> {
                                if (crit && isBeforeSprint) PlayerHandler.enableSprint();
                            });
                    delay = 10;
                    return;
                }
                if (crit) {
                    PlayerHandler.disableSprint();
                }
                mc.interactionManager.attackEntity(mc.player, ent);
                CombatCompat.swingMainHand(mc.player);
                delay = 10;
                if (crit && isBeforeSprint) {
                    PlayerHandler.enableSprint();
                }
            }

        } else if (e instanceof Render3DEvent) {
            aimAtLockTarget();
        }
    }

    @Override
    public void onDisable() {
        delay = 0;
        lockTarget = null;
        super.onDisable();
    }

    private boolean autoCrit() {
        boolean reasonForSkipCrit = !onlyCriticals.isEnabled()
                || mc.player.getAbilities().flying
                || CombatCompat.hasEffect(mc.player, Effects.LEVITATION)
                || (mc.player.isFallFlying() || Minced.getInstance().getModuleHandler().get(Flight.class).isEnabled())
                || CombatCompat.hasEffect(mc.player, Effects.BLINDNESS)
                || PlayerHandler.isPlayerInWeb()
                || mc.world.getBlockState(mc.player.getBlockPos()).getBlock() == Blocks.LADDER;

        if (PlayerHandler.getAttackStrengthScale(0.5f) < (mc.player.isOnGround() ? 1f : 0.9f))
            return false;

        if (mc.player.isInLava())
            return true;

        if (!mc.options.jumpKey.isPressed() && PlayerHandler.isAboveWater())
            return true;

        if (reasonForSkipCrit)
            return true;

        // on the ground and not about to jump: no crit is coming, so hit normally
        if (mc.player.isOnGround() && !mc.options.jumpKey.isPressed())
            return true;

        // jumping: wait for the way down, where the hit is a crit
        return !mc.player.isOnGround() && FallDistance.of(mc.player) > 0.0f;
    }

    // ---------------------------------------------------------------- Auto Lock

    /** The valid target closest to your crosshair, within range and the lock FOV. */
    private LivingEntity findLockTarget() {
        LivingEntity best = null;
        double bestAngle = lockFov.getValue().doubleValue() / 2.0;
        double range = lockRange.getValue().doubleValue();
        Vec3d eye = mc.player.getEyePos();
        Vec3d look = mc.player.getRotationVec(1.0f);
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive() || living instanceof ArmorStandEntity) continue;
            if (!isLockTarget(living)) continue;
            if (eye.squaredDistanceTo(closestPoint(eye, living.getBoundingBox())) > range * range) continue;
            if (!mc.player.canSee(living)) continue;
            double angle = Math.toDegrees(Math.acos(MathHelper.clamp(look.dotProduct(aimPoint(living).subtract(eye).normalize()), -1.0, 1.0)));
            if (angle < bestAngle) {
                bestAngle = angle;
                best = living;
            }
        }
        return best;
    }

    private boolean isLockTarget(LivingEntity entity) {
        if (Minced.getInstance().getPartnerHandler().isFriend(entity)) return false;
        if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(entity)) return false;
        return (entity instanceof PlayerEntity && lockTargets.get("Players").isEnabled())
                || (entity instanceof Monster && lockTargets.get("Mobs").isEnabled())
                || (entity instanceof AnimalEntity && lockTargets.get("Animals").isEnabled());
    }

    /** Upper body: the middle of the hitbox, as close to your eye height as the hitbox allows. */
    private static Vec3d aimPoint(LivingEntity entity) {
        Box box = entity.getBoundingBox();
        double height = box.maxY - box.minY;
        double y = MathHelper.clamp(mc.player.getEyeY(), box.minY + height * 0.4, box.maxY - height * 0.15);
        return new Vec3d((box.minX + box.maxX) / 2.0, y, (box.minZ + box.maxZ) / 2.0);
    }

    private static Vec3d closestPoint(Vec3d from, Box box) {
        return new Vec3d(MathHelper.clamp(from.x, box.minX, box.maxX), MathHelper.clamp(from.y, box.minY, box.maxY), MathHelper.clamp(from.z, box.minZ, box.maxZ));
    }

    /** Runs every frame: eases the view toward the target through the game's own mouse-look method. */
    private void aimAtLockTarget() {
        long now = System.nanoTime();
        double frameSeconds = lastLockFrame == 0 ? 0.0 : Math.min((now - lastLockFrame) / 1.0E9, 0.1);
        lastLockFrame = now;
        if (lockTarget == null || mc.player == null || mc.currentScreen != null || !lockTarget.isAlive()) return;

        float[] angles = PlayerHandler.calcAngle(aimPoint(lockTarget));
        if (angles == null) return;
        float yawDelta = MathHelper.wrapDegrees(angles[0] - mc.player.getYaw());
        float pitchDelta = angles[1] - mc.player.getPitch();
        if (Math.abs(yawDelta) < 0.5f && Math.abs(pitchDelta) < 0.5f) return;

        // fraction of the remaining turn covered per tick (speed 1 = 8%, 10 = 80%), scaled to this frame's length
        double perTick = lockSpeed.getValue().doubleValue() * 0.08;
        double fraction = 1.0 - Math.pow(1.0 - perTick, frameSeconds * 20.0);
        // changeLookDirection takes mouse movement and multiplies it by 0.15 to get degrees
        CombatCompat.changeLookDirection(mc.player, yawDelta * fraction / 0.15, pitchDelta * fraction / 0.15);
    }
}
