// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//? if >=1.21.9
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

public class FakeInvScreen extends InventoryScreen {
   public FakeInvScreen(Player player) {
      super(player);
   }

   protected void slotClicked(Slot slot, int slotId, int button, ClickType actionType) {
   }

   //? if >=1.21.9 {
   public boolean mouseClicked(MouseButtonEvent click, boolean doubleClick) {
      return false;
   }
   //?} else {
   /*public boolean mouseClicked(double mouseX, double mouseY, int button) {
      return false;
   }
   *///?}
}
