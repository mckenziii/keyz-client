// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import free.minced.compat.MathUtil;
import free.minced.compat.Effects;
import free.minced.compat.FallDistance;

import free.minced.compat.Compat;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.Chunk;
import free.minced.crystal.CrystalPvP;
import free.minced.Minced;

public final class WorldUtils {
   public static boolean isDeadBodyNearby() {
      return CrystalPvP.mc
         .world
         .getPlayers()
         .parallelStream()
         .filter(e -> e != CrystalPvP.mc.player)
         .filter(e -> e.squaredDistanceTo(CrystalPvP.mc.player) <= 36.0)
         .anyMatch(LivingEntity::isDead);
   }

   public static Entity findNearestEntity(PlayerEntity toPlayer, float radius, boolean seeOnly) {
      float mr = Float.MAX_VALUE;
      Entity entity = null;
      assert CrystalPvP.mc.world != null;

      for (Entity e : CrystalPvP.mc.world.getEntities()) {
         float d = e.distanceTo(toPlayer);
         if (e != toPlayer && d <= radius && CrystalPvP.mc.player.canSee(e) == seeOnly && d < mr) {
            mr = d;
            entity = e;
         }
      }

      return entity;
   }

   public static double distance(Vec3d fromVec, Vec3d toVec) {
      return Math.sqrt(
         Math.pow(toVec.x - fromVec.x, 2.0)
            + Math.pow(toVec.y - fromVec.y, 2.0)
            + Math.pow(toVec.z - fromVec.z, 2.0)
      );
   }

   public static PlayerEntity findNearestPlayer(PlayerEntity toPlayer, float range, boolean seeOnly, boolean excludeFriends) {
      float minRange = Float.MAX_VALUE;
      PlayerEntity minPlayer = null;

      for (PlayerEntity player : CrystalPvP.mc.world.getPlayers()) {
         float distance = (float)distance(toPlayer.getPos(), player.getPos());
         if ((
               !excludeFriends
                  || !Minced.getInstance().getPartnerHandler().isFriend(player)
            )
            && player != toPlayer
            && distance <= range
            && player.canSee(toPlayer) == seeOnly
            && distance < minRange) {
            minRange = distance;
            minPlayer = player;
         }
      }

      return minPlayer;
   }

   public static Vec3d getPlayerLookVec(float yaw, float pitch) {
      float f = pitch * (float) (Math.PI / 180.0);
      float g = -yaw * (float) (Math.PI / 180.0);
      float h = MathHelper.cos(g);
      float i = MathHelper.sin(g);
      float j = MathHelper.cos(f);
      float k = MathHelper.sin(f);
      return new Vec3d(i * j, -k, h * j);
   }

   public static Vec3d getPlayerLookVec(PlayerEntity player) {
      return getPlayerLookVec(player.getYaw(), player.getPitch());
   }

   /** What the crosshair would target at {@code radius} (block or entity); a MISS result when nothing is in range. */
   public static BlockHitResult getHitResult(double radius) {
      return getHitResult(CrystalPvP.mc.player, false, CrystalPvP.mc.player.getYaw(), CrystalPvP.mc.player.getPitch(), radius);
   }

   public static BlockHitResult getHitResult(PlayerEntity entity, boolean ignoreInvisibles, float yaw, float pitch, double distance) {
      if (entity != null && CrystalPvP.mc.world != null) {
         double d = distance;
         Vec3d cameraPosVec = entity.getCameraPosVec(RenderUtils.tickProgress());
         Vec3d rotationVec = getPlayerLookVec(yaw, pitch);
         Vec3d range = cameraPosVec.add(rotationVec.x * d, rotationVec.y * d, rotationVec.z * d);
         BlockHitResult result = Compat.raycastBlocks(cameraPosVec, range, false);
         double e = d * d;
         d = distance;
         if (result != null) {
            e = result.getPos().squaredDistanceTo(cameraPosVec);
         }

         Vec3d vec3d3 = cameraPosVec.add(rotationVec.x * d, rotationVec.y * d, rotationVec.z * d);
         Box box = entity.getBoundingBox().stretch(rotationVec.x * d, rotationVec.y * d, rotationVec.z * d).expand(1.0, 1.0, 1.0);
         BlockHitResult entityHitResult = Compat.raycastEntity(
            entity, cameraPosVec, vec3d3, box, entityx -> Compat.canHit(entityx) && (!entityx.isInvisible() || !ignoreInvisibles), e
         );
         if (entityHitResult != null) {
            Vec3d vec3d4 = entityHitResult.getPos();
            double g = cameraPosVec.squaredDistanceTo(vec3d4);
            if (distance > distance && g > Math.pow(distance, 2.0) || g < e || result == null) {
               result = g > Math.pow(distance, 2.0)
                  ? new BlockHitResult(
                     BlockHitResult.Type.MISS,
                     vec3d4,
                     Direction.getFacing((float)rotationVec.x, (float)rotationVec.y, (float)rotationVec.z),
                     MathUtil.ofFloored(vec3d4)
                  )
                  : entityHitResult;
            }
         }

         return result;
      } else {
         return null;
      }
   }

   public static void placeBlock(BlockHitResult blockHit, boolean swingHand) {
      if (CrystalCompat.interactBlock(blockHit) && swingHand) {
         CrystalCompat.swing();
      }
   }

   public static Stream<Chunk> getLoadedChunks() {
      int radius = Math.max(2, CrystalPvP.mc.options.getClampedViewDistance()) + 3;
      int diameter = radius * 2 + 1;
      ChunkPos center = new ChunkPos(CrystalPvP.mc.player.chunkX, CrystalPvP.mc.player.chunkZ);
      ChunkPos min = new ChunkPos(center.x - radius, center.z - radius);
      ChunkPos max = new ChunkPos(center.x + radius, center.z + radius);
      return Stream.<ChunkPos>iterate(min, pos -> {
            int x = pos.x;
            int z = pos.z;
            if (++x > max.x) {
               x = min.x;
               z++;
            }

            if (z > max.z) {
               throw new IllegalStateException("Stream limit didn't work.");
            } else {
               return new ChunkPos(x, z);
            }
         })
         .limit((long)diameter * diameter)
         .map(c -> CrystalPvP.mc.world.getChunk(c.x, c.z))
         .filter(Objects::nonNull)
         .filter(c -> !c.isEmpty());
   }

   public static boolean isShieldFacingAway(PlayerEntity player) {
      if (CrystalPvP.mc.player != null && player != null) {
         Vec3d playerPos = CrystalPvP.mc.player.getPos();
         Vec3d targetPos = player.getPos();
         Vec3d directionToPlayer = playerPos.subtract(targetPos).normalize();
         float yaw = player.getYaw();
         float pitch = player.getPitch();
         Vec3d facingDirection = new Vec3d(
               -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch)),
               -Math.sin(Math.toRadians(pitch)),
               Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch))
            )
            .normalize();
         double dotProduct = facingDirection.dotProduct(directionToPlayer);
         return dotProduct < 0.0;
      } else {
         return false;
      }
   }

   public static boolean isSword(ItemStack itemStack) {
      return !Compat.isEmpty(itemStack) && itemStack.getItem() instanceof SwordItem;
   }

   public static boolean isAxe(ItemStack itemStack) {
      return !Compat.isEmpty(itemStack) && itemStack.getItem() instanceof AxeItem;
   }

   public static boolean isWeapon(ItemStack itemStack) {
      return isSword(itemStack) || isAxe(itemStack);
   }

   public static boolean isTool(ItemStack itemStack) {
      return isWeapon(itemStack)
         || !Compat.isEmpty(itemStack)
            && (itemStack.getItem() instanceof PickaxeItem || itemStack.getItem() instanceof ShovelItem || itemStack.getItem() instanceof HoeItem);
   }

   public static boolean isCrit(PlayerEntity player, Entity target) {
      return player.getAttackCooldownProgress(0.5F) > 0.9F
         && FallDistance.of(player) > 0.0
         && !player.isOnGround()
         && !player.isClimbing()
         && !player.isSubmergedInWater()
         && !player.hasStatusEffect(Effects.BLINDNESS)
         && target instanceof LivingEntity;
   }

   public static void hitEntity(Entity entity, boolean swingHand) {
      CrystalPvP.mc.interactionManager.attackEntity(CrystalPvP.mc.player, entity);
      if (swingHand) {
         CrystalCompat.swing();
      }
   }
}
