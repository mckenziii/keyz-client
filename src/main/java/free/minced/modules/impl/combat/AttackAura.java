package free.minced.modules.impl.combat;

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
import lombok.Getter;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
    public final BooleanSetting elytraRotate = new BooleanSetting("Elytra Rotate", this, false);
    public final BooleanSetting elytraOverride = new BooleanSetting("Elytra Override", this, false);

    public final NumberSetting attackRange = new NumberSetting("Attack Range", this, 3, 2.5F, 6, 0.1F);
    public final NumberSetting preAttackRange = new NumberSetting("Pre Attack Range", this, 3, 0.0f, 6, 0.1F);

    public final NumberSetting attackRangeElytra = new NumberSetting("Elytra Attack Range", this, 3, 1.0f, 6, 0.1F,  () -> !elytraOverride.isEnabled());
    public final NumberSetting preAttackRangeElytra = new NumberSetting("Elytra Pre Attack Range", this, 3, 1, 32, 1,  () -> !elytraOverride.isEnabled());


    public final BooleanSetting rotateBackTrack = new BooleanSetting("Rotate BackTrack", this, true, () -> !mode.is("Rotate"));

    public final BooleanSetting shieldBreaker = new BooleanSetting("Shield Breaker", this, true);
    public final BooleanSetting keySwap = new BooleanSetting("Key Swap", this, true, () -> !shieldBreaker.isEnabled());
    public final BooleanSetting unpressShield = new BooleanSetting("Unpress Shield", this, false);
    public final BooleanSetting resolver = new BooleanSetting("Resolver", this, false);

    public final BooleanSetting onlyCriticals = new BooleanSetting("Only Criticals", this, true);
    public final BooleanSetting spaceOnly = new BooleanSetting("Space Only", this, false, () -> !onlyCriticals.isEnabled());
    private final BooleanSetting rayCast = new BooleanSetting("Ray Cast", this, false);
    private final BooleanSetting onlyOnElytra = new BooleanSetting("Only On Elytra", this, false, () -> !rayCast.isEnabled());
    private final BooleanSetting ignoreWalls = new BooleanSetting("Ignore Walls", this, false, () -> !rayCast.isEnabled());

    public final BooleanSetting oldDelay = new BooleanSetting("OldDelay",this, false);
    public final NumberSetting minCPS = new NumberSetting("MinCPS", this, 7, 1, 20, 1, () -> !oldDelay.isEnabled());
    public final NumberSetting maxCPS = new NumberSetting("MaxCPS", this, 12, 1, 20, 1, () -> !oldDelay.isEnabled());

    @Getter
    public static Entity target;

    @Getter
    public static float rotationYaw, rotationPitch, pitchAcceleration = 1F;
    private Vec3 rotationPoint = Vec3.ZERO, rotationMotion = Vec3.ZERO;

    private boolean lookingAtHitbox;
    public static double cpsLimit;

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
                mc.player.setYBodyRot(rotationYaw);
                mc.player.setYHeadRot(rotationYaw);
            }
        } else if (e instanceof PacketEvent.@NotNull Send event) {
            if (event.getPacket() instanceof ServerboundInteractPacket pie && PlayerHandler.getInteractType(pie) != PlayerHandler.InteractType.ATTACK && target != null) {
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
        rotationPoint = Vec3.ZERO;
        rotationMotion = Vec3.ZERO;
        if (mc.player == null) return;
        rotationYaw = mc.player.getYRot();
        rotationPitch = mc.player.getXRot();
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

    public Vec3 getLegitLook(Entity target) {

        float minMotionXZ = 0.003f;
        float maxMotionXZ = 0.03f;

        float minMotionY = 0.001f;
        float maxMotionY = 0.03f;

        double lenghtX = target.getBoundingBox().getXsize();
        double lenghtY = target.getBoundingBox().getYsize();
        double lenghtZ = target.getBoundingBox().getZsize();


        // Задаем начальную скорость точки
        if (rotationMotion.equals(Vec3.ZERO))
            rotationMotion = new Vec3(MathHandler.random(-0.05f, 0.05f), MathHandler.random(-0.05f, 0.05f), MathHandler.random(-0.05f, 0.05f));

        rotationPoint = rotationPoint.add(rotationMotion);

        // Сталкиваемся с хитбоксом по X
        if (rotationPoint.x >= (lenghtX - 0.05) / 2f)
            rotationMotion = new Vec3(-MathHandler.random(minMotionXZ, maxMotionXZ), rotationMotion.y(), rotationMotion.z());

        // Сталкиваемся с хитбоксом по Y
        if (rotationPoint.y >= lenghtY)
            rotationMotion = new Vec3(rotationMotion.x(), -MathHandler.random(minMotionY, maxMotionY), rotationMotion.z());

        // Сталкиваемся с хитбоксом по Z
        if (rotationPoint.z >= (lenghtZ - 0.05) / 2f)
            rotationMotion = new Vec3(rotationMotion.x(), rotationMotion.y(), -MathHandler.random(minMotionXZ, maxMotionXZ));

        // Сталкиваемся с хитбоксом по -X
        if (rotationPoint.x <= -(lenghtX - 0.05) / 2f)
            rotationMotion = new Vec3(MathHandler.random(minMotionXZ, 0.03f), rotationMotion.y(), rotationMotion.z());

        // Сталкиваемся с хитбоксом по -Y
        if (rotationPoint.y <= 0.05)
            rotationMotion = new Vec3(rotationMotion.x(), MathHandler.random(minMotionY, maxMotionY), rotationMotion.z());

        // Сталкиваемся с хитбоксом по -Z
        if (rotationPoint.z <= -(lenghtZ - 0.05) / 2f)
            rotationMotion = new Vec3(rotationMotion.x(), rotationMotion.y(), MathHandler.random(minMotionXZ, maxMotionXZ));

        // Добавляем джиттер
        rotationPoint.add(MathHandler.random(-0.03f, 0.03f), 0f, MathHandler.random(-0.03f, 0.03f));

        float[] rotation;

        // Если мы перестали смотреть на цель
        if (!PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled())) {
            float[] rotation1 = PlayerHandler.calcAngle(new Vec3(target.getX(), target.getY(), target.getZ()).add(0, target.getEyeHeight(target.getPose()) / 2f, 0));

            // Проверяем видимость центра игрока
            if (PlayerHandler.squaredDistanceFromEyes(new Vec3(target.getX(), target.getY(), target.getZ()).add(0, target.getEyeHeight(target.getPose()) / 2f, 0)) <= MathHandler.getPow2Value(getAttackRange())
                    && PlayerHandler.checkRtx(rotation1[0], rotation1[1], getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled())) {
                // наводим на центр
                rotationPoint = new Vec3(MathHandler.random(-0.1f, 0.1f), target.getEyeHeight(target.getPose()) / (MathHandler.random(1.8f, 2.5f)), MathHandler.random(-0.1f, 0.1f));
            } else {
                // Сканим хитбокс на видимую точку
                float halfBox = (float) (lenghtX / 2f);

                for (float x1 = -halfBox; x1 <= halfBox; x1 += 0.05f) {
                    for (float z1 = -halfBox; z1 <= halfBox; z1 += 0.05f) {
                        for (float y1 = 0.05f; y1 <= target.getBoundingBox().getYsize(); y1 += 0.15f) {

                            Vec3 v1 = new Vec3(target.getX() + x1, target.getY() + y1, target.getZ() + z1);

                            // Скипаем, если вне досягаемости
                            if (PlayerHandler.squaredDistanceFromEyes(v1) > MathHandler.getPow2Value(getAttackRange())) continue;

                            rotation = PlayerHandler.calcAngle(v1);
                            if (PlayerHandler.checkRtx(rotation[0], rotation[1], getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled())) {
                                // Наводимся, если видим эту точку
                                rotationPoint = new Vec3(x1, y1, z1);
                                break;
                            }
                        }
                    }
                }
            }
        }
        return new Vec3(target.getX(), target.getY(), target.getZ()).add(rotationPoint);
    }

    public final void elytraRotation() {
        Vec3 targetEyePos = target.getEyePosition();

        double x = targetEyePos.x - mc.player.getX();
        double y = targetEyePos.y - mc.player.getEyeY();
        double z = targetEyePos.z - mc.player.getZ();
        double dst = Math.sqrt(Math.pow(x, 2) + Math.pow(z, 2));
        float yawToTarget = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(z, x)) - 90);
        float pitchToTarget = (float) (-Math.toDegrees(Math.atan2(y, dst)));

        rotationYaw = yawToTarget;
        rotationPitch = pitchToTarget;

        MobilityFix.rotationYaw = rotationYaw;
        MobilityFix.rotationPitch = rotationPitch;

        lookingAtHitbox = PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled());
    }

    private void updateRotations() {
        if (mc.player.isFallFlying() && elytraRotate.isEnabled()) {
            elytraRotation();
        } else {

            Vec3 targetVec;


            if (mode.is("Rotate")) {
                targetVec = PlayerHandler.getPoint(target, (IEntityLiving) target);
            } else if (mode.is("Legit")) {
                targetVec = getLegitLook(target);
            } else {
                return;
            }


            if (targetVec == null)
                return;

            pitchAcceleration = mc.player.isFallFlying() ? 90 : (PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled())
                    ? 1F : pitchAcceleration < 8F ? pitchAcceleration * 1.65F : 8F);

            float delta_yaw = Mth.wrapDegrees((float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(targetVec.z - mc.player.getZ(), (targetVec.x - mc.player.getX()))) - 90) - rotationYaw);
            float delta_pitch = ((float) (-Math.toDegrees(Math.atan2(targetVec.y - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose())), Math.sqrt(Math.pow((targetVec.x - mc.player.getX()), 2) + Math.pow(targetVec.z - mc.player.getZ(), 2))))) - rotationPitch);

            float yawStep = MathHandler.random(65, 75);
            float pitchStep = pitchAcceleration + MathHandler.random(-1F, 1F);


            if (delta_yaw > 180)
                delta_yaw = delta_yaw - 180;

            float deltaYaw = Mth.clamp(Mth.abs(delta_yaw), -yawStep, yawStep);
            float deltaPitch = Mth.clamp(delta_pitch, -pitchStep, pitchStep);

            float newYaw = rotationYaw + (delta_yaw > 0 ? deltaYaw : -deltaYaw);
            float newPitch = Mth.clamp(rotationPitch + deltaPitch, -90.0F, 90.0F);

            double gcdFix = (Math.pow(mc.options.sensitivity().get() * 0.6 + 0.2, 3.0)) * 1.2;

            rotationYaw = (float) (newYaw - (newYaw - rotationYaw) % gcdFix);
            rotationPitch = (float) (newPitch - (newPitch - rotationPitch) % gcdFix);

            MobilityFix.rotationYaw = rotationYaw;
            MobilityFix.rotationPitch = rotationPitch;

            lookingAtHitbox = PlayerHandler.checkRtx(rotationYaw, rotationPitch, getAttackRange(), ignoreWalls.isEnabled(), rayCast.isEnabled());

        }
    }

    public void resolvePlayers() {
        if (resolver.isEnabled()) {
            for (Player player : mc.level.players()) {
                if (player instanceof RemotePlayer) {
                    ((IOtherClientPlayerEntity) player).resolve();
                }
            }
        }
    }

    public void restorePlayers() {
        if (resolver.isEnabled()) {
            for (Player player : mc.level.players()) {
                if (player instanceof RemotePlayer) {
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
        for (Entity ent : mc.level.entitiesForRendering()) {
            if (ent == mc.player) continue;
            if (!(ent instanceof LivingEntity)) continue;
            if (!isValid((LivingEntity) ent)) continue;
            first_stage.add((LivingEntity) ent);
        }

        return switch (sort.getCurrentMode()) {
            case "Distance" ->
                    first_stage.stream().min(Comparator.comparing(e -> (mc.player.distanceToSqr(new Vec3(e.getX(), e.getY(), e.getZ()))))).orElse(null);

            case "Health" ->
                    first_stage.stream().min(Comparator.comparing(e -> (e.getHealth() + e.getAbsorptionAmount()))).orElse(null);

            case "Armor Durability" -> first_stage.stream().min(Comparator.comparing(e -> {
                        float v = 0;
                        net.minecraft.world.entity.EquipmentSlot[] armorSlots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                        for (net.minecraft.world.entity.EquipmentSlot slot : armorSlots) {
                            ItemStack armor = e.getItemBySlot(slot);
                            if (!armor.isEmpty()) {
                                v += ((armor.getMaxDamage() - armor.getDamageValue()) / (float) armor.getMaxDamage());
                            }
                        }
                        return v;
                    }
            )).orElse(null);

            case "Smart" ->
                    first_stage.stream().min(Comparator.comparing(e -> {
                        float health = e.getHealth() + e.getAbsorptionAmount();
                        double distance = mc.player.distanceToSqr(new Vec3(e.getX(), e.getY(), e.getZ()));
                        float armor = 0;
                        net.minecraft.world.entity.EquipmentSlot[] armorSlots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                        for (net.minecraft.world.entity.EquipmentSlot slot : armorSlots) {
                            ItemStack armorItem = e.getItemBySlot(slot);
                            if (!armorItem.isEmpty()) {
                                armor += ((armorItem.getMaxDamage() - armorItem.getDamageValue()) / (float) armorItem.getMaxDamage());
                            }
                        }
                        return health * 0.4f + distance * 0.3f + armor * 0.3f;
                    })).orElse(null);

            default -> first_stage.stream().min(Comparator.comparing(e -> (mc.player.distanceToSqr(new Vec3(e.getX(), e.getY(), e.getZ()))))).orElse(null);
        };
    }

    private float getDistance(Entity targetEntity) {
        return rotateBackTrack.isEnabled() && Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled() && targetEntity instanceof LivingEntity entity && mode.is("Rotate") ? PlayerHandler.squaredDistanceFromEyes(PlayerHandler.getPoint(entity, (IEntityLiving) entity).add(0, targetEntity.getEyeHeight(targetEntity.getPose()) / 2f, 0)) : PlayerHandler.squaredDistanceFromEyes(new Vec3(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ()).add(0, targetEntity.getEyeHeight(targetEntity.getPose()) / 2f, 0));
    }
    private float getAttackRange() {
        return elytraOverride.isEnabled() && mc.player.isFallFlying() ? attackRangeElytra.getValue().floatValue() : attackRange.getValue().floatValue();
    }
    private float getPreAttackRange() {
        return elytraOverride.isEnabled() && mc.player.isFallFlying() ? preAttackRangeElytra.getValue().floatValue() : preAttackRange.getValue().floatValue();
    }

    private boolean isValid(LivingEntity targetEntity) {

        if (targetEntity == null ||
                targetEntity instanceof ArmorStand ||
                !targetEntity.isAlive() ||
                getDistance(targetEntity) >= MathHandler.getPow2Value((getAttackRange() + getPreAttackRange()))) {
            return false;
        }

        if (targetEntity instanceof Player && targetEntity.getArmorValue() == 0 && !targets.get("Nakeds").isEnabled()) return false;

        if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(targetEntity)) return false;
        if (Minced.getInstance().getPartnerHandler().isFriend(targetEntity) && !targets.get("Friends").isEnabled()) return false;

        return (targetEntity instanceof Player && targets.get("Players").isEnabled()) ||
                (targetEntity instanceof Mob && targets.get("Mobs").isEnabled()) ||
                (targetEntity.isInvisible() && targets.get("Invisible").isEnabled()) ||
                (targetEntity instanceof Animal && targets.get("Animals").isEnabled());
    }
    private boolean shouldCancelCrit() {
        return !onlyCriticals.isEnabled()
                || mc.player.getAbilities().flying
                || mc.player.hasEffect(MobEffects.LEVITATION)
                || (mc.player.isFallFlying() || Minced.getInstance().getModuleHandler().get(Flight.class).isEnabled())
                || mc.player.hasEffect(MobEffects.BLINDNESS)
                || PlayerHandler.isPlayerInWeb()
                || mc.level.getBlockState(mc.player.blockPosition()).getBlock() == Blocks.LADDER;
    }
    private boolean canCrit() {


        if (mc.player.getAttackStrengthScale(0.5f) < 0.9F && !oldDelay.isEnabled()) return false;

        boolean mergeWithSpeed = !Minced.getInstance().getModuleHandler().get(Speed.class).isEnabled() || mc.player.onGround();

        if (!mc.options.keyJump.isDown() && mergeWithSpeed && spaceOnly.isEnabled()) return true;

        if (mc.player.isInLava()) return true;

        if (!mc.options.keyJump.isDown() && PlayerHandler.isAboveWater()) return true;

        if (!shouldCancelCrit()) return !mc.player.onGround() && FallDistance.of(mc.player) > 0.0f;


        return true;
    }

    private boolean shieldBreaker() {
        int axe = -1;
        for (int i = 0; i < 36; ++i) {
            if (free.minced.compat.Compat.isAxe(mc.player.getInventory().getItem(i))) {
                axe = i;
            }
        }
        int bestEmptySlotH = InventoryHandler.findBestEmpySlot(true);

        if (axe == -1) return false;
        if (!shieldBreaker.isEnabled()) return false;

        if (!(target instanceof Player)) return false;
        if (!((Player) target).isUsingItem()) return false;
        if (((Player) target).getOffhandItem().getItem() != Items.SHIELD && ((Player) target).getMainHandItem().getItem() != Items.SHIELD)
            return false;

        if (keySwap.isEnabled() && KeyPresser.canPress()) {
            if (KeyPresser.isBusy()) return true;
            int axeHotbar = axe;
            if (axe >= 9) {
                if (bestEmptySlotH == -1) return false;
                // bring the axe from the main inventory to the hotbar with ordinary inventory clicks
                // one swap click (like pressing that number over the axe); two pickups left the replaced item on the cursor
                mc.gameMode.handleInventoryMouseClick(0, axe, bestEmptySlotH, ClickType.SWAP, mc.player);
                axeHotbar = bestEmptySlotH;
            }
            int hotbarSlot = axeHotbar;
            int prevSlot = Compat.selectedSlot(mc.player.getInventory());
            Entity shieldTarget = target;
            // press the axe's hotbar key; once the game has switched to it, hit and press the old slot's key
            KeyPresser.sequence(
                    () -> KeyPresser.selectHotbar(hotbarSlot),
                    () -> {
                        if (shieldTarget.isAlive() && Compat.selectedSlot(mc.player.getInventory()) == hotbarSlot) {
                            mc.gameMode.attack(mc.player, shieldTarget);
                            free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);
                        }
                        KeyPresser.selectHotbar(prevSlot);
                    });
            cpsLimit = 10;
            return true;
        }

        if (axe >= 9) {
            mc.gameMode.handleInventoryMouseClick(0, axe, bestEmptySlotH, ClickType.SWAP, mc.player);

            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(bestEmptySlotH));
            mc.gameMode.attack(mc.player, target);
            free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);
            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));
        } else {
            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(axe));
            mc.gameMode.attack(mc.player, target);
            free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);
            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));
        }
        cpsLimit = 10;

        return true;
    }
    /** Ticks until the next hit. With OldDelay, a random rate between MinCPS and MaxCPS (they were never read). */
    private int getCpsLimit() {
        if (!oldDelay.isEnabled()) return 10;
        float min = Math.min(minCPS.getValue().floatValue(), maxCPS.getValue().floatValue());
        float max = Math.max(minCPS.getValue().floatValue(), maxCPS.getValue().floatValue());
        return Math.max(1, Math.round(20f / MathHandler.random(min, max)));
    }
    private void attackTarget() {
        if (getDistance(target) >= MathHandler.getPow2Value(getAttackRange())) return;

        if (rayCast.isEnabled() && (!onlyOnElytra.isEnabled() || mc.player.isFallFlying()) && !lookingAtHitbox) return;

        if (!canCrit() || cpsLimit != 0) return;

        if (shieldBreaker())
            return;

        boolean negativeFlag = shouldCancelCrit();
        boolean shouldBackSprint = mc.player.isSprinting() && !negativeFlag;

        if (unpressShield.isEnabled()) {
            if (mc.player.isUsingItem()) {
                if (mc.player.getOffhandItem().getItem() == Items.SHIELD || mc.player.getMainHandItem().getItem() == Items.SHIELD) {
                    mc.gameMode.releaseUsingItem(mc.player); // tells the server too (player.stopUsingItem() only lowered it on your screen)
                }
            }
        }

        if (onlyCriticals.isEnabled() && !negativeFlag) {
            PlayerHandler.disableSprint();
        }

        cpsLimit = getCpsLimit();

        mc.gameMode.attack(mc.player, target);
        free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);

        if (onlyCriticals.isEnabled() && shouldBackSprint) {
            PlayerHandler.enableSprint();
        }

    }

}
