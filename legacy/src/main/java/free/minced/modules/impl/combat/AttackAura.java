package free.minced.modules.impl.combat;

import free.minced.compat.Effects;
import free.minced.compat.FallDistance;
import free.minced.compat.Compat;
import free.minced.events.impl.mobility.ElytraFixEvent;
import free.minced.events.impl.player.EventSync;
import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.InventoryHandler;
import free.minced.primary.game.KeyPresser;
import free.minced.systems.helpers.IEntityLiving;
import free.minced.systems.helpers.IOtherClientPlayerEntity;
import free.minced.systems.rotations.Rotations;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.OtherClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import free.minced.compat.SlotActionType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.input.EventKeyboardInput;
import free.minced.events.impl.mobility.EventFixVelocity;
import free.minced.events.impl.mobility.EventPlayerTravel;
import free.minced.events.impl.player.EventPlayerJump;
import free.minced.events.impl.player.PacketEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.movement.Flight;
import free.minced.modules.impl.movement.Speed;
import free.minced.primary.IHolder;
import free.minced.primary.game.MobilityFix;
import free.minced.primary.math.MathHandler;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.primary.game.PlayerHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import org.jetbrains.annotations.NotNull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.StreamSupport;

@ModuleDescriptor(name = "AttackAura", category = ModuleCategory.COMBAT)
public class AttackAura extends Module {
    private final ModeSetting mode = new ModeSetting("Mode", this, "Rotate", "Rotate", "Legit");
    private final ModeSetting sort = new ModeSetting("Sort", this, "Distance", "Distance", "Health", "Armor Durability", "Smart");
    private final MultiBoxSetting targets = new MultiBoxSetting("Targets", this, "Players", "Nakeds", "Friends", "Invisible", "Mobs", "Animals");
    public final ModeSetting mobilityFix = new ModeSetting("Movement Fix", this, "Off", "Off", "Free", "Focused");
    public final BooleanSetting visualRotation = new BooleanSetting("Visual Rotation", this, false);
    // the elytra and shield settings only exist from 1.9 (1.8.9 has neither)
    //? if >=1.12 {
    public final BooleanSetting elytraRotate = new BooleanSetting("Elytra Rotate", this, false);
    public final BooleanSetting elytraOverride = new BooleanSetting("Elytra Override", this, false);
    //?}
    public final NumberSetting attackRange = new NumberSetting("Attack Range", this, 3, 2.5F, 6, 0.1F);
    public final NumberSetting preAttackRange = new NumberSetting("Pre Attack Range", this, 3, 0.0F, 6, 0.1F);
    //? if >=1.12 {
    public final NumberSetting attackRangeElytra = new NumberSetting("Elytra Attack Range", this, 3, 1.0F, 6, 0.1F, () -> !elytraOverride.isEnabled());
    public final NumberSetting preAttackRangeElytra = new NumberSetting("Elytra Pre Attack Range", this, 3, 1, 32, 1, () -> !elytraOverride.isEnabled());
    //?}
    public final BooleanSetting rotateBackTrack = new BooleanSetting("Rotate BackTrack", this, true, () -> !mode.is("Rotate"));
    //? if >=1.12 {
    public final BooleanSetting shieldBreaker = new BooleanSetting("Shield Breaker", this, true);
    public final BooleanSetting keySwap = new BooleanSetting("Key Swap", this, true, () -> !shieldBreaker.isEnabled());
    public final BooleanSetting unpressShield = new BooleanSetting("Unpress Shield", this, false);
    //?}
    public final BooleanSetting resolver = new BooleanSetting("Resolver", this, false);
    public final BooleanSetting onlyCriticals = new BooleanSetting("Only Criticals", this, true);
    public final BooleanSetting spaceOnly = new BooleanSetting("Space Only", this, false, () -> !onlyCriticals.isEnabled());
    private final BooleanSetting rayCast = new BooleanSetting("Ray Cast", this, false);
    //? if >=1.12 {
    private final BooleanSetting onlyOnElytra = new BooleanSetting("Only On Elytra", this, false, () -> !rayCast.isEnabled());
    //?}
    private final BooleanSetting ignoreWalls = new BooleanSetting("Ignore Walls", this, false, () -> !rayCast.isEnabled());
    // 1.8.9 has no attack cooldown, so hitting at a CPS rate is the normal way there
    //? if >=1.12 {
    public final BooleanSetting oldDelay = new BooleanSetting("OldDelay", this, false);
    //?} else
    /*public final BooleanSetting oldDelay = new BooleanSetting("OldDelay", this, true);*/
    public final NumberSetting minCPS = new NumberSetting("MinCPS", this, 7, 1, 20, 1, () -> !oldDelay.isEnabled());
    public final NumberSetting maxCPS = new NumberSetting("MaxCPS", this, 12, 1, 20, 1, () -> !oldDelay.isEnabled());
    public static Entity target;
    public static float rotationYaw;
    public static float rotationPitch;
    public static float pitchAcceleration = 1.0F;
    private Vec3d rotationPoint = CombatCompat.ZERO;
    private Vec3d rotationMotion = CombatCompat.ZERO;
    private boolean lookingAtHitbox;
    public static double cpsLimit;

    private static AttackAura instance;

    public AttackAura() {
        instance = this;
    }

    /**
     * While AttackAura is on: the {yaw, pitch} your elytra flight and firework boosts steer by (the aura's rotation,
     * through ElytraFixEvent), else null. Asked by the elytra hooks in free.minced.mixin.combat (elytra are 1.9+).
     */
    public static float[] elytraRotation(Entity entity) {
        if (entity == null || entity != mc.player || instance == null || !instance.isEnabled()) return null;
        ElytraFixEvent event = new ElytraFixEvent(mc.player.getYaw(), mc.player.getPitch());
        free.minced.events.EventCollects.call(event);
        return new float[]{event.getYaw(), event.getPitch()};
    }

    /** Elytra Override: using an item while gliding at a target reports PASS (asked by the interaction manager hook). */
    public static boolean elytraUseOverride() {
        //? if >=1.12 {
        return target != null && instance != null && instance.isEnabled() && instance.elytraOverride.isEnabled() && mc.player != null && mc.player.isFallFlying();
        //?} else
        /*return false;*/
    }

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {
            if (cpsLimit > 0) {
                --cpsLimit;
            }
            resolvePlayers();
            auraLogic();
            restorePlayers();
            if (mc.player == null) return;
            Rotations.rotate(rotationYaw, rotationPitch);
        } else if (e instanceof EventSync eventSync) {
            if (mc.player == null) return;
            if (visualRotation.isEnabled()) {
                mc.player.setBodyYaw(rotationYaw);
                mc.player.setHeadYaw(rotationYaw);
            }
        } else if (e instanceof PacketEvent.@NotNull Send event) {
            if (event.getPacket() instanceof PlayerInteractEntityC2SPacket pie && PlayerHandler.getInteractType(pie) != PlayerHandler.InteractType.ATTACK && target != null) {
                e.setCancel(true);
            }
        } else if (e instanceof ElytraFixEvent event) {
            event.setYaw(rotationYaw);
            event.setPitch(rotationPitch);
        } else if (e instanceof EventPlayerJump event) {
            if (target == null) return;
            MobilityFix.onJump(event);
        } else if (e instanceof EventFixVelocity event) {
            if (target == null) return;
            MobilityFix.onPlayerMove(event);
        } else if (e instanceof EventPlayerTravel event) {
            if (target == null) return;
            MobilityFix.modifyVelocity(event);
        } else if (e instanceof EventKeyboardInput event) {
            if (target == null) return;
            MobilityFix.onKeyInput(event);
        }
    }

    @Override
    public void onDisable() {
        target = null;
        cpsLimit = 0;
        resetRotations();
        super.onDisable();
    }

    private void resetRotations() {
        lookingAtHitbox = false;
        rotationPoint = CombatCompat.ZERO;
        rotationMotion = CombatCompat.ZERO;
        if (mc.player == null) return;
        rotationYaw = mc.player.getYaw();
        rotationPitch = mc.player.getPitch();
    }

    private void auraLogic() {
        target = findTarget();
        if (target == null) {
            resetRotations();
            return;
        }
        updateRotations();
        attackTarget();
    }

    public Vec3d getLegitLook(Entity target) {
        float minMotionXZ = 0.003F;
        float maxMotionXZ = 0.03F;
        float minMotionY = 0.001F;
        float maxMotionY = 0.03F;
        double lenghtX = target.getBoundingBox().getXLength();
        double lenghtY = target.getBoundingBox().getYLength();
        double lenghtZ = target.getBoundingBox().getZLength();
        // Задаем начальную скорость точки
        if (CombatCompat.isZero(rotationMotion)) rotationMotion = new Vec3d(MathHandler.random(-0.05F, 0.05F), MathHandler.random(-0.05F, 0.05F), MathHandler.random(-0.05F, 0.05F));
        rotationPoint = rotationPoint.add(rotationMotion);
        // Сталкиваемся с хитбоксом по X
        if (rotationPoint.x >= (lenghtX - 0.05) / 2.0F) rotationMotion = new Vec3d(-MathHandler.random(minMotionXZ, maxMotionXZ), rotationMotion.getY(), rotationMotion.getZ());
        // Сталкиваемся с хитбоксом по Y
        if (rotationPoint.y >= lenghtY) rotationMotion = new Vec3d(rotationMotion.getX(), -MathHandler.random(minMotionY, maxMotionY), rotationMotion.getZ());
        // Сталкиваемся с хитбоксом по Z
        if (rotationPoint.z >= (lenghtZ - 0.05) / 2.0F) rotationMotion = new Vec3d(rotationMotion.getX(), rotationMotion.getY(), -MathHandler.random(minMotionXZ, maxMotionXZ));
        // Сталкиваемся с хитбоксом по -X
        if (rotationPoint.x <= -(lenghtX - 0.05) / 2.0F) rotationMotion = new Vec3d(MathHandler.random(minMotionXZ, 0.03F), rotationMotion.getY(), rotationMotion.getZ());
        // Сталкиваемся с хитбоксом по -Y
        if (rotationPoint.y <= 0.05) rotationMotion = new Vec3d(rotationMotion.getX(), MathHandler.random(minMotionY, maxMotionY), rotationMotion.getZ());
        // Сталкиваемся с хитбоксом по -Z
        if (rotationPoint.z <= -(lenghtZ - 0.05) / 2.0F) rotationMotion = new Vec3d(rotationMotion.getX(), rotationMotion.getY(), MathHandler.random(minMotionXZ, maxMotionXZ));
        // Добавляем джиттер
        rotationPoint.add(MathHandler.random(-0.03F, 0.03F), 0.0F, MathHandler.random(-0.03F, 0.03F));
        float[] rotation;
        // Если мы перестали смотреть на цель
        if (!PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled())) {
            float[] rotation1 = PlayerHandler.calcAngle(new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getEyeHeight() / 2.0F, 0));
            // Проверяем видимость центра игрока
            if (PlayerHandler.squaredDistanceFromEyes(new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getEyeHeight() / 2.0F, 0)) <= MathHandler.getPow2Value(getAttackRange()) && PlayerHandler.checkRtx(rotation1[0], rotation1[1], getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled())) {
                // наводим на центр
                rotationPoint = new Vec3d(MathHandler.random(-0.1F, 0.1F), target.getEyeHeight() / (MathHandler.random(1.8F, 2.5F)), MathHandler.random(-0.1F, 0.1F));
            } else {
                // Сканим хитбокс на видимую точку
                float halfBox = (float) (lenghtX / 2.0F);
                for (float x1 = -halfBox; x1 <= halfBox; x1 += 0.05F) {
                    for (float z1 = -halfBox; z1 <= halfBox; z1 += 0.05F) {
                        for (float y1 = 0.05F; y1 <= target.getBoundingBox().getYLength(); y1 += 0.15F) {
                            Vec3d v1 = new Vec3d(target.getX() + x1, target.getY() + y1, target.getZ() + z1);
                            // Скипаем, если вне досягаемости
                            if (PlayerHandler.squaredDistanceFromEyes(v1) > MathHandler.getPow2Value(getAttackRange())) continue;
                            rotation = PlayerHandler.calcAngle(v1);
                            if (PlayerHandler.checkRtx(rotation[0], rotation[1], getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled())) {
                                // Наводимся, если видим эту точку
                                rotationPoint = new Vec3d(x1, y1, z1);
                                break;
                            }
                        }
                    }
                }
            }
        }
        return new Vec3d(target.getX(), target.getY(), target.getZ()).add(rotationPoint);
    }

    public final void elytraRotation() {
        Vec3d targetEyePos = target.getEyePos();
        double x = targetEyePos.x - mc.player.getX();
        double y = targetEyePos.y - mc.player.getEyeY();
        double z = targetEyePos.z - mc.player.getZ();
        double dst = Math.sqrt(Math.pow(x, 2) + Math.pow(z, 2));
        float yawToTarget = (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(z, x)) - 90);
        float pitchToTarget = (float) (-Math.toDegrees(Math.atan2(y, dst)));
        rotationYaw = yawToTarget;
        rotationPitch = pitchToTarget;
        MobilityFix.rotationYaw = rotationYaw;
        MobilityFix.rotationPitch = rotationPitch;
        lookingAtHitbox = PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled());
    }

    private void updateRotations() {
        if (elytraRotate()) {
            elytraRotation();
        } else {
            Vec3d targetVec;
            if (mode.is("Rotate")) {
                targetVec = PlayerHandler.getPoint(target, (IEntityLiving) target);
            } else if (mode.is("Legit")) {
                targetVec = getLegitLook(target);
            } else {
                return;
            }
            if (targetVec == null) return;
            pitchAcceleration = mc.player.isFallFlying() ? 90 : (PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled()) ? 1.0F : pitchAcceleration < 8.0F ? pitchAcceleration * 1.65F : 8.0F);
            float delta_yaw = MathHelper.wrapDegrees((float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(targetVec.z - mc.player.getZ(), (targetVec.x - mc.player.getX()))) - 90) - rotationYaw);
            float delta_pitch = ((float) (-Math.toDegrees(Math.atan2(targetVec.y - (mc.player.getY() + mc.player.getEyeHeight()), Math.sqrt(Math.pow((targetVec.x - mc.player.getX()), 2) + Math.pow(targetVec.z - mc.player.getZ(), 2))))) - rotationPitch);
            float yawStep = MathHandler.random(65, 75);
            float pitchStep = pitchAcceleration + MathHandler.random(-1.0F, 1.0F);
            if (delta_yaw > 180) delta_yaw = delta_yaw - 180;
            float deltaYaw = MathHelper.clamp(MathHelper.abs(delta_yaw), -yawStep, yawStep);
            float deltaPitch = MathHelper.clamp(delta_pitch, -pitchStep, pitchStep);
            float newYaw = rotationYaw + (delta_yaw > 0 ? deltaYaw : -deltaYaw);
            float newPitch = MathHelper.clamp(rotationPitch + deltaPitch, -90.0F, 90.0F);
            double gcdFix = (Math.pow(mc.options.getMouseSensitivity().getValue() * 0.6 + 0.2, 3.0)) * 1.2;
            rotationYaw = (float) (newYaw - (newYaw - rotationYaw) % gcdFix);
            rotationPitch = (float) (newPitch - (newPitch - rotationPitch) % gcdFix);
            MobilityFix.rotationYaw = rotationYaw;
            MobilityFix.rotationPitch = rotationPitch;
            lookingAtHitbox = PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled());
        }
    }

    public void resolvePlayers() {
        if (resolver.isEnabled()) {
            for (PlayerEntity player : mc.world.getPlayers()) {
                if (player instanceof OtherClientPlayerEntity) {
                    ((IOtherClientPlayerEntity) player).resolve();
                }
            }
        }
    }

    public void restorePlayers() {
        if (resolver.isEnabled()) {
            for (PlayerEntity player : mc.world.getPlayers()) {
                if (player instanceof OtherClientPlayerEntity) {
                    ((IOtherClientPlayerEntity) player).releaseResolver();
                }
            }
        }
    }

    private Entity findTarget() {
/*
        return (LivingEntity) StreamSupport.stream(mc.world.getEntities().spliterator(), false)
                .filter(entity -> entity instanceof LivingEntity && entity != mc.player && isValid((LivingEntity) entity))
                .min(Comparator.comparing(entity -> entity.squaredDistanceTo(mc.player))).orElse(null);
*/
        List<LivingEntity> first_stage = new CopyOnWriteArrayList<>();
        for (Entity ent : mc.world.getEntities()) {
            if (ent == mc.player) continue;
            if (!(ent instanceof LivingEntity)) continue;
            if (!isValid((LivingEntity) ent)) continue;
            first_stage.add((LivingEntity) ent);
        }
        return switch (sort.getCurrentMode()) {
            case "Distance" -> first_stage.stream().min(Comparator.comparing(e -> (mc.player.squaredDistanceTo(e)))).orElse(null);
            case "Health" -> first_stage.stream().min(Comparator.comparing(e -> (e.getHealth() + e.getAbsorptionAmount()))).orElse(null);
            case "Armor Durability" -> first_stage.stream().min(Comparator.comparing(e -> {
                float v = 0;
                for (ItemStack armor : Compat.armor(e)) {
                    v += CombatCompat.durability(armor);
                }
                return v;
            })).orElse(null);
            case "Smart" -> first_stage.stream().min(Comparator.comparing(e -> {
                float health = e.getHealth() + e.getAbsorptionAmount();
                double distance = mc.player.squaredDistanceTo(e);
                float armor = 0;
                for (ItemStack armorItem : Compat.armor(e)) {
                    armor += CombatCompat.durability(armorItem);
                }
                return health * 0.4F + distance * 0.3F + armor * 0.3F;
            })).orElse(null);
            default -> first_stage.stream().min(Comparator.comparing(e -> (mc.player.squaredDistanceTo(e)))).orElse(null);
        };
    }

    private float getDistance(Entity targetEntity) {
        return rotateBackTrack.isEnabled() && Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled() && targetEntity instanceof LivingEntity entity && mode.is("Rotate") ? PlayerHandler.squaredDistanceFromEyes(PlayerHandler.getPoint(entity, (IEntityLiving) entity).add(0, targetEntity.getEyeHeight() / 2.0F, 0)) : PlayerHandler.squaredDistanceFromEyes(new Vec3d(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ()).add(0, targetEntity.getEyeHeight() / 2.0F, 0));
    }

    private float getAttackRange() {
        //? if >=1.12 {
        if (elytraOverride.isEnabled() && mc.player.isFallFlying()) return attackRangeElytra.getValue().floatValue();
        //?}
        return attackRange.getValue().floatValue();
    }

    private float getPreAttackRange() {
        //? if >=1.12 {
        if (elytraOverride.isEnabled() && mc.player.isFallFlying()) return preAttackRangeElytra.getValue().floatValue();
        //?}
        return preAttackRange.getValue().floatValue();
    }

    /** "Elytra Rotate": look straight at the target while gliding (no elytra on 1.8.9). */
    private boolean elytraRotate() {
        //? if >=1.12 {
        return mc.player.isFallFlying() && elytraRotate.isEnabled();
        //?} else
        /*return false;*/
    }

    /** Does "Ray Cast" apply right now? ("Only On Elytra" limits it to gliding.) */
    private boolean rayCastActive() {
        if (!rayCast.isEnabled()) return false;
        //? if >=1.12 {
        return !onlyOnElytra.isEnabled() || mc.player.isFallFlying();
        //?} else
        /*return true;*/
    }

    private boolean isValid(LivingEntity targetEntity) {
        if (targetEntity == null || targetEntity instanceof ArmorStandEntity || !targetEntity.isAlive() || getDistance(targetEntity) >= MathHandler.getPow2Value((getAttackRange() + getPreAttackRange()))) {
            return false;
        }
        if (targetEntity instanceof PlayerEntity && targetEntity.getArmor() == 0 && !targets.get("Nakeds").isEnabled()) return false;
        if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(targetEntity)) return false;
        if (Minced.getInstance().getPartnerHandler().isFriend(targetEntity) && !targets.get("Friends").isEnabled()) return false;
        return (targetEntity instanceof PlayerEntity && targets.get("Players").isEnabled()) || (targetEntity instanceof MobEntity && targets.get("Mobs").isEnabled()) || (targetEntity.isInvisible() && targets.get("Invisible").isEnabled()) || (targetEntity instanceof AnimalEntity && targets.get("Animals").isEnabled());
    }

    private boolean shouldCancelCrit() {
        return !onlyCriticals.isEnabled() || mc.player.getAbilities().flying || CombatCompat.hasEffect(mc.player, Effects.LEVITATION) || (mc.player.isFallFlying() || Minced.getInstance().getModuleHandler().get(Flight.class).isEnabled()) || CombatCompat.hasEffect(mc.player, Effects.BLINDNESS) || PlayerHandler.isPlayerInWeb() || mc.world.getBlockState(mc.player.getBlockPos()).getBlock() == Blocks.LADDER;
    }

    private boolean canCrit() {
        if (mc.player.getAttackCooldownProgress(0.5F) < 0.9F && !oldDelay.isEnabled()) return false;
        boolean mergeWithSpeed = !Minced.getInstance().getModuleHandler().get(Speed.class).isEnabled() || mc.player.isOnGround();
        if (!mc.options.jumpKey.isPressed() && mergeWithSpeed && spaceOnly.isEnabled()) return true;
        if (mc.player.isInLava()) return true;
        if (!mc.options.jumpKey.isPressed() && PlayerHandler.isAboveWater()) return true;
        if (!shouldCancelCrit()) return !mc.player.isOnGround() && FallDistance.of(mc.player) > 0.0F;
        return true;
    }

    /** Shield Breaker: a target holding up a shield is hit with an axe (shields are 1.9+). */
    private boolean shieldBreaker() {
        //? if >=1.12 {
        int axe = -1;
        for (int i = 0; i < 36; ++i) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (!Compat.isEmpty(stack) && stack.getItem() instanceof AxeItem) {
                axe = i;
            }
        }
        int bestEmptySlotH = InventoryHandler.findBestEmpySlot(true);
        if (axe == -1) return false;
        if (!shieldBreaker.isEnabled()) return false;
        if (!(target instanceof PlayerEntity)) return false;
        if (!((PlayerEntity) target).isUsingItem()) return false;
        if (!CombatCompat.isShield(Compat.offHand((PlayerEntity) target)) && !CombatCompat.isShield(Compat.mainHand((PlayerEntity) target))) return false;
        if (keySwap.isEnabled() && KeyPresser.canPress()) {
            if (KeyPresser.isBusy()) return true;
            int axeHotbar = axe;
            if (axe >= 9) {
                if (bestEmptySlotH == -1) return false;
                // bring the axe from the main inventory to the hotbar with ordinary inventory clicks
                // one swap click (like pressing that number over the axe); two pickups left the replaced item on the cursor
                mc.interactionManager.clickSlot(0, axe, bestEmptySlotH, SlotActionType.SWAP, mc.player);
                axeHotbar = bestEmptySlotH;
            }
            int hotbarSlot = axeHotbar;
            int prevSlot = Compat.selectedSlot(mc.player.getInventory());
            Entity shieldTarget = target;
            // press the axe's hotbar key; once the game has switched to it, hit and press the old slot's key
            KeyPresser.sequence(() -> KeyPresser.selectHotbar(hotbarSlot), () -> {
                if (shieldTarget.isAlive() && Compat.selectedSlot(mc.player.getInventory()) == hotbarSlot) {
                    mc.interactionManager.attackEntity(mc.player, shieldTarget);
                    CombatCompat.swingMainHand(mc.player);
                }
                KeyPresser.selectHotbar(prevSlot);
            });
            cpsLimit = 10;
            return true;
        }
        if (axe >= 9) {
            if (bestEmptySlotH == -1) return false;
            mc.interactionManager.clickSlot(0, axe, bestEmptySlotH, SlotActionType.SWAP, mc.player);
            IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(bestEmptySlotH));
            mc.interactionManager.attackEntity(mc.player, target);
            CombatCompat.swingMainHand(mc.player);
            IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
        } else {
            IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(axe));
            mc.interactionManager.attackEntity(mc.player, target);
            CombatCompat.swingMainHand(mc.player);
            IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
        }
        cpsLimit = 10;
        return true;
        //?} else
        /*return false;*/
    }

    /**
     * Ticks until the next hit. With OldDelay, a random rate between MinCPS and MaxCPS (they were never read).
     */
    private int getCpsLimit() {
        if (!oldDelay.isEnabled()) return 10;
        float min = Math.min(minCPS.getValue().floatValue(), maxCPS.getValue().floatValue());
        float max = Math.max(minCPS.getValue().floatValue(), maxCPS.getValue().floatValue());
        return Math.max(1, Math.round(20.0F / MathHandler.random(min, max)));
    }

    private void attackTarget() {
        if (getDistance(target) >= MathHandler.getPow2Value(getAttackRange())) return;
        if (rayCastActive() && !lookingAtHitbox) return;
        if (!canCrit() || cpsLimit != 0) return;
        if (shieldBreaker()) return;
        boolean negativeFlag = shouldCancelCrit();
        boolean shouldBackSprint = mc.player.isSprinting() && !negativeFlag;
        //? if >=1.12 {
        if (unpressShield.isEnabled()) {
            if (mc.player.isUsingItem()) {
                if (CombatCompat.isShield(Compat.offHand(mc.player)) || CombatCompat.isShield(Compat.mainHand(mc.player))) {
                    mc.interactionManager.stopUsingItem(mc.player); // tells the server too (player.stopUsingItem() only lowered it on your screen)
                }
            }
        }
        //?}
        if (onlyCriticals.isEnabled() && !negativeFlag) {
            PlayerHandler.disableSprint();
        }
        cpsLimit = getCpsLimit();
        mc.interactionManager.attackEntity(mc.player, target);
        CombatCompat.swingMainHand(mc.player);
        if (onlyCriticals.isEnabled() && shouldBackSprint) {
            PlayerHandler.enableSprint();
        }
    }

    public static Entity getTarget() {
        return AttackAura.target;
    }

    public static float getRotationYaw() {
        return AttackAura.rotationYaw;
    }

    public static float getRotationPitch() {
        return AttackAura.rotationPitch;
    }

    public static float getPitchAcceleration() {
        return AttackAura.pitchAcceleration;
    }
}
