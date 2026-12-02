// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import free.minced.compat.FallDistance;

import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import free.minced.crystal.CrystalPvP;
import free.minced.Minced;

public final class WorldUtils {
   public static boolean isDeadBodyNearby() {
      return CrystalPvP.mc
         .level
         .players()
         .parallelStream()
         .filter(e -> e != CrystalPvP.mc.player)
         .filter(e -> e.distanceToSqr(CrystalPvP.mc.player) <= 36.0)
         .anyMatch(LivingEntity::isDeadOrDying);
   }

   public static Entity findNearestEntity(Player toPlayer, float radius, boolean seeOnly) {
      float mr = Float.MAX_VALUE;
      Entity entity = null;
      assert CrystalPvP.mc.level != null;

      for (Entity e : CrystalPvP.mc.level.entitiesForRendering()) {
         float d = e.distanceTo(toPlayer);
         if (e != toPlayer && d <= radius && CrystalPvP.mc.player.hasLineOfSight(e) == seeOnly && d < mr) {
            mr = d;
            entity = e;
         }
      }

      return entity;
   }

   public static double distance(Vec3 fromVec, Vec3 toVec) {
      return Math.sqrt(
         Math.pow(toVec.x - fromVec.x, 2.0)
            + Math.pow(toVec.y - fromVec.y, 2.0)
            + Math.pow(toVec.z - fromVec.z, 2.0)
      );
   }

   public static Player findNearestPlayer(Player toPlayer, float range, boolean seeOnly, boolean excludeFriends) {
      float minRange = Float.MAX_VALUE;
      Player minPlayer = null;

      for (Player player : CrystalPvP.mc.level.players()) {
         float distance = (float)distance(toPlayer.position(), player.position());
         if ((
               !excludeFriends
                  || !Minced.getInstance().getPartnerHandler().isFriend(player)
            )
            && player != toPlayer
            && distance <= range
            && player.hasLineOfSight(toPlayer) == seeOnly
            && distance < minRange) {
            minRange = distance;
            minPlayer = player;
         }
      }

      return minPlayer;
   }

   public static Vec3 getPlayerLookVec(float yaw, float pitch) {
      float f = pitch * (float) (Math.PI / 180.0);
      float g = -yaw * (float) (Math.PI / 180.0);
      float h = Mth.cos(g);
      float i = Mth.sin(g);
      float j = Mth.cos(f);
      float k = Mth.sin(f);
      return new Vec3(i * j, -k, h * j);
   }

   public static Vec3 getPlayerLookVec(Player player) {
      return getPlayerLookVec(player.getYRot(), player.getXRot());
   }

   public static HitResult getHitResult(double radius) {
      return getHitResult(CrystalPvP.mc.player, false, CrystalPvP.mc.player.getYRot(), CrystalPvP.mc.player.getXRot(), radius);
   }

   public static HitResult getHitResult(Player entity, boolean ignoreInvisibles, float yaw, float pitch, double distance) {
      if (entity != null && CrystalPvP.mc.level != null) {
         double d = distance;
         Vec3 cameraPosVec = entity.getEyePosition(RenderUtils.tickProgress());
         Vec3 rotationVec = getPlayerLookVec(yaw, pitch);
         Vec3 range = cameraPosVec.add(rotationVec.x * d, rotationVec.y * d, rotationVec.z * d);
         HitResult result = CrystalPvP.mc.level.clip(new ClipContext(cameraPosVec, range, Block.OUTLINE, Fluid.NONE, entity));
         double e = d * d;
         d = distance;
         if (result != null) {
            e = result.getLocation().distanceToSqr(cameraPosVec);
         }

         Vec3 vec3d3 = cameraPosVec.add(rotationVec.x * d, rotationVec.y * d, rotationVec.z * d);
         AABB box = entity.getBoundingBox().expandTowards(rotationVec.scale(d)).inflate(1.0, 1.0, 1.0);
         EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(
            entity, cameraPosVec, vec3d3, box, entityx -> !entityx.isSpectator() && entityx.isPickable() && (!entityx.isInvisible() || !ignoreInvisibles), e
         );
         if (entityHitResult != null) {
            Vec3 vec3d4 = entityHitResult.getLocation();
            double g = cameraPosVec.distanceToSqr(vec3d4);
            if (distance > distance && g > Math.pow(distance, 2.0) || g < e || result == null) {
               result = (HitResult)(g > Math.pow(distance, 2.0)
                  ? BlockHitResult.miss(
                     //? if >=1.21.2 {
                     vec3d4, Direction.getApproximateNearest(rotationVec.x, rotationVec.y, rotationVec.z), BlockPos.containing(vec3d4)
                     //?} else
                     /*vec3d4, Direction.getNearest(rotationVec.x, rotationVec.y, rotationVec.z), BlockPos.containing(vec3d4)*/
                  )
                  : entityHitResult);
            }
         }

         return result;
      } else {
         return null;
      }
   }

   public static void placeBlock(BlockHitResult blockHit, boolean swingHand) {
      InteractionResult result = CrystalPvP.mc.gameMode.useItemOn(CrystalPvP.mc.player, InteractionHand.MAIN_HAND, blockHit);
      if (result.consumesAction() && swingHand) {
         free.minced.compat.Compat.swing(CrystalPvP.mc.player, InteractionHand.MAIN_HAND);
      }
   }

   public static Stream<LevelChunk> getLoadedChunks() {
      int radius = Math.max(2, CrystalPvP.mc.options.getEffectiveRenderDistance()) + 3;
      int diameter = radius * 2 + 1;
      ChunkPos center = CrystalPvP.mc.player.chunkPosition();
      ChunkPos min = new ChunkPos(free.minced.compat.Compat.chunkX(center) - radius, free.minced.compat.Compat.chunkZ(center) - radius);
      ChunkPos max = new ChunkPos(free.minced.compat.Compat.chunkX(center) + radius, free.minced.compat.Compat.chunkZ(center) + radius);
      return Stream.<ChunkPos>iterate(min, pos -> {
            int x = free.minced.compat.Compat.chunkX(pos);
            int z = free.minced.compat.Compat.chunkZ(pos);
            if (++x > free.minced.compat.Compat.chunkX(max)) {
               x = free.minced.compat.Compat.chunkX(min);
               z++;
            }

            if (z > free.minced.compat.Compat.chunkZ(max)) {
               throw new IllegalStateException("Stream limit didn't work.");
            } else {
               return new ChunkPos(x, z);
            }
         })
         .limit((long)diameter * diameter)
         .filter(c -> CrystalPvP.mc.level.hasChunk(free.minced.compat.Compat.chunkX(c), free.minced.compat.Compat.chunkZ(c)))
         .map(c -> CrystalPvP.mc.level.getChunk(free.minced.compat.Compat.chunkX(c), free.minced.compat.Compat.chunkZ(c)))
         .filter(Objects::nonNull);
   }

   public static boolean isShieldFacingAway(Player player) {
      if (CrystalPvP.mc.player != null && player != null) {
         Vec3 playerPos = CrystalPvP.mc.player.position();
         Vec3 targetPos = player.position();
         Vec3 directionToPlayer = playerPos.subtract(targetPos).normalize();
         float yaw = player.getYRot();
         float pitch = player.getXRot();
         Vec3 facingDirection = new Vec3(
               -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch)),
               -Math.sin(Math.toRadians(pitch)),
               Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch))
            )
            .normalize();
         double dotProduct = facingDirection.dot(directionToPlayer);
         return dotProduct < 0.0;
      } else {
         return false;
      }
   }

   public static boolean isSword(ItemStack itemStack) {
      return itemStack.is(ItemTags.SWORDS);
   }

   public static boolean isAxe(ItemStack itemStack) {
      return itemStack.is(ItemTags.AXES);
   }

   public static boolean isWeapon(ItemStack itemStack) {
      return isSword(itemStack) || isAxe(itemStack);
   }

   public static boolean isTool(ItemStack itemStack) {
      return isWeapon(itemStack)
         || itemStack.is(ItemTags.PICKAXES)
         || itemStack.is(ItemTags.SHOVELS)
         || itemStack.is(ItemTags.HOES);
   }

   public static boolean isCrit(Player player, Entity target) {
      return player.getAttackStrengthScale(0.5F) > 0.9F
         && FallDistance.of(player) > 0.0
         && !player.onGround()
         && !player.onClimbable()
         && !player.isUnderWater()
         && !player.hasEffect(MobEffects.BLINDNESS)
         && target instanceof LivingEntity;
   }

   public static void hitEntity(Entity entity, boolean swingHand) {
      CrystalPvP.mc.gameMode.attack(CrystalPvP.mc.player, entity);
      if (swingHand) {
         free.minced.compat.Compat.swing(CrystalPvP.mc.player, InteractionHand.MAIN_HAND);
      }
   }
}
