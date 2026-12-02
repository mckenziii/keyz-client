package free.minced.modules.impl.combat;

import free.minced.compat.FallDistance;


import free.minced.events.impl.render.Render3DEvent;
import free.minced.modules.impl.movement.Flight;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
            lockTarget = autoLock.isEnabled() && mc.screen == null ? findLockTarget() : null;

            if (mc.player.isUsingItem() && pauseEating.isEnabled()) {
                return;
            }

            if (delay > 0) {
                delay--;
                return;
            }

            if (!autoCrit()) return;

            Entity ent = mc.crosshairPickEntity;
            if (ent != null) {
                boolean isBeforeSprint = mc.player.isSprinting();
                boolean crit = onlyCriticals.isEnabled() && !mc.player.onGround();
                if (keyPresses.isEnabled() && KeyPresser.canPress()) {
                    if (KeyPresser.isBusy()) return;
                    if (crit) {
                        PlayerHandler.disableSprint();
                    }
                    // the attack key runs the game's own attack: crosshair target, swing, cooldown
                    KeyPresser.sequence(
                            () -> KeyPresser.press(mc.options.keyAttack),
                            () -> {
                                if (crit && isBeforeSprint) PlayerHandler.enableSprint();
                            });
                    delay = 10;
                    return;
                }
                if (crit) {
                    PlayerHandler.disableSprint();
                }
                mc.gameMode.attack(mc.player, ent);
                free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);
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
                || mc.player.hasEffect(MobEffects.LEVITATION)
                || (mc.player.isFallFlying() || Minced.getInstance().getModuleHandler().get(Flight.class).isEnabled())
                || mc.player.hasEffect(MobEffects.BLINDNESS)
                || PlayerHandler.isPlayerInWeb()
                || mc.level.getBlockState(mc.player.blockPosition()).getBlock() == Blocks.LADDER;

        if (PlayerHandler.getAttackStrengthScale(0.5f) < (mc.player.onGround() ? 1f : 0.9f))
            return false;

        if (mc.player.isInLava())
            return true;

        if (!mc.options.keyJump.isDown() && PlayerHandler.isAboveWater())
            return true;

        if (reasonForSkipCrit)
            return true;

        // on the ground and not about to jump: no crit is coming, so hit normally
        if (mc.player.onGround() && !mc.options.keyJump.isDown())
            return true;

        // jumping: wait for the way down, where the hit is a crit
        return !mc.player.onGround() && FallDistance.of(mc.player) > 0.0f;
    }

    // ---------------------------------------------------------------- Auto Lock

    /** The valid target closest to your crosshair, within range and the lock FOV. */
    private LivingEntity findLockTarget() {
        LivingEntity best = null;
        double bestAngle = lockFov.getValue().doubleValue() / 2.0;
        double range = lockRange.getValue().doubleValue();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0f);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive() || living instanceof ArmorStand) continue;
            if (!isLockTarget(living)) continue;
            if (eye.distanceToSqr(closestPoint(eye, living.getBoundingBox())) > range * range) continue;
            if (!mc.player.hasLineOfSight(living)) continue;
            double angle = Math.toDegrees(Math.acos(Mth.clamp(look.dot(aimPoint(living).subtract(eye).normalize()), -1.0, 1.0)));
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
        return (entity instanceof Player && lockTargets.get("Players").isEnabled())
                || (entity instanceof Enemy && lockTargets.get("Mobs").isEnabled())
                || (entity instanceof Animal && lockTargets.get("Animals").isEnabled());
    }

    /** Upper body: the middle of the hitbox, as close to your eye height as the hitbox allows. */
    private static Vec3 aimPoint(LivingEntity entity) {
        AABB box = entity.getBoundingBox();
        double height = box.maxY - box.minY;
        double y = Mth.clamp(mc.player.getEyeY(), box.minY + height * 0.4, box.maxY - height * 0.15);
        return new Vec3((box.minX + box.maxX) / 2.0, y, (box.minZ + box.maxZ) / 2.0);
    }

    private static Vec3 closestPoint(Vec3 from, AABB box) {
        return new Vec3(Mth.clamp(from.x, box.minX, box.maxX), Mth.clamp(from.y, box.minY, box.maxY), Mth.clamp(from.z, box.minZ, box.maxZ));
    }

    /** Runs every frame: eases the view toward the target through the game's own mouse-look method. */
    private void aimAtLockTarget() {
        long now = System.nanoTime();
        double frameSeconds = lastLockFrame == 0 ? 0.0 : Math.min((now - lastLockFrame) / 1.0E9, 0.1);
        lastLockFrame = now;
        if (lockTarget == null || mc.player == null || mc.screen != null || !lockTarget.isAlive()) return;

        float[] angles = PlayerHandler.calcAngle(aimPoint(lockTarget));
        if (angles == null) return;
        float yawDelta = Mth.wrapDegrees(angles[0] - mc.player.getYRot());
        float pitchDelta = angles[1] - mc.player.getXRot();
        if (Math.abs(yawDelta) < 0.5f && Math.abs(pitchDelta) < 0.5f) return;

        // fraction of the remaining turn covered per tick (speed 1 = 8%, 10 = 80%), scaled to this frame's length
        double perTick = lockSpeed.getValue().doubleValue() * 0.08;
        double fraction = 1.0 - Math.pow(1.0 - perTick, frameSeconds * 20.0);
        // changeLookDirection takes mouse movement and multiplies it by 0.15 to get degrees
        mc.player.turn(yawDelta * fraction / 0.15, pitchDelta * fraction / 0.15);
    }
}
