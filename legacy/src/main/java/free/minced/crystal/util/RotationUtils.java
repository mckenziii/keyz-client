// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import free.minced.compat.MathUtil;
import free.minced.compat.Compat;
import free.minced.crystal.CrystalPvP;
import free.minced.crystal.rotation.Rotation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class RotationUtils {
   public static Vec3d getEyesPos(PlayerEntity player) {
      return player.getCameraPosVec(RenderUtils.tickProgress());
   }

   public static BlockPos getCameraBlockPos() {
      return Compat.cameraBlockPos();
   }

   public static BlockPos getEyesBlockPos() {
      return new BlockPos(
         (int)getEyesPos(CrystalPvP.mc.player).x,
         (int)getEyesPos(CrystalPvP.mc.player).y,
         (int)getEyesPos(CrystalPvP.mc.player).z
      );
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

   public static Rotation getDiff(Rotation rotation1, Rotation rotation2) {
      double yaw = Math.abs(Math.max(rotation1.yaw(), rotation2.yaw()) - Math.min(rotation1.yaw(), rotation2.yaw()));
      double pitch = Math.abs(Math.max(rotation1.pitch(), rotation2.pitch()) - Math.min(rotation1.pitch(), rotation2.pitch()));
      return new Rotation(yaw, pitch);
   }

   public static Rotation getSmoothRotation(Rotation from, Rotation to, double speed) {
      return new Rotation(
         MathUtil.lerpAngleDegrees((float)speed, (float)from.yaw(), (float)to.yaw()),
         MathUtil.lerpAngleDegrees((float)speed, (float)from.pitch(), (float)to.pitch())
      );
   }

   public static double getTotalDiff(Rotation rotation1, Rotation rotation2) {
      Rotation diff = getDiff(rotation1, rotation2);
      return diff.yaw() + diff.pitch();
   }

   public static Vec3d getClientLookVec() {
      return getPlayerLookVec(CrystalPvP.mc.player);
   }

   public static Rotation getDirection(Entity entity, Vec3d vec) {
      double dx = vec.x - entity.getX();
      double dy = vec.y - entity.getY();
      double dz = vec.z - entity.getZ();
      double dist = MathHelper.sqrt((float)(dx * dx + dz * dz));
      return new Rotation(MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx)) - 90.0), -MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(dy, dist))));
   }

   public static double getAngleToRotation(Rotation rotation) {
      double currentYaw = MathHelper.wrapDegrees(CrystalPvP.mc.player.getYaw());
      double currentPitch = MathHelper.wrapDegrees(CrystalPvP.mc.player.getPitch());
      double diffYaw = MathHelper.wrapDegrees(currentYaw - rotation.yaw());
      double diffPitch = MathHelper.wrapDegrees(currentPitch - rotation.pitch());
      return Math.sqrt(diffYaw * diffYaw + diffPitch * diffPitch);
   }
}
