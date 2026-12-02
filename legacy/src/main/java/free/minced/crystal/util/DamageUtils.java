// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import free.minced.compat.FallDistance;

import free.minced.compat.Effects;

import java.util.function.BiFunction;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import free.minced.crystal.CrystalPvP;
//? if >=1.12 {
import net.minecraft.world.GameMode;
//?} else
/*import net.minecraft.world.level.LevelInfo.GameMode;*/

public class DamageUtils {
   /** Only blast resistant blocks (obsidian, bedrock, ...) shield from the explosion; the rest is blown up first. */
   public static final DamageUtils.RaycastFactory HIT_FACTORY = (context, blockPos) -> {
      BlockState blockState = CrystalPvP.mc.world.getBlockState(blockPos);
      return CrystalCompat.blastResistance(blockState) < 600.0F ? null : hit(blockState, blockPos, context);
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
      return calculateReductions(damage, target, CrystalCompat.explosionSource());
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
      return distanceTo(vec3d.x, vec3d.y, vec3d.z);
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
      return f * f + g * g + h * h;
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

   // (anchorDamage dropped: respawn anchors don't exist before 1.16)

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
      } else if (target instanceof PlayerEntity && getGameMode((PlayerEntity) target) == GameMode.CREATIVE) {
         return 0.0F;
      } else {
         Vec3d position = predictMovement ? target.getPos().add(target.getVelocity()) : target.getPos();
         Box box = target.getBoundingBox();
         if (predictMovement) {
            Vec3d velocity = target.getVelocity();
            box = box.offset(velocity.x, velocity.y, velocity.z);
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
            if (CrystalCompat.blastResistance(blockState) < 600.0F) {
               return null;
            }
         }

         return hit(blockState, blockPos, context);
      };
   }

   /** The ray hitting the block's collision box (modern VoxelShape.raycast), or null. */
   private static BlockHitResult hit(BlockState state, BlockPos pos, DamageUtils.ExposureRaycastContext context) {
      Box box = CrystalCompat.collisionBox(state, pos);
      BlockHitResult hit = box == null ? null : box.method_585(context.start(), context.end());
      // old Minecraft's box intercept counts a hit at the very end of the segment, modern Minecraft's (and the explosion's
      // own ray cast) doesn't: a crystal standing on obsidian would otherwise hide everyone from its own explosion
      return hit != null && hit.pos.squaredDistanceTo(context.end()) < 1.0E-10 ? null : hit;
   }

   public static float getAttackDamage(LivingEntity attacker, LivingEntity target) {
      float itemDamage = (float)attacker.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
      DamageSource damageSource = attacker instanceof PlayerEntity
         ? DamageSource.player((PlayerEntity) attacker)
         : DamageSource.mob(attacker);
      float enchantDamage = 0.0F;
      if (attacker instanceof PlayerEntity) {
         PlayerEntity playerEntity = (PlayerEntity) attacker;
         float charge = playerEntity.getAttackCooldownProgress(0.5F);
         itemDamage *= 0.2F + charge * charge * 0.8F;
         enchantDamage *= charge;
         if (charge > 0.9F
            && FallDistance.of(attacker) > 0.0
            && !attacker.isOnGround()
            && !attacker.isClimbing()
            && !attacker.isTouchingWater()
            && !attacker.hasStatusEffect(Effects.BLINDNESS)
            && !attacker.hasVehicle()) {
            itemDamage *= 1.5F;
         }
      }

      float damage = itemDamage + enchantDamage;
      return calculateReductions(damage, target, damageSource);
   }

   public static float fallDamage(LivingEntity entity) {
      if (entity instanceof PlayerEntity && ((PlayerEntity) entity).getAbilities().flying) {
         return 0.0F;
      } else if (Effects.LEVITATION == null || !entity.hasStatusEffect(Effects.LEVITATION)) {
         // (no slow falling before 1.13; no levitation before 1.9)
         int surface = CrystalPvP.mc
            .world
            .getWorldChunk(entity.getBlockPos())
            .getHighestBlockY(entity.getBlockX() & 15, entity.getBlockZ() & 15);
         if (entity.getBlockY() >= surface) {
            return fallDamageReductions(entity, surface);
         }

         BlockHitResult raycastResult = CrystalCompat.raycast(
            entity.getPos(), new Vec3d(entity.getX(), free.minced.compat.Compat.minY(CrystalPvP.mc.world), entity.getZ()), true, true
         );
         return raycastResult == null || raycastResult.getType() == BlockHitResult.Type.MISS
            ? 0.0F
            : fallDamageReductions(entity, raycastResult.getBlockPos().getY());
      } else {
         return 0.0F;
      }
   }

   private static float fallDamageReductions(LivingEntity entity, int surface) {
      int fallHeight = (int)(entity.getY() - surface + FallDistance.of(entity) - 3.0);
      StatusEffectInstance jumpBoostInstance = entity.getStatusEffect(Effects.JUMP_BOOST);
      if (jumpBoostInstance != null) {
         fallHeight -= jumpBoostInstance.getAmplifier() + 1;
      }

      return calculateReductions(fallHeight, entity, DamageSource.FALL);
   }

   public static float calculateReductions(float damage, LivingEntity entity, DamageSource damageSource) {
      if (damageSource.isScaledWithDifficulty()) {
         switch (CrystalPvP.mc.world.getDifficulty()) {
            case EASY:
               damage = Math.min(damage / 2.0F + 1.0F, damage);
               break;
            case HARD:
               damage *= 1.5F;
               break;
            default:
         }
      }

      damage = CrystalCompat.applyArmor(entity, damage, damageSource);
      damage = resistanceReduction(entity, damage);
      damage = protectionReduction(entity, damage, damageSource);
      return Math.max(damage, 0.0F);
   }

   /** Respect leaves protection enchantments out (0 points), which errs on the side of more damage. */
   private static float protectionReduction(LivingEntity player, float damage, DamageSource source) {
      return CrystalCompat.applyProtection(damage, 0);
   }

   private static float resistanceReduction(LivingEntity player, float damage) {
      StatusEffectInstance resistance = player.getStatusEffect(Effects.RESISTANCE);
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
      return CrystalCompat.traverse(context.start(), context.end(), pos -> raycastFactory.apply(context, pos));
   }

   @com.github.bsideup.jabel.Desugar

   public record ExposureRaycastContext(Vec3d start, Vec3d end) {
   }

   @FunctionalInterface
   public interface RaycastFactory extends BiFunction<DamageUtils.ExposureRaycastContext, BlockPos, BlockHitResult> {
   }
}
