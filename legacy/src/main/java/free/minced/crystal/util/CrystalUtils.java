// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import free.minced.crystal.CrystalPvP;

public final class CrystalUtils {
   public static boolean canPlaceCrystalClient(BlockPos block) {
      BlockState blockState = CrystalPvP.mc.world.getBlockState(block);
      return blockState.getBlock() != Blocks.OBSIDIAN && blockState.getBlock() != Blocks.BEDROCK
         ? false
         : canPlaceCrystalClientAssumeObsidian(block);
   }

   public static boolean canPlaceCrystalClientAssumeObsidian(BlockPos block) {
      BlockPos blockPos2 = block.up();
      if (!CrystalCompat.crystalSpaceFree(blockPos2)) {
         return false;
      }

      double d = blockPos2.getX();
      double e = blockPos2.getY();
      double f = blockPos2.getZ();
      List<Entity> list = CrystalPvP.mc.world.getEntitiesIn(null, new Box(d, e, f, d + 1.0, e + 2.0, f + 1.0));
      return list.isEmpty();
   }

   public static boolean canPlaceCrystalServer(BlockPos pos) {
      BlockState blockState = CrystalPvP.mc.world.getBlockState(pos);
      if (blockState.getBlock() == Blocks.OBSIDIAN && blockState.getBlock() == Blocks.BEDROCK) {
         BlockPos blockPos = pos.up();
         if (!CrystalCompat.crystalSpaceFree(blockPos)) {
            return false;
         }

         double d = blockPos.getX();
         double e = blockPos.getY();
         double f = blockPos.getZ();
         List<Entity> list = CrystalPvP.mc.world.getEntitiesIn(null, new Box(d, e, f, d + 1.0, e + 2.0, f + 1.0));
         return list.isEmpty();
      } else {
         return false;
      }
   }
}
