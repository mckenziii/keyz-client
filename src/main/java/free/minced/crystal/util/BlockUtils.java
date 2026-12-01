// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import java.util.List;
import java.util.stream.Stream;
import free.minced.crystal.CrystalPvP;
import free.minced.crystal.rotation.Rotation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.block.RespawnAnchorBlock;

public final class BlockUtils {
   public static boolean isBlock(BlockPos pos, Block block) {
      return CrystalPvP.mc.world.getBlockState(pos).getBlock() == block;
   }

   public static void rotateToBlock(BlockPos pos) {
      assert CrystalPvP.mc.player != null;
      Rotation rotation = RotationUtils.getDirection(CrystalPvP.mc.player, pos.toCenterPos());
      CrystalPvP.mc.player.setPitch((float)rotation.pitch());
      CrystalPvP.mc.player.setYaw((float)rotation.yaw());
   }

   public static boolean isAnchorCharged(BlockPos pos) {
      return isBlock(pos, Blocks.RESPAWN_ANCHOR) ? (Integer)CrystalPvP.mc.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES) != 0 : false;
   }

   public static boolean isAnchorNotCharged(BlockPos pos) {
      return isBlock(pos, Blocks.RESPAWN_ANCHOR) ? (Integer)CrystalPvP.mc.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES) == 0 : false;
   }

   public static boolean canPlaceBlockClient(BlockPos block) {
      BlockPos up = block.up();
      if (!CrystalPvP.mc.world.isAir(up)) {
         return false;
      }

      double x = up.getX();
      double y = up.getY();
      double z = up.getZ();
      List<Entity> list = CrystalPvP.mc.world.getOtherEntities(null, new Box(x, y, z, x + 1.0, y + 1.0, z + 1.0));
      list.removeIf(entity -> entity instanceof ItemEntity);
      return list.isEmpty();
   }

   public static Stream<BlockPos> getAllInBoxStream(BlockPos from, BlockPos to) {
      BlockPos min = new BlockPos(
         Math.min(from.getX(), to.getX()), Math.min(from.getY(), to.getY()), Math.min(from.getZ(), to.getZ())
      );
      BlockPos max = new BlockPos(
         Math.max(from.getX(), to.getX()), Math.max(from.getY(), to.getY()), Math.max(from.getZ(), to.getZ())
      );
      Stream<BlockPos> stream = Stream.iterate(min, pos -> {
         int x = pos.getX();
         int y = pos.getY();
         int z = pos.getZ();
         if (++x > max.getX()) {
            x = min.getX();
            y++;
         }

         if (y > max.getY()) {
            y = min.getY();
            z++;
         }

         if (z > max.getZ()) {
            throw new IllegalStateException("Stream limit didn't work.");
         } else {
            return new BlockPos(x, y, z);
         }
      });
      int limit = (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
      return stream.limit(limit);
   }
}
