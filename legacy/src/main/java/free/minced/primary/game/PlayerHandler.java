package free.minced.primary.game;

import free.minced.compat.MathUtil;
import free.minced.compat.Compat;


import free.minced.Minced;
import free.minced.modules.impl.combat.BackTrack;
import free.minced.systems.helpers.IEntityLiving;
import io.netty.buffer.Unpooled;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.primary.IHolder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import free.minced.compat.Enchants;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;


public class PlayerHandler implements IHolder {

    public static PlayerHandler.InteractType getInteractType(@NotNull PlayerInteractEntityC2SPacket packet) {
        switch (packet.getType()) {
            case ATTACK:
                return InteractType.ATTACK;
            case INTERACT_AT:
                return InteractType.INTERACT_AT;
            default:
                return InteractType.INTERACT;
        }
    }
    public enum InteractType {
        INTERACT, ATTACK, INTERACT_AT
    }

    public static double getEntityArmor(PlayerEntity entityPlayer2) {
        double d2 = 0.0;
        for (ItemStack is : Compat.armor(entityPlayer2)) {
            d2 += getProtectionLvl(is);
        }
        return d2;
    }

    private static double getProtectionLvl(ItemStack stack) {
        if (!Compat.isEmpty(stack) && getArmorProtection(stack.getItem()) > 0) {
            double damageReduceAmount = getArmorProtection(stack.getItem());
            if (stack.hasEnchantments()) {
                damageReduceAmount += (double) EnchantmentHandler.getLevel(Enchants.PROTECTION, stack) * 0.25;
            }
            return damageReduceAmount;
        }
        return 0;
    }

    public static int getArmorProtection(Item item) {
        if (item == net.minecraft.item.Items.LEATHER_HELMET || item == net.minecraft.item.Items.LEATHER_BOOTS || item == net.minecraft.item.Items.GOLDEN_HELMET || item == net.minecraft.item.Items.GOLDEN_BOOTS || item == net.minecraft.item.Items.CHAINMAIL_BOOTS) return 1;
        if (item == net.minecraft.item.Items.LEATHER_LEGGINGS || item == net.minecraft.item.Items.GOLDEN_LEGGINGS || item == net.minecraft.item.Items.CHAINMAIL_HELMET || item == net.minecraft.item.Items.IRON_HELMET || item == net.minecraft.item.Items.IRON_BOOTS) return 2;
        if (item == net.minecraft.item.Items.LEATHER_CHESTPLATE || item == net.minecraft.item.Items.CHAINMAIL_LEGGINGS || item == net.minecraft.item.Items.GOLDEN_CHESTPLATE || item == net.minecraft.item.Items.DIAMOND_HELMET || item == net.minecraft.item.Items.DIAMOND_BOOTS) return 3;
        if (item == net.minecraft.item.Items.CHAINMAIL_CHESTPLATE || item == net.minecraft.item.Items.IRON_LEGGINGS) return 5;
        if (item == net.minecraft.item.Items.IRON_CHESTPLATE || item == net.minecraft.item.Items.DIAMOND_LEGGINGS) return 6;
        if (item == net.minecraft.item.Items.DIAMOND_CHESTPLATE) return 8;
        return 0;
    }

    public static double getEntityHealth(LivingEntity ent) {
        if (ent instanceof PlayerEntity player) {
            return (double) (player.getHealth() + player.getAbsorptionAmount()) * (getEntityArmor(player) / 20.0);
        }
        return ent.getHealth() + ent.getAbsorptionAmount();
    }

    public static Vec3d getPoint(Entity target, IEntityLiving target1) {
        double hitboxSize = target.getBoundingBox().maxY - target.getBoundingBox().minY;
        double additional = hitboxSize/2;
        Vec3d pos = getBestPoint(mc.player.getEyePos(), target);
        pos = new Vec3d(pos.x, new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, additional + ((int) mc.player.getY() > (int) pos.y ? 0.5f : 0), 0).y, pos.z);

        if (Minced.getInstance().getModuleHandler().get(AttackAura.class).isEnabled() && Minced.getInstance().getModuleHandler().get(AttackAura.class).rotateBackTrack.isEnabled() && Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled() && !target1.getBackTrack().isEmpty()) {
            for (BackTrack.Position track : target1.getBackTrack()) {
                Vec3d trackPos = getBestPoint(mc.player.getEyePos(), target).subtract(new Vec3d(target.getX(), target.getY(), target.getZ())).add(track.getPos());
                trackPos = new Vec3d(trackPos.x, new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, additional, 0).y, trackPos.z);

                if (distanceTo(trackPos) < distanceTo(pos)) {
                    pos = trackPos;
                }
            }
        }

        return pos;
    }
    public static double distanceTo(Vec3d point) {
        return new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ()).add(0, mc.player.getStandingEyeHeight(), 0).distanceTo(point);
    }
    public static Vec3d getBestPoint(Vec3d pos, Entity entity) {
        if (entity == null) return new Vec3d(0.0D, 0.0D, 0.0D);

        double safePoint = 0;

        return new Vec3d(
                MathHelper.clamp(pos.x,
                        entity.getBoundingBox().minX + safePoint,
                        entity.getBoundingBox().maxX - safePoint),

                MathHelper.clamp(pos.y,
                        entity.getBoundingBox().minY + safePoint,
                        entity.getBoundingBox().maxY - safePoint),

                MathHelper.clamp(pos.z,
                        entity.getBoundingBox().minZ + safePoint,
                        entity.getBoundingBox().maxZ - safePoint)
        );
    }
    public static boolean isPlayerInWeb() {
        Box playerBox = mc.player.getBoundingBox();
        BlockPos playerPosition = MathUtil.ofFloored(mc.player.getX(), mc.player.getY(), mc.player.getZ());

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

    private static boolean isBlockCobweb(Box playerBox, BlockPos blockPos) {
        return playerBox.intersects(new Box(blockPos, blockPos.add(1, 1, 1))) && mc.world.getBlockState(blockPos).getBlock() == Blocks.COBWEB;
    }
    
    public static float getCurrentItemAttackStrengthDelay() {
        //? if >=1.12 {
        return (float)(1.0D / mc.player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_SPEED) * 20.0D);
        //?} else
        /*return 0.0F;*/
    }
    public static int findItemSlot(Item item) {
        return findItemSlot(item, true);
    }

    public static int findItemSlot(Item item, boolean armor) {
        if (armor) {
            for (ItemStack stack : Compat.armor(mc.player)) {
                if (!Compat.isEmpty(stack) && stack.getItem() == item) {
                    return -2;
                }
            }
        }
        int slot = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            if (!Compat.isEmpty(s) && s.getItem() == item) {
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
        return mc.player.getAttackCooldownProgress(pAdjustTicks);
    }

    public static boolean isAboveWater() {
        return mc.player.isSubmergedInWater() || mc.world.getBlockState(MathUtil.ofFloored(mc.player.getX(), mc.player.getY() - 0.4, mc.player.getZ())).getBlock() == Blocks.WATER;
    }
    public static boolean checkGround(float f2) {
        if (mc.player.getY() < 0.0) return false;
        return mc.world.doesBoxCollide(mc.player, mc.player.getBoundingBox().offset(0.0, -f2, 0.0)).isEmpty();
    }

    private static @NotNull Vec3d getRotationVector(float yaw, float pitch) {
        return new Vec3d(MathHelper.sin(-pitch * 0.017453292F) * MathHelper.cos(yaw * 0.017453292F), -MathHelper.sin(yaw * 0.017453292F), MathHelper.cos(-pitch * 0.017453292F) * MathHelper.cos(yaw * 0.017453292F));
    }

    public static BlockHitResult rayTrace(double dst, float yaw, float pitch) {
        Vec3d vec3d = mc.player.getCameraPosVec(Compat.partialTick(false));
        Vec3d vec3d2 = getRotationVector(pitch, yaw);
        Vec3d vec3d3 = vec3d.add(vec3d2.x * dst, vec3d2.y * dst, vec3d2.z * dst);
        return Compat.raycastBlocks(vec3d, vec3d3, false);
    }

    public static Entity getRtxTarget(float yaw, float pitch, float distance, boolean ignoreWalls) {
        Entity targetedEntity = null;
        BlockHitResult result = ignoreWalls ? null : rayTrace(distance, yaw, pitch);
        Vec3d vec3d = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ()).add(0, mc.player.getEyeHeight(), 0);
        double distancePow2 = Math.pow(distance, 2);
        if (result != null) distancePow2 = result.getPos().squaredDistanceTo(vec3d);
        Vec3d vec3d2 = getRotationVector(pitch, yaw);
        Vec3d vec3d3 = vec3d.add(vec3d2.x * distance, vec3d2.y * distance, vec3d2.z * distance);
        Box box = mc.player.getBoundingBox().stretch(vec3d2.x * distance, vec3d2.y * distance, vec3d2.z * distance).expand(1.0, 1.0, 1.0);
        BlockHitResult entityHitResult = Compat.raycastEntity(mc.player, vec3d, vec3d3, box, Compat::canHit, distancePow2);
        if (entityHitResult != null) {
            Entity entity2 = entityHitResult.getEntity();
            Vec3d vec3d4 = entityHitResult.getPos();
            double g = vec3d.squaredDistanceTo(vec3d4);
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
        IHolder.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
    }

    public static void enableSprint() {
        mc.player.setSprinting(true);
        IHolder.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
    }

    public static float squaredDistanceFromEyes(@NotNull Vec3d vec) {
        if (mc.player == null) return 0;

        double d0 = vec.x - mc.player.getX();
        double d1 = vec.z - mc.player.getZ();
        double d2 = vec.y - (mc.player.getY() + mc.player.getEyeHeight());
        return (float) (d0 * d0 + d1 * d1 + d2 * d2);
    }
    public static float[] calcAngle(Vec3d to) {
        if (to == null) return null;
        double difX = to.x - mc.player.getEyePos().x;
        double difY = (to.y - mc.player.getEyePos().y) * -1.0;
        double difZ = to.z - mc.player.getEyePos().z;
        double dist = MathHelper.sqrt((float) (difX * difX + difZ * difZ));
        return new float[]{(float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(difZ, difX)) - 90.0), (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(difY, dist)))};
    }
    public static boolean checkRtx(float yaw, float pitch, float distance, boolean ignorewalls, boolean raytrace) {
        if (!raytrace)
            return true;

        BlockHitResult result = rayTrace(distance, yaw, pitch);
        Vec3d startPoint = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ()).add(0, mc.player.getEyeHeight(), 0);
        double distancePow2 = Math.pow(distance, 2);

        if (result != null)
            distancePow2 = startPoint.squaredDistanceTo(result.getPos());

        Vec3d rotationVector = getRotationVector(pitch, yaw).multiply(distance);
        Vec3d endPoint = startPoint.add(rotationVector);

        Box entityArea = mc.player.getBoundingBox().stretch(rotationVector.x, rotationVector.y, rotationVector.z).expand(1.0, 1.0, 1.0);

        BlockHitResult ehr = null;

        double maxDistance = Math.max(distancePow2, Math.pow(ignorewalls ? distance : 0, 2));

        if (AttackAura.target != null) {
            ehr = Compat.raycastEntity(mc.player, startPoint, endPoint, entityArea, e -> Compat.canHit(e) && e == AttackAura.target, maxDistance);
        }

        if (ehr != null) {
            // "Ignore Walls" on = a wall in the way doesn't matter (this was inverted), and raycast never returns null:
            // no wall in the way is a MISS result
            boolean allowedWallDistance = startPoint.squaredDistanceTo(ehr.getPos()) <= Math.pow(ignorewalls ? distance : 0, 2);
            boolean wallMissing = result == null || result.getType() == BlockHitResult.Type.MISS;
            boolean wallBehindEntity = startPoint.squaredDistanceTo(ehr.getPos()) < distancePow2;
            boolean allowWallHit = wallMissing || allowedWallDistance || wallBehindEntity;

            if (allowWallHit && startPoint.squaredDistanceTo(ehr.getPos()) <= Math.pow(distance, 2))
                return ehr.getEntity() == AttackAura.target;
        }

        return false;
    }

    public static float[] calcAngle(Vec3d from, Vec3d to) {
        if (to == null) return null;
        double difX = to.x - from.x;
        double difY = (to.y - from.y) * -1.0;
        double difZ = to.z - from.z;
        double dist = MathHelper.sqrt((float) (difX * difX + difZ * difZ));
        return new float[]{(float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(difZ, difX)) - 90.0), (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(difY, dist)))};
    }

}
