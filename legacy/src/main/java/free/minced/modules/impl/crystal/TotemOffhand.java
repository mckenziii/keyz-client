// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;
//? if >=1.12 {

import free.minced.compat.Compat;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.InventoryUtils;

@ModuleDescriptor(name = "TotemOffhand", category = ModuleCategory.CRYSTAL)
public final class TotemOffhand extends CrystalModule implements TickListener {
   private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 0.0, 5.0, 0.0, 1.0);
   private final NumberSetting equipDelay = new NumberSetting("Equip Delay", 1.0, 5.0, 1.0, 1.0);
   private final BooleanSetting switchBack = new BooleanSetting("Switch Back", false);
   private int switchClock;
   private int equipClock;
   private int switchBackClock;
   private int previousSlot = -1;
   boolean sent;
   boolean active = false;

   public TotemOffhand() {
      super("Totem Offhand", "Switches to your totem slot and offhands a totem if you dont have one already", -1, Category.COMBAT);
      this.addSettings(this.switchDelay, this.equipDelay, this.switchBack);
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.reset();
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
         if (this.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING) {
            this.active = true;
         }

         if (this.active) {
            if (this.switchClock < this.switchDelay.getValueInt()) {
               this.switchClock++;
               return;
            }

            if (this.previousSlot == -1) {
               this.previousSlot = Compat.selectedSlot(this.mc.player.getInventory());
            }

            if (InventoryUtils.selectItemFromHotbar(Items.TOTEM_OF_UNDYING)) {
               if (this.equipClock < this.equipDelay.getValueInt()) {
                  this.equipClock++;
                  return;
               }

               if (!this.sent) {
                  this.mc.getNetworkHandler().getConnection().send(new PlayerActionC2SPacket(Action.SWAP_HELD_ITEMS, BlockPos.ORIGIN, Direction.DOWN));
                  this.sent = true;
                  return;
               }
            }

            if (this.switchBackClock < this.switchDelay.getValue()) {
               this.switchBackClock++;
            } else {
               if (this.switchBack.getValue()) {
                  InventoryUtils.setInvSlot(this.previousSlot);
               }

               this.reset();
            }
         }
      }
   }

   public void reset() {
      this.switchClock = 0;
      this.equipClock = 0;
      this.switchBackClock = 0;
      this.previousSlot = -1;
      this.sent = false;
      this.active = false;
   }
}
//?}
