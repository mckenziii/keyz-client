// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.compat.Compat;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.util.BlockUtils;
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
      if (this.mc.screen == null) {
         assert this.mc.player != null;
         if (this.mc.player.getMainHandItem().is(Items.RESPAWN_ANCHOR)) {
            assert this.mc.level != null;
            if (this.mc.hitResult instanceof BlockHitResult h
               && BlockUtils.isAnchorCharged(h.getBlockPos())
               && GLFW.glfwGetMouseButton(Compat.window(), 1) == 1) {
               if (h.getBlockPos().equals(this.pos)) {
                  if (this.count >= 1) {
                     return;
                  }
               } else {
                  this.pos = h.getBlockPos();
                  this.count = 0;
               }

               this.mc.getConnection().getConnection().send(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, h, 0));
               this.count++;
            }
         }
      }
   }
}
