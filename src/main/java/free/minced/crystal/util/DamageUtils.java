// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import free.minced.compat.FallDistance;

import free.minced.compat.Effects;

import java.util.function.BiFunction;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import free.minced.crystal.CrystalPvP;

public class DamageUtils {
   public static final DamageUtils.RaycastFactory HIT_FACTORY = (context, blockPos) -> {
      BlockState blockState = CrystalPvP.mc.level.getBlockState(blockPos);
      return blockState.getBlock().getExplosionResistance() < 600.0F
         ? null
         : blockState.getCollisionShape(CrystalPvP.mc.level, blockPos).clip(context.start(), context.end(), blockPos);
   };

   private DamageUtils() {
   }

   public static float crystalDamage(
      LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, DamageUtils.RaycastFactory raycastFactory
   ) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 12.0F, raycastFactory);
   }

   public static float bedDamage(LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, DamageUtils.RaycastFactory raycastFactory) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 10.0F, raycastFactory);
   }

   public static float anchorDamage(
      LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, DamageUtils.RaycastFactory raycastFactory
   ) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 10.0F, raycastFactory);
   }

   public static float explosionDamage(
      LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, float power, DamageUtils.RaycastFactory raycastFactory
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
      return calculateReductions(damage, target, CrystalPvP.mc.level.damageSources().explosion(null));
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

   public static double distanceTo(Vec3 vec3d) {
      return distanceTo(vec3d.x(), vec3d.y(), vec3d.z());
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

   public static float crystalDamage(LivingEntity target, Vec3 crystal, boolean predictMovement, BlockPos obsidianPos) {
      return overridingExplosionDamage(target, crystal, 12.0F, predictMovement, obsidianPos, Blocks.OBSIDIAN.defaultBlockState());
   }

   public static float crystalDamage(LivingEntity target, Vec3 crystal) {
      return explosionDamage(target, crystal, 12.0F, false);
   }

   public static float bedDamage(LivingEntity target, Vec3 bed) {
      return explosionDamage(target, bed, 10.0F, false);
   }

   public static float anchorDamage(LivingEntity target, Vec3 anchor) {
      return overridingExplosionDamage(target, anchor, 10.0F, false, BlockPos.containing(anchor), Blocks.AIR.defaultBlockState());
   }

   private static float overridingExplosionDamage(
      LivingEntity target, Vec3 explosionPos, float power, boolean predictMovement, BlockPos overridePos, BlockState overrideState
   ) {
      return explosionDamage(target, explosionPos, power, predictMovement, getOverridingHitFactory(overridePos, overrideState));
   }

   private static float explosionDamage(LivingEntity target, Vec3 explosionPos, float power, boolean predictMovement) {
      return explosionDamage(target, explosionPos, power, predictMovement, HIT_FACTORY);
   }

   public static GameType getGameMode(Player player) {
      PlayerInfo playerListEntry = CrystalPvP.mc.getConnection().getPlayerInfo(player.getUUID());
      return playerListEntry == null ? GameType.SPECTATOR : playerListEntry.getGameMode();
   }

   private static float explosionDamage(
      LivingEntity target, Vec3 explosionPos, float power, boolean predictMovement, DamageUtils.RaycastFactory raycastFactory
   ) {
      if (target == null) {
         return 0.0F;
      } else if (target instanceof Player player && getGameMode(player) == GameType.CREATIVE) {
         return 0.0F;
      } else {
         Vec3 position = predictMovement ? target.position().add(target.getDeltaMovement()) : target.position();
         AABB box = target.getBoundingBox();
         if (predictMovement) {
            box = box.move(target.getDeltaMovement());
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
            blockState = CrystalPvP.mc.level.getBlockState(blockPos);
            if (blockState.getBlock().getExplosionResistance() < 600.0F) {
               return null;
            }
         }

         return blockState.getCollisionShape(CrystalPvP.mc.level, blockPos).clip(context.start(), context.end(), blockPos);
      };
   }

   public static float getAttackDamage(LivingEntity attacker, LivingEntity target) {
      float itemDamage = (float)attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
      DamageSource damageSource = attacker instanceof Player player
         ? CrystalPvP.mc.level.damageSources().playerAttack(player)
         : CrystalPvP.mc.level.damageSources().mobAttack(attacker);
      //? if >=1.21 {
      ItemStack stack = attacker.getWeaponItem();
      //?} else
      /*ItemStack stack = attacker.getMainHandItem();*/
      float enchantDamage = 0.0F;
      if (attacker instanceof Player playerEntity) {
         float charge = playerEntity.getAttackStrengthScale(0.5F);
         itemDamage *= 0.2F + charge * charge * 0.8F;
         enchantDamage *= charge;
         if (charge > 0.9F
            && FallDistance.of(attacker) > 0.0
            && !attacker.onGround()
            && !attacker.onClimbable()
            && !attacker.isInWater()
            && !attacker.hasEffect(MobEffects.BLINDNESS)
            && !attacker.isPassenger()) {
            itemDamage *= 1.5F;
         }
      }

      float damage = itemDamage + enchantDamage;
      return calculateReductions(damage, target, damageSource);
   }

   public static float fallDamage(LivingEntity entity) {
      if (entity instanceof Player player && player.getAbilities().flying) {
         return 0.0F;
      } else if (!entity.hasEffect(MobEffects.SLOW_FALLING) && !entity.hasEffect(MobEffects.LEVITATION)) {
         int surface = CrystalPvP.mc
            .level
            .getChunkAt(entity.blockPosition())
            .getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING)
            .getFirstAvailable(entity.getBlockX() & 15, entity.getBlockZ() & 15);
         if (entity.getBlockY() >= surface) {
            return fallDamageReductions(entity, surface);
         }

         BlockHitResult raycastResult = CrystalPvP.mc
            .level
            .clip(
               new ClipContext(
                  entity.position(),
                  new Vec3(entity.getX(), free.minced.compat.Compat.minY(CrystalPvP.mc.level), entity.getZ()),
                  Block.COLLIDER,
                  Fluid.WATER,
                  entity
               )
            );
         return raycastResult.getType() == HitResult.Type.MISS ? 0.0F : fallDamageReductions(entity, raycastResult.getBlockPos().getY());
      } else {
         return 0.0F;
      }
   }

   private static float fallDamageReductions(LivingEntity entity, int surface) {
      int fallHeight = (int)(entity.getY() - surface + FallDistance.of(entity) - 3.0);
      MobEffectInstance jumpBoostInstance = entity.getEffect(Effects.JUMP_BOOST);
      if (jumpBoostInstance != null) {
         fallHeight -= jumpBoostInstance.getAmplifier() + 1;
      }

      return calculateReductions(fallHeight, entity, CrystalPvP.mc.level.damageSources().fall());
   }

   public static float calculateReductions(float damage, LivingEntity entity, DamageSource damageSource) {
      if (damageSource.scalesWithDifficulty()) {
         switch (CrystalPvP.mc.level.getDifficulty()) {
            case EASY:
               damage = Math.min(damage / 2.0F + 1.0F, damage);
               break;
            case HARD:
               damage *= 1.5F;
         }
      }

      damage = free.minced.compat.Compat.damageAfterAbsorb(entity, damage, damageSource, getArmor(entity), (float)entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
      damage = resistanceReduction(entity, damage);
      damage = protectionReduction(entity, damage, damageSource);
      return Math.max(damage, 0.0F);
   }

   private static float getArmor(LivingEntity entity) {
      return (float)Math.floor(entity.getAttributeValue(Attributes.ARMOR));
   }

   private static float protectionReduction(LivingEntity player, float damage, DamageSource source) {
      return CombatRules.getDamageAfterMagicAbsorb(damage, 0.0F);
   }

   private static float resistanceReduction(LivingEntity player, float damage) {
      MobEffectInstance resistance = player.getEffect(Effects.RESISTANCE);
      if (resistance != null) {
         int lvl = resistance.getAmplifier() + 1;
         damage *= 1.0F - lvl * 0.2F;
      }

      return Math.max(damage, 0.0F);
   }

   private static float getExposure(Vec3 source, AABB box, DamageUtils.RaycastFactory raycastFactory) {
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
                  Vec3 position = new Vec3(x, y, z);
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
      return (BlockHitResult)BlockGetter.traverseBlocks(context.start, context.end, context, raycastFactory, ctx -> null);
   }

   public record ExposureRaycastContext(Vec3 start, Vec3 end) {
   }

   @FunctionalInterface
   public interface RaycastFactory extends BiFunction<DamageUtils.ExposureRaycastContext, BlockPos, BlockHitResult> {
   }
}
