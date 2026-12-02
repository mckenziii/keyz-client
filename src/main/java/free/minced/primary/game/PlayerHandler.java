package free.minced.primary.game;

import free.minced.compat.Compat;


import free.minced.Minced;
import free.minced.modules.impl.combat.BackTrack;
import free.minced.systems.helpers.IEntityLiving;
import io.netty.buffer.Unpooled;
import free.minced.mixin.accesors.ILivingEntity;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.primary.IHolder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;


public class PlayerHandler implements IHolder {

    public static PlayerHandler.InteractType getInteractType(@NotNull ServerboundInteractPacket packet) {
        // from 26.1 attacks are their own packet (ServerboundAttackPacket, see Compat.isAttackPacket)
        //? if >=26.1 {
        /*return packet.location() != null ? InteractType.INTERACT_AT : InteractType.INTERACT;
        *///?} else {
        final InteractType[] type = {InteractType.INTERACT};
        packet.dispatch(new ServerboundInteractPacket.Handler() {
            @Override
            public void onInteraction(InteractionHand hand) {
                type[0] = InteractType.INTERACT;
            }

            @Override
            public void onInteraction(InteractionHand hand, Vec3 pos) {
                type[0] = InteractType.INTERACT_AT;
            }

            @Override
            public void onAttack() {
                type[0] = InteractType.ATTACK;
            }
        });
        return type[0];
        //?}
    }
    public enum InteractType {
        INTERACT, ATTACK, INTERACT_AT
    }

    public static double getEntityArmor(Player entityPlayer2) {
        double d2 = 0.0;
        for (int i2 = 2; i2 < 6; ++i2) {
            ItemStack is = entityPlayer2.getItemBySlot(EquipmentSlot.values()[i2]);
            d2 += getProtectionLvl(is);
        }
        return d2;
    }

    private static double getProtectionLvl(ItemStack stack) {
        if (getArmorProtection(stack.getItem()) > 0) {
            double damageReduceAmount = getArmorProtection(stack.getItem());
            if (stack.isEnchanted()) {
                damageReduceAmount += (double) EnchantmentHandler.getLevel(Enchantments.PROTECTION, stack) * 0.25;
            }
            return damageReduceAmount;
        }
        return 0;
    }

    public static int getArmorProtection(Item item) {
        if (item == net.minecraft.world.item.Items.LEATHER_HELMET || item == net.minecraft.world.item.Items.LEATHER_BOOTS || item == net.minecraft.world.item.Items.GOLDEN_HELMET || item == net.minecraft.world.item.Items.GOLDEN_BOOTS || item == net.minecraft.world.item.Items.CHAINMAIL_BOOTS) return 1;
        if (item == net.minecraft.world.item.Items.LEATHER_LEGGINGS || item == net.minecraft.world.item.Items.GOLDEN_LEGGINGS || item == net.minecraft.world.item.Items.CHAINMAIL_HELMET || item == net.minecraft.world.item.Items.IRON_HELMET || item == net.minecraft.world.item.Items.IRON_BOOTS || item == net.minecraft.world.item.Items.TURTLE_HELMET) return 2;
        if (item == net.minecraft.world.item.Items.LEATHER_CHESTPLATE || item == net.minecraft.world.item.Items.CHAINMAIL_LEGGINGS || item == net.minecraft.world.item.Items.GOLDEN_CHESTPLATE || item == net.minecraft.world.item.Items.DIAMOND_HELMET || item == net.minecraft.world.item.Items.DIAMOND_BOOTS || item == net.minecraft.world.item.Items.NETHERITE_HELMET || item == net.minecraft.world.item.Items.NETHERITE_BOOTS) return 3;
        if (item == net.minecraft.world.item.Items.CHAINMAIL_CHESTPLATE || item == net.minecraft.world.item.Items.IRON_LEGGINGS) return 5;
        if (item == net.minecraft.world.item.Items.IRON_CHESTPLATE || item == net.minecraft.world.item.Items.DIAMOND_LEGGINGS || item == net.minecraft.world.item.Items.NETHERITE_LEGGINGS) return 6;
        if (item == net.minecraft.world.item.Items.DIAMOND_CHESTPLATE || item == net.minecraft.world.item.Items.NETHERITE_CHESTPLATE) return 8;
        return 0;
    }

    public static double getEntityHealth(LivingEntity ent) {
        if (ent instanceof Player player) {
            return (double) (player.getHealth() + player.getAbsorptionAmount()) * (getEntityArmor(player) / 20.0);
        }
        return ent.getHealth() + ent.getAbsorptionAmount();
    }

    public static Vec3 getPoint(Entity target, IEntityLiving target1) {
        double hitboxSize = target.getBoundingBox().maxY - target.getBoundingBox().minY;
        double additional = hitboxSize/2;
        Vec3 pos = getBestPoint(mc.player.getEyePosition(), target);
        pos = new Vec3(pos.x, new Vec3(target.getX(), target.getY(), target.getZ()).add(0, additional + ((int) mc.player.getY() > (int) pos.y ? 0.5f : 0), 0).y, pos.z);

        if (Minced.getInstance().getModuleHandler().get(AttackAura.class).isEnabled() && Minced.getInstance().getModuleHandler().get(AttackAura.class).rotateBackTrack.isEnabled() && Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled() && !target1.getBackTrack().isEmpty()) {
            for (BackTrack.Position track : target1.getBackTrack()) {
                Vec3 trackPos = getBestPoint(mc.player.getEyePosition(), target).subtract(new Vec3(target.getX(), target.getY(), target.getZ())).add(track.getPos());
                trackPos = new Vec3(trackPos.x, new Vec3(target.getX(), target.getY(), target.getZ()).add(0, additional, 0).y, trackPos.z);

                if (distanceTo(trackPos) < distanceTo(pos)) {
                    pos = trackPos;
                }
            }
        }

        return pos;
    }
    public static double distanceTo(Vec3 point) {
        return new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ()).add(0, mc.player.getEyeHeight(), 0).distanceTo(point);
    }
    public static Vec3 getBestPoint(Vec3 pos, Entity entity) {
        if (entity == null) return new Vec3(0.0D, 0.0D, 0.0D);

        double safePoint = 0;

        return new Vec3(
                Mth.clamp(pos.x,
                        entity.getBoundingBox().minX + safePoint,
                        entity.getBoundingBox().maxX - safePoint),

                Mth.clamp(pos.y,
                        entity.getBoundingBox().minY + safePoint,
                        entity.getBoundingBox().maxY - safePoint),

                Mth.clamp(pos.z,
                        entity.getBoundingBox().minZ + safePoint,
                        entity.getBoundingBox().maxZ - safePoint)
        );
    }
    public static boolean isPlayerInWeb() {
        AABB playerBox = mc.player.getBoundingBox();
        BlockPos playerPosition = BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ());

        return getNearbyBlockPositions(playerPosition).stream()
                .anyMatch(pos -> isBlockCobweb(playerBox, pos));
    }

    private static List<BlockPos> getNearbyBlockPositions(BlockPos center) {
        List<BlockPos> positions = new ArrayList<>();
        for (int x = center.getX() - 2; x <= center.getX() + 2; x++) {
            for (int y = center.getY() - 1; y <= center.getY() + 4; y++) {
                for (int z = center.getZ() - 2; z <= center.getZ() + 2; z++) {
                    positions.add(new BlockPos(x, y, z));
                }
            }
        }
        return positions;
    }

    private static boolean isBlockCobweb(AABB playerBox, BlockPos blockPos) {
        return playerBox.intersects(new AABB(blockPos)) && mc.level.getBlockState(blockPos).getBlock() == Blocks.COBWEB;
    }
    
    public static float getCurrentItemAttackStrengthDelay() {
        return (float)(1.0D / mc.player.getAttributeValue(Attributes.ATTACK_SPEED) * 20.0D);
    }
    public static int findItemSlot(Item item) {
        return findItemSlot(item, true);
    }

    public static int findItemSlot(Item item, boolean armor) {
        if (armor) {
            for (int i = 2; i < 6; i++) {
                ItemStack stack = mc.player.getItemBySlot(EquipmentSlot.values()[i]);
                if (stack.getItem() == item) {
                    return -2;
                }
            }
        }
        int slot = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (s.getItem() == item) {
                slot = i;
                break;
            }
        }
        if (slot < 9 && slot != -1) {
            slot = slot + 36;
        }
        return slot;
    }
    /** Attack charge, 0-1. (The old accessor read lastAttackedTime, which is when you were last hit, so this was always ~0.) */
    public static float getAttackStrengthScale(float pAdjustTicks) {
        return mc.player.getAttackStrengthScale(pAdjustTicks);
    }

    public static boolean isAboveWater() {
        return mc.player.isUnderWater() || mc.level.getBlockState(BlockPos.containing(mc.player.getX(), mc.player.getY() - 0.4, mc.player.getZ())).getBlock() == Blocks.WATER;
    }
    public static boolean checkGround(float f2) {
        if (mc.player.getY() < 0.0) return false;
        return !mc.level.getBlockCollisions(mc.player, mc.player.getBoundingBox().move(0.0, -f2, 0.0)).iterator().hasNext();
    }

    private static @NotNull Vec3 getRotationVector(float yaw, float pitch) {
        return new Vec3(Mth.sin(-pitch * 0.017453292F) * Mth.cos(yaw * 0.017453292F), -Mth.sin(yaw * 0.017453292F), Mth.cos(-pitch * 0.017453292F) * Mth.cos(yaw * 0.017453292F));
    }

    public static HitResult rayTrace(double dst, float yaw, float pitch) {
        Vec3 vec3d = mc.player.getEyePosition(Compat.partialTick(false));
        Vec3 vec3d2 = getRotationVector(pitch, yaw);
        Vec3 vec3d3 = vec3d.add(vec3d2.x * dst, vec3d2.y * dst, vec3d2.z * dst);
        return mc.level.clip(new ClipContext(vec3d, vec3d3, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
    }

    public static Entity getRtxTarget(float yaw, float pitch, float distance, boolean ignoreWalls) {
        Entity targetedEntity = null;
        HitResult result = ignoreWalls ? null : rayTrace(distance, yaw, pitch);
        Vec3 vec3d = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ()).add(0, mc.player.getEyeHeight(mc.player.getPose()), 0);
        double distancePow2 = Math.pow(distance, 2);
        if (result != null) distancePow2 = result.getLocation().distanceToSqr(vec3d);
        Vec3 vec3d2 = getRotationVector(pitch, yaw);
        Vec3 vec3d3 = vec3d.add(vec3d2.x * distance, vec3d2.y * distance, vec3d2.z * distance);
        AABB box = mc.player.getBoundingBox().expandTowards(vec3d2.scale(distance)).inflate(1.0, 1.0, 1.0);
        EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(mc.player, vec3d, vec3d3, box, (entity) -> !entity.isSpectator() && entity.isPickable(), distancePow2);
        if (entityHitResult != null) {
            Entity entity2 = entityHitResult.getEntity();
            Vec3 vec3d4 = entityHitResult.getLocation();
            double g = vec3d.distanceToSqr(vec3d4);
            if (g < distancePow2 || result == null) {
                if (entity2 instanceof LivingEntity) {
                    targetedEntity = entity2;
                    return targetedEntity;
                }
            }
        }
        return null;
    }
    // (no sprintKey.setPressed here: with Sprint: Toggle it flipped your toggle on every crit, and with Hold it
    // left the key stuck down; the sprint state and packet are all a crit needs)
    public static void disableSprint() {
        mc.player.setSprinting(false);
        IHolder.sendPacket(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
    }

    public static void enableSprint() {
        mc.player.setSprinting(true);
        IHolder.sendPacket(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
    }

    public static float squaredDistanceFromEyes(@NotNull Vec3 vec) {
        if (mc.player == null) return 0;

        double d0 = vec.x - mc.player.getX();
        double d1 = vec.z - mc.player.getZ();
        double d2 = vec.y - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()));
        return (float) (d0 * d0 + d1 * d1 + d2 * d2);
    }
    public static float[] calcAngle(Vec3 to) {
        if (to == null) return null;
        double difX = to.x - mc.player.getEyePosition().x;
        double difY = (to.y - mc.player.getEyePosition().y) * -1.0;
        double difZ = to.z - mc.player.getEyePosition().z;
        double dist = Mth.sqrt((float) (difX * difX + difZ * difZ));
        return new float[]{(float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(difZ, difX)) - 90.0), (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(difY, dist)))};
    }
    public static boolean checkRtx(float yaw, float pitch, float distance, boolean ignorewalls, boolean raytrace) {
        if (!raytrace)
            return true;

        HitResult result = rayTrace(distance, yaw, pitch);
        Vec3 startPoint = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ()).add(0, mc.player.getEyeHeight(mc.player.getPose()), 0);
        double distancePow2 = Math.pow(distance, 2);

        if (result != null)
            distancePow2 = startPoint.distanceToSqr(result.getLocation());

        Vec3 rotationVector = getRotationVector(pitch, yaw).scale(distance);
        Vec3 endPoint = startPoint.add(rotationVector);

        AABB entityArea = mc.player.getBoundingBox().expandTowards(rotationVector).inflate(1.0, 1.0, 1.0);

        EntityHitResult ehr = null;

        double maxDistance = Math.max(distancePow2, Math.pow(ignorewalls ? distance : 0, 2));

        if (AttackAura.target != null) {
            ehr = ProjectileUtil.getEntityHitResult(mc.player, startPoint, endPoint, entityArea, e -> !e.isSpectator() && e.isPickable() && e == AttackAura.target, maxDistance);
        }

        if (ehr != null) {
            // "Ignore Walls" on = a wall in the way doesn't matter (this was inverted), and raycast never returns null:
            // no wall in the way is a MISS result
            boolean allowedWallDistance = startPoint.distanceToSqr(ehr.getLocation()) <= Math.pow(ignorewalls ? distance : 0, 2);
            boolean wallMissing = result == null || result.getType() == HitResult.Type.MISS;
            boolean wallBehindEntity = startPoint.distanceToSqr(ehr.getLocation()) < distancePow2;
            boolean allowWallHit = wallMissing || allowedWallDistance || wallBehindEntity;

            if (allowWallHit && startPoint.distanceToSqr(ehr.getLocation()) <= Math.pow(distance, 2))
                return ehr.getEntity() == AttackAura.target;
        }

        return false;
    }

    public static float[] calcAngle(Vec3 from, Vec3 to) {
        if (to == null) return null;
        double difX = to.x - from.x;
        double difY = (to.y - from.y) * -1.0;
        double difZ = to.z - from.z;
        double dist = Mth.sqrt((float) (difX * difX + difZ * difZ));
        return new float[]{(float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(difZ, difX)) - 90.0), (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(difY, dist)))};
    }

}
