// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import java.util.function.BiFunction;
import free.minced.crystal.CrystalPvP;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.BlockView;
import net.minecraft.world.GameMode;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class DamageUtils {
   public static final DamageUtils.RaycastFactory HIT_FACTORY = (context, blockPos) -> {
      BlockState blockState = CrystalPvP.mc.world.getBlockState(blockPos);
      return blockState.getBlock().getBlastResistance() < 600.0F
         ? null
         : blockState.getCollisionShape(CrystalPvP.mc.world, blockPos).raycast(context.start(), context.end(), blockPos);
   };

   private DamageUtils() {
   }

   public static float crystalDamage(
      LivingEntity target, Vec3d targetPos, Box targetBox, Vec3d explosionPos, DamageUtils.RaycastFactory raycastFactory
   ) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 12.0F, raycastFactory);
   }

   public static float bedDamage(LivingEntity target, Vec3d targetPos, Box targetBox, Vec3d explosionPos, DamageUtils.RaycastFactory raycastFactory) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 10.0F, raycastFactory);
   }

   public static float anchorDamage(
      LivingEntity target, Vec3d targetPos, Box targetBox, Vec3d explosionPos, DamageUtils.RaycastFactory raycastFactory
   ) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 10.0F, raycastFactory);
   }

   public static float explosionDamage(
      LivingEntity target, Vec3d targetPos, Box targetBox, Vec3d explosionPos, float power, DamageUtils.RaycastFactory raycastFactory
   ) {
      double modDistance = distance(
         targetPos.x, targetPos.y, targetPos.z, explosionPos.x, explosionPos.y, explosionPos.z
      );
      if (modDistance > power) {
         return 0.0F;
      }

      double exposure = getExposure(explosionPos, targetBox, raycastFactory);
      double impact = (1.0 - modDistance / power) * exposure;
      float damage = (int)((impact * impact + impact) / 2.0 * 7.0 * 12.0 + 1.0);
      return calculateReductions(damage, target, CrystalPvP.mc.world.getDamageSources().explosion(null));
   }

   public static double distance(double x1, double y1, double z1, double x2, double y2, double z2) {
      return Math.sqrt(squaredDistance(x1, y1, z1, x2, y2, z2));
   }

   public static double distanceTo(Entity entity) {
      return distanceTo(entity.getX(), entity.getY(), entity.getZ());
   }

   public static double distanceTo(BlockPos blockPos) {
      return distanceTo(blockPos.getX(), blockPos.getY(), blockPos.getZ());
   }

   public static double distanceTo(Vec3d vec3d) {
      return distanceTo(vec3d.getX(), vec3d.getY(), vec3d.getZ());
   }

   public static double distanceTo(double x, double y, double z) {
      return Math.sqrt(squaredDistanceTo(x, y, z));
   }

   public static double squaredDistanceTo(Entity entity) {
      return squaredDistanceTo(entity.getX(), entity.getY(), entity.getZ());
   }

   public static double squaredDistanceTo(BlockPos blockPos) {
      return squaredDistanceTo(blockPos.getX(), blockPos.getY(), blockPos.getZ());
   }

   public static double squaredDistanceTo(double x, double y, double z) {
      return squaredDistance(CrystalPvP.mc.player.getX(), CrystalPvP.mc.player.getY(), CrystalPvP.mc.player.getZ(), x, y, z);
   }

   public static double squaredDistance(double x1, double y1, double z1, double x2, double y2, double z2) {
      double f = x1 - x2;
      double g = y1 - y2;
      double h = z1 - z2;
      return org.joml.Math.fma(f, f, org.joml.Math.fma(g, g, h * h));
   }

   public static float crystalDamage(LivingEntity target, Vec3d crystal, boolean predictMovement, BlockPos obsidianPos) {
      return overridingExplosionDamage(target, crystal, 12.0F, predictMovement, obsidianPos, Blocks.OBSIDIAN.getDefaultState());
   }

   public static float crystalDamage(LivingEntity target, Vec3d crystal) {
      return explosionDamage(target, crystal, 12.0F, false);
   }

   public static float bedDamage(LivingEntity target, Vec3d bed) {
      return explosionDamage(target, bed, 10.0F, false);
   }

   public static float anchorDamage(LivingEntity target, Vec3d anchor) {
      return overridingExplosionDamage(target, anchor, 10.0F, false, BlockPos.ofFloored(anchor), Blocks.AIR.getDefaultState());
   }

   private static float overridingExplosionDamage(
      LivingEntity target, Vec3d explosionPos, float power, boolean predictMovement, BlockPos overridePos, BlockState overrideState
   ) {
      return explosionDamage(target, explosionPos, power, predictMovement, getOverridingHitFactory(overridePos, overrideState));
   }

   private static float explosionDamage(LivingEntity target, Vec3d explosionPos, float power, boolean predictMovement) {
      return explosionDamage(target, explosionPos, power, predictMovement, HIT_FACTORY);
   }

   public static GameMode getGameMode(PlayerEntity player) {
      PlayerListEntry playerListEntry = CrystalPvP.mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
      return playerListEntry == null ? GameMode.SPECTATOR : playerListEntry.getGameMode();
   }

   private static float explosionDamage(
      LivingEntity target, Vec3d explosionPos, float power, boolean predictMovement, DamageUtils.RaycastFactory raycastFactory
   ) {
      if (target == null) {
         return 0.0F;
      } else if (target instanceof PlayerEntity player && getGameMode(player) == GameMode.CREATIVE) {
         return 0.0F;
      } else {
         Vec3d position = predictMovement ? target.getEntityPos().add(target.getVelocity()) : target.getEntityPos();
         Box box = target.getBoundingBox();
         if (predictMovement) {
            box = box.offset(target.getVelocity());
         }

         return explosionDamage(target, position, box, explosionPos, power, raycastFactory);
      }
   }

   public static DamageUtils.RaycastFactory getOverridingHitFactory(BlockPos overridePos, BlockState overrideState) {
      return (context, blockPos) -> {
         BlockState blockState;
         if (blockPos.equals(overridePos)) {
            blockState = overrideState;
         } else {
            blockState = CrystalPvP.mc.world.getBlockState(blockPos);
            if (blockState.getBlock().getBlastResistance() < 600.0F) {
               return null;
            }
         }

         return blockState.getCollisionShape(CrystalPvP.mc.world, blockPos).raycast(context.start(), context.end(), blockPos);
      };
   }

   public static float getAttackDamage(LivingEntity attacker, LivingEntity target) {
      float itemDamage = (float)attacker.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
      DamageSource damageSource = attacker instanceof PlayerEntity player
         ? CrystalPvP.mc.world.getDamageSources().playerAttack(player)
         : CrystalPvP.mc.world.getDamageSources().mobAttack(attacker);
      ItemStack stack = attacker.getWeaponStack();
      float enchantDamage = 0.0F;
      if (attacker instanceof PlayerEntity playerEntity) {
         float charge = playerEntity.getAttackCooldownProgress(0.5F);
         itemDamage *= 0.2F + charge * charge * 0.8F;
         enchantDamage *= charge;
         if (charge > 0.9F
            && attacker.fallDistance > 0.0
            && !attacker.isOnGround()
            && !attacker.isClimbing()
            && !attacker.isTouchingWater()
            && !attacker.hasStatusEffect(StatusEffects.BLINDNESS)
            && !attacker.hasVehicle()) {
            itemDamage *= 1.5F;
         }
      }

      float damage = itemDamage + enchantDamage;
      return calculateReductions(damage, target, damageSource);
   }

   public static float fallDamage(LivingEntity entity) {
      if (entity instanceof PlayerEntity player && player.getAbilities().flying) {
         return 0.0F;
      } else if (!entity.hasStatusEffect(StatusEffects.SLOW_FALLING) && !entity.hasStatusEffect(StatusEffects.LEVITATION)) {
         int surface = CrystalPvP.mc
            .world
            .getWorldChunk(entity.getBlockPos())
            .getHeightmap(Heightmap.Type.MOTION_BLOCKING)
            .get(entity.getBlockX() & 15, entity.getBlockZ() & 15);
         if (entity.getBlockY() >= surface) {
            return fallDamageReductions(entity, surface);
         }

         BlockHitResult raycastResult = CrystalPvP.mc
            .world
            .raycast(
               new RaycastContext(
                  entity.getEntityPos(),
                  new Vec3d(entity.getX(), CrystalPvP.mc.world.getBottomY(), entity.getZ()),
                  ShapeType.COLLIDER,
                  FluidHandling.WATER,
                  entity
               )
            );
         return raycastResult.getType() == HitResult.Type.MISS ? 0.0F : fallDamageReductions(entity, raycastResult.getBlockPos().getY());
      } else {
         return 0.0F;
      }
   }

   private static float fallDamageReductions(LivingEntity entity, int surface) {
      int fallHeight = (int)(entity.getY() - surface + entity.fallDistance - 3.0);
      StatusEffectInstance jumpBoostInstance = entity.getStatusEffect(StatusEffects.JUMP_BOOST);
      if (jumpBoostInstance != null) {
         fallHeight -= jumpBoostInstance.getAmplifier() + 1;
      }

      return calculateReductions(fallHeight, entity, CrystalPvP.mc.world.getDamageSources().fall());
   }

   public static float calculateReductions(float damage, LivingEntity entity, DamageSource damageSource) {
      if (damageSource.isScaledWithDifficulty()) {
         switch (CrystalPvP.mc.world.getDifficulty()) {
            case EASY:
               damage = Math.min(damage / 2.0F + 1.0F, damage);
               break;
            case HARD:
               damage *= 1.5F;
         }
      }

      damage = DamageUtil.getDamageLeft(entity, damage, damageSource, getArmor(entity), (float)entity.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS));
      damage = resistanceReduction(entity, damage);
      damage = protectionReduction(entity, damage, damageSource);
      return Math.max(damage, 0.0F);
   }

   private static float getArmor(LivingEntity entity) {
      return (float)Math.floor(entity.getAttributeValue(EntityAttributes.ARMOR));
   }

   private static float protectionReduction(LivingEntity player, float damage, DamageSource source) {
      return DamageUtil.getInflictedDamage(damage, 0.0F);
   }

   private static float resistanceReduction(LivingEntity player, float damage) {
      StatusEffectInstance resistance = player.getStatusEffect(StatusEffects.RESISTANCE);
      if (resistance != null) {
         int lvl = resistance.getAmplifier() + 1;
         damage *= 1.0F - lvl * 0.2F;
      }

      return Math.max(damage, 0.0F);
   }

   private static float getExposure(Vec3d source, Box box, DamageUtils.RaycastFactory raycastFactory) {
      double xDiff = box.maxX - box.minX;
      double yDiff = box.maxY - box.minY;
      double zDiff = box.maxZ - box.minZ;
      double xStep = 1.0 / (xDiff * 2.0 + 1.0);
      double yStep = 1.0 / (yDiff * 2.0 + 1.0);
      double zStep = 1.0 / (zDiff * 2.0 + 1.0);
      if (xStep > 0.0 && yStep > 0.0 && zStep > 0.0) {
         int misses = 0;
         int hits = 0;
         double xOffset = (1.0 - Math.floor(1.0 / xStep) * xStep) * 0.5;
         double zOffset = (1.0 - Math.floor(1.0 / zStep) * zStep) * 0.5;
         xStep *= xDiff;
         yStep *= yDiff;
         zStep *= zDiff;
         double startX = box.minX + xOffset;
         double startY = box.minY;
         double startZ = box.minZ + zOffset;
         double endX = box.maxX + xOffset;
         double endY = box.maxY;
         double endZ = box.maxZ + zOffset;

         for (double x = startX; x <= endX; x += xStep) {
            for (double y = startY; y <= endY; y += yStep) {
               for (double z = startZ; z <= endZ; z += zStep) {
                  Vec3d position = new Vec3d(x, y, z);
                  if (raycast(new DamageUtils.ExposureRaycastContext(position, source), raycastFactory) == null) {
                     misses++;
                  }

                  hits++;
               }
            }
         }

         return (float)misses / hits;
      } else {
         return 0.0F;
      }
   }

   private static BlockHitResult raycast(DamageUtils.ExposureRaycastContext context, DamageUtils.RaycastFactory raycastFactory) {
      return (BlockHitResult)BlockView.raycast(context.start, context.end, context, raycastFactory, ctx -> null);
   }

   public record ExposureRaycastContext(Vec3d start, Vec3d end) {
   }

   @FunctionalInterface
   public interface RaycastFactory extends BiFunction<DamageUtils.ExposureRaycastContext, BlockPos, BlockHitResult> {
   }
}
