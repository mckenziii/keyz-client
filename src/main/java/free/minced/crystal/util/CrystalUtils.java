// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import free.minced.crystal.CrystalPvP;

public final class CrystalUtils {
   public static boolean canPlaceCrystalClient(BlockPos block) {
      BlockState blockState = CrystalPvP.mc.level.getBlockState(block);
      return !blockState.is(Blocks.OBSIDIAN) && !blockState.is(Blocks.BEDROCK)
         ? false
         : canPlaceCrystalClientAssumeObsidian(block);
   }

   public static boolean canPlaceCrystalClientAssumeObsidian(BlockPos block) {
      BlockPos blockPos2 = block.above();
      if (!CrystalPvP.mc.level.isEmptyBlock(blockPos2)) {
         return false;
      }

      double d = blockPos2.getX();
      double e = blockPos2.getY();
      double f = blockPos2.getZ();
      List<Entity> list = CrystalPvP.mc.level.getEntities(null, new AABB(d, e, f, d + 1.0, e + 2.0, f + 1.0));
      return list.isEmpty();
   }

   public static boolean canPlaceCrystalServer(BlockPos pos) {
      BlockState blockState = CrystalPvP.mc.level.getBlockState(pos);
      if (blockState.is(Blocks.OBSIDIAN) && blockState.is(Blocks.BEDROCK)) {
         BlockPos blockPos = pos.above();
         if (!CrystalPvP.mc.level.isEmptyBlock(blockPos)) {
            return false;
         }

         double d = blockPos.getX();
         double e = blockPos.getY();
         double f = blockPos.getZ();
         List<Entity> list = CrystalPvP.mc.level.getEntities(null, new AABB(d, e, f, d + 1.0, e + 2.0, f + 1.0));
         return list.isEmpty();
      } else {
         return false;
      }
   }
}
