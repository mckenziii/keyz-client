// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import net.minecraft.client.gui.screen.ingame.SurvivalInventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.slot.Slot;
//? if >=1.12 {
import net.minecraft.util.ItemAction;
//?}

/** The player's inventory screen, but clicks on it do nothing (AutoInventoryTotem opens it to move totems). */
public class FakeInvScreen extends SurvivalInventoryScreen {
   public FakeInvScreen(PlayerEntity player) {
      super(player);
   }

   //? if >=1.12 {
   @Override
   protected void method_1131(Slot slot, int slotId, int button, ItemAction actionType) {
   }
   //?} else {
   /*@Override
   protected void onMouseClick(Slot slot, int slotId, int button, int actionType) {
   }
   *///?}

   @Override
   protected void mouseClicked(int mouseX, int mouseY, int button) {
   }
}
