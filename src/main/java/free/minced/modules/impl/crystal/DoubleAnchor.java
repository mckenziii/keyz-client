// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.util.BlockUtils;
import net.minecraft.util.Hand;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.hit.BlockHitResult;
import org.lwjgl.glfw.GLFW;

@ModuleDescriptor(name = "DoubleAnchor", category = ModuleCategory.CRYSTAL)
public final class DoubleAnchor extends CrystalModule implements TickListener {
   private BlockPos pos;
   private int count;

   public DoubleAnchor() {
      super("Double Anchor", "Helps you do the air place/double anchor", -1, Category.COMBAT);
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.pos = null;
      this.count = 0;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.currentScreen == null) {
         assert this.mc.player != null;
         if (this.mc.player.getMainHandStack().isOf(Items.RESPAWN_ANCHOR)) {
            assert this.mc.world != null;
            if (this.mc.crosshairTarget instanceof BlockHitResult h
               && BlockUtils.isAnchorCharged(h.getBlockPos())
               && GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 1) == 1) {
               if (h.getBlockPos().equals(this.pos)) {
                  if (this.count >= 1) {
                     return;
                  }
               } else {
                  this.pos = h.getBlockPos();
                  this.count = 0;
               }

               this.mc.getNetworkHandler().getConnection().send(new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, h, 0));
               this.count++;
            }
         }
      }
   }
}
