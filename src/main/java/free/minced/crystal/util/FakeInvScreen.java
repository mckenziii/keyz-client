// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import net.minecraft.client.gui.Click;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;

public class FakeInvScreen extends InventoryScreen {
   public FakeInvScreen(PlayerEntity player) {
      super(player);
   }

   protected void onMouseClick(Slot slot, int slotId, int button, SlotActionType actionType) {
   }

   public boolean mouseClicked(Click click, boolean doubleClick) {
      return false;
   }
}
