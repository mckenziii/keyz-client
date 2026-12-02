// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.compat.Compat;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import free.minced.crystal.event.ItemUseListener;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.MathUtils;
import free.minced.crystal.util.MouseSimulation;
import org.lwjgl.glfw.GLFW;

@ModuleDescriptor(name = "AutoXP", category = ModuleCategory.CRYSTAL)
public final class AutoXP extends CrystalModule implements TickListener, ItemUseListener {
   private final NumberSetting delay = new NumberSetting("Delay", 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting chance = new NumberSetting("Chance", 0.0, 100.0, 100.0, 1.0).setDescription("Randomization");
   private final BooleanSetting clickSimulation = new BooleanSetting("Click Simulation", false).setDescription("Makes the CPS hud think you're legit");
   int clock;

   public AutoXP() {
      super("Auto XP", "Automatically throws XP bottles for you", -1, Category.MISC);
      this.addSettings(this.delay, this.chance, this.clickSimulation);
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.clock = 0;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.screen == null) {
         boolean dontThrow = this.clock != 0;
         int randomInt = MathUtils.randomInt(1, 100);
         if (this.mc.player.getMainHandItem().getItem() == Items.EXPERIENCE_BOTTLE) {
            if (GLFW.glfwGetMouseButton(Compat.window(), 1) == 1) {
               if (dontThrow) {
                  this.clock--;
               }

               if (!dontThrow && randomInt <= this.chance.getValueInt()) {
                  if (this.clickSimulation.getValue()) {
                     MouseSimulation.mouseClick(1);
                  }

                  InteractionResult result = this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
                  if (result.consumesAction()) {
                     free.minced.compat.Compat.swing(this.mc.player, InteractionHand.MAIN_HAND);
                  }

                  this.clock = this.delay.getValueInt();
               }
            }
         }
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      if (this.mc.player.getMainHandItem().getItem() == Items.EXPERIENCE_BOTTLE) {
         event.cancel();
      }
   }
}
