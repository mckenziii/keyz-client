// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.ModeSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.FakeInvScreen;
import free.minced.crystal.util.InventoryUtils;
import free.minced.crystal.util.TimerUtils;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;

@ModuleDescriptor(name = "AutoInventoryTotem", category = ModuleCategory.CRYSTAL)
public final class AutoInventoryTotem extends CrystalModule implements TickListener {
   private final ModeSetting<AutoInventoryTotem.Mode> mode = new ModeSetting<>("Mode", AutoInventoryTotem.Mode.Blatant, AutoInventoryTotem.Mode.class)
      .setDescription("Whether to randomize the toteming pattern or no");
   private final NumberSetting delay = new NumberSetting("Delay", 0.0, 20.0, 0.0, 1.0);
   private final BooleanSetting hotbar = new BooleanSetting("Hotbar", true)
      .setDescription("Puts a totem in your hotbar as well, if enabled (Setting below will work if this is enabled)");
   private final NumberSetting totemSlot = new NumberSetting("Totem Slot", 1.0, 9.0, 1.0, 1.0).setDescription("Your preferred totem slot");
   private final BooleanSetting autoSwitch = new BooleanSetting("Auto Switch", false).setDescription("Switches to totem slot when going inside the inventory");
   private final BooleanSetting forceTotem = new BooleanSetting("Force Totem", false)
      .setDescription("Puts the totem in the slot, regardless if its space is taken up by something else");
   private final BooleanSetting autoOpen = new BooleanSetting("Auto Open", false).setDescription("Automatically opens and closes the inventory for you");
   private final NumberSetting stayOpenFor = new NumberSetting("Stay Open For", 0.0, 20.0, 0.0, 1.0);
   int clock = -1;
   int closeClock = -1;
   TimerUtils openTimer = new TimerUtils();
   TimerUtils closeTimer = new TimerUtils();

   public AutoInventoryTotem() {
      super("Auto Inventory Totem", "Automatically equips a totem in your offhand and main hand if empty", -1, Category.COMBAT);
      this.addSettings(this.mode, this.delay, this.hotbar, this.totemSlot, this.autoSwitch, this.forceTotem, this.autoOpen, this.stayOpenFor);
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.clock = -1;
      this.closeClock = -1;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.shouldOpenScreen() && this.autoOpen.getValue()) {
         this.mc.setScreen(new FakeInvScreen(this.mc.player));
      }

      if (!(this.mc.currentScreen instanceof InventoryScreen) && !(this.mc.currentScreen instanceof FakeInvScreen)) {
         this.clock = -1;
         this.closeClock = -1;
      } else {
         if (this.clock == -1) {
            this.clock = this.delay.getValueInt();
         }

         if (this.closeClock == -1) {
            this.closeClock = this.stayOpenFor.getValueInt();
         }

         if (this.clock > 0) {
            this.clock--;
         }

         PlayerInventory inventory = this.mc.player.getInventory();
         if (this.autoSwitch.getValue()) {
            inventory.setSelectedSlot(this.totemSlot.getValueInt() - 1);
         }

         if (this.clock <= 0) {
            if (this.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING) {
               int slot = this.mode.isMode(AutoInventoryTotem.Mode.Blatant) ? InventoryUtils.findTotemSlot() : InventoryUtils.findRandomTotemSlot();
               if (slot != -1) {
                  this.mc
                     .interactionManager
                     .clickSlot(((PlayerScreenHandler)((InventoryScreen)this.mc.currentScreen).getScreenHandler()).syncId, slot, 40, SlotActionType.SWAP, this.mc.player);
                  return;
               }
            }

            if (this.hotbar.getValue()) {
               ItemStack mainHand = this.mc.player.getMainHandStack();
               if (mainHand.isEmpty() || this.forceTotem.getValue() && mainHand.getItem() != Items.TOTEM_OF_UNDYING) {
                  int slot = this.mode.isMode(AutoInventoryTotem.Mode.Blatant) ? InventoryUtils.findTotemSlot() : InventoryUtils.findRandomTotemSlot();
                  if (slot != -1) {
                     this.mc
                        .interactionManager
                        .clickSlot(
                           ((PlayerScreenHandler)((InventoryScreen)this.mc.currentScreen).getScreenHandler()).syncId,
                           slot,
                           inventory.getSelectedSlot(),
                           SlotActionType.SWAP,
                           this.mc.player
                        );
                     return;
                  }
               }
            }

            if (this.shouldCloseScreen() && this.autoOpen.getValue()) {
               if (this.closeClock != 0) {
                  this.closeClock--;
                  return;
               }

               this.mc.currentScreen.close();
               this.closeClock = this.stayOpenFor.getValueInt();
            }
         }
      }
   }

   public boolean shouldCloseScreen() {
      return this.hotbar.getValue()
         ? this.mc.player.getInventory().getStack(this.totemSlot.getValueInt() - 1).getItem() == Items.TOTEM_OF_UNDYING
            && this.mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING
            && this.mc.currentScreen instanceof FakeInvScreen
         : this.mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING && this.mc.currentScreen instanceof FakeInvScreen;
   }

   public boolean shouldOpenScreen() {
      return this.hotbar.getValue()
         ? (
               this.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING
                  || this.mc.player.getInventory().getStack(this.totemSlot.getValueInt() - 1).getItem() != Items.TOTEM_OF_UNDYING
            )
            && !(this.mc.currentScreen instanceof FakeInvScreen)
            && InventoryUtils.countItemExceptHotbar(item -> item == Items.TOTEM_OF_UNDYING) != 0
         : this.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING
            && !(this.mc.currentScreen instanceof FakeInvScreen)
            && InventoryUtils.countItemExceptHotbar(item -> item == Items.TOTEM_OF_UNDYING) != 0;
   }

   public enum Mode {
      Blatant,
      Random;
   }
}
