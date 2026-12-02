// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;
//? if >=1.12 {

import free.minced.compat.Compat;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.client.gui.screen.ingame.SurvivalInventoryScreen;
import net.minecraft.item.Items;
import net.minecraft.inventory.slot.Slot;
import free.minced.compat.SlotActionType;
import free.minced.crystal.event.TickListener;
import free.minced.mixin.accesors.IHandledScreen;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.InventoryUtils;

@ModuleDescriptor(name = "HoverTotem", category = ModuleCategory.CRYSTAL)
public final class HoverTotem extends CrystalModule implements TickListener {
   private final NumberSetting delay = new NumberSetting("Delay", 0.0, 20.0, 0.0, 1.0);
   private final BooleanSetting hotbar = new BooleanSetting("Hotbar", true)
      .setDescription("Puts a totem in your hotbar as well, if enabled (Setting below will work if this is enabled)");
   private final NumberSetting slot = new NumberSetting("Totem Slot", 1.0, 9.0, 1.0, 1.0).setDescription("Your preferred totem slot");
   private final BooleanSetting autoSwitch = new BooleanSetting("Auto Switch", false).setDescription("Switches to totem slot when going inside the inventory");
   private int clock;

   public HoverTotem() {
      super("Hover Totem", "Equips a totem in your totem and offhand slots if a totem is hovered", -1, Category.COMBAT);
      this.addSettings(this.delay, this.hotbar, this.slot, this.autoSwitch);
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.clock = 0;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.currentScreen instanceof SurvivalInventoryScreen) {
         SurvivalInventoryScreen inv = (SurvivalInventoryScreen)this.mc.currentScreen;
         Slot hoveredSlot = ((IHandledScreen)inv).getFocusedSlot();
         if (this.autoSwitch.getValue()) {
            Compat.setSelectedSlot(this.mc.player.getInventory(), this.slot.getValueInt() - 1);
         }

         if (hoveredSlot != null) {
            // main inventory (screen slots 9-35) and hotbar (36-44) only, not crafting, armor or the offhand
            if (hoveredSlot.inventory != this.mc.player.getInventory() || hoveredSlot.id < 9 || hoveredSlot.id > 44) {
               return;
            }

            int slot = hoveredSlot.id;
            int syncId = inv.screenHandler.syncId;
            int totem = this.slot.getValueInt() - 1;
            if (hoveredSlot.getStack().getItem() == Items.TOTEM_OF_UNDYING) {
               if (this.hotbar.getValue() && this.mc.player.getInventory().getStack(totem).getItem() != Items.TOTEM_OF_UNDYING) {
                  if (this.clock > 0) {
                     this.clock--;
                     return;
                  }

                  this.mc.interactionManager.clickSlot(syncId, slot, totem, SlotActionType.SWAP, this.mc.player);
                  this.clock = this.delay.getValueInt();
               } else if (!this.mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
                  if (this.clock > 0) {
                     this.clock--;
                     return;
                  }

                  InventoryUtils.moveToOffhand(syncId, slot);
                  this.clock = this.delay.getValueInt();
               }
            }
         }
      } else {
         this.clock = this.delay.getValueInt();
      }
   }
}
//?}
