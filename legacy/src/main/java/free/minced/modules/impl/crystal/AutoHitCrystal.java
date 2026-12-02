// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;
//? if >=1.12 {

import free.minced.compat.Compat;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.BlockHitResult.Type;
import free.minced.crystal.CrystalPvP;
import free.minced.crystal.event.AttackListener;
import free.minced.crystal.event.ItemUseListener;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.KeybindSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.BlockUtils;
import free.minced.crystal.util.InventoryUtils;
import free.minced.crystal.util.KeyUtils;
import free.minced.crystal.util.MathUtils;
import free.minced.crystal.util.MouseSimulation;
import free.minced.crystal.util.WorldUtils;
import free.minced.compat.GLFW;

@ModuleDescriptor(name = "AutoHitCrystal", category = ModuleCategory.CRYSTAL)
public final class AutoHitCrystal extends CrystalModule implements TickListener, ItemUseListener, AttackListener {
   private final KeybindSetting activateKey = new KeybindSetting("Activate Key", 1, false).setDescription("Key that does hit crystalling");
   private final BooleanSetting checkPlace = new BooleanSetting("Check Place", false).setDescription("Checks if you can place the obsidian on that block");
   private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting switchChance = new NumberSetting("Switch Chance", 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting placeDelay = new NumberSetting("Place Delay", 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting placeChance = new NumberSetting("Place Chance", 0.0, 100.0, 100.0, 1.0).setDescription("Randomization");
   private final BooleanSetting workWithTotem = new BooleanSetting("Work With Totem", false);
   private final BooleanSetting workWithCrystal = new BooleanSetting("Work With Crystal", false);
   private final BooleanSetting clickSimulation = new BooleanSetting("Click Simulation", false).setDescription("Makes the CPS hud think you're legit");
   private final BooleanSetting swordSwap = new BooleanSetting("Sword Swap", true);
   private int placeClock = 0;
   private int switchClock = 0;
   private boolean active;
   private boolean crystalling;
   private boolean crystalSelected;

   public AutoHitCrystal() {
      super("Auto Hit Crystal", "Automatically hit-crystals for you", -1, Category.COMBAT);
      this.addSettings(
         this.activateKey,
         this.checkPlace,
         this.switchDelay,
         this.switchChance,
         this.placeDelay,
         this.placeChance,
         this.workWithTotem,
         this.workWithCrystal,
         this.clickSimulation,
         this.swordSwap
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.eventManager.add(AttackListener.class, this);
      this.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      this.eventManager.remove(AttackListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      int randomNum = MathUtils.randomInt(1, 100);
      if (this.mc.currentScreen == null) {
         if (KeyUtils.isKeyPressed(this.activateKey.getKey())) {
            BlockHitResult hitResult = this.mc.result;
            if (hitResult != null
               && hitResult.getType() == Type.BLOCK
               && !this.active
               && !BlockUtils.canPlaceBlockClient(hitResult.getBlockPos())
               && this.checkPlace.getValue()) {
               return;
            }

            ItemStack mainHandStack = this.mc.player.getMainHandStack();
            if (!WorldUtils.isSword(mainHandStack)
               && (!this.workWithTotem.getValue() || !mainHandStack.isOf(Items.TOTEM_OF_UNDYING))
               && (!this.workWithCrystal.getValue() || !mainHandStack.isOf(Items.END_CRYSTAL))
               && !this.active) {
               return;
            }

            if (hitResult != null
               && !this.active
               && this.swordSwap.getValue()
               && hitResult.getType() == Type.BLOCK) {
               Block block = this.mc.world.getBlockState(hitResult.getBlockPos()).getBlock();
               this.crystalling = block == Blocks.OBSIDIAN || block == Blocks.BEDROCK;
            }

            this.active = true;
            BlockHitResult hit = this.mc.result;
            if (!this.crystalling && hit != null && hit.getType() != Type.ENTITY) {
               if (hit.getType() == Type.MISS) {
                  return;
               }

               if (!BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)) {
                  // (the "aiming at a charged respawn anchor" check is gone: no anchors before 1.16)
                  this.mc.options.useKey.setPressed(false);
                  if (!this.mc.player.isHolding(obsidian())) {
                     if (this.switchClock > 0) {
                        this.switchClock--;
                        return;
                     }

                     if (randomNum <= this.switchChance.getValueInt()) {
                        this.switchClock = this.switchDelay.getValueInt();
                        InventoryUtils.selectItemFromHotbar(obsidian());
                     }
                  }

                  if (this.mc.player.isHolding(obsidian())) {
                     if (this.placeClock > 0) {
                        this.placeClock--;
                        return;
                     }

                     if (this.clickSimulation.getValue()) {
                        MouseSimulation.mouseClick(1);
                     }

                     randomNum = MathUtils.randomInt(1, 100);
                     if (randomNum <= this.placeChance.getValueInt()) {
                        WorldUtils.placeBlock(hit, true);
                        this.placeClock = this.placeDelay.getValueInt();
                        this.crystalling = true;
                     }
                  }
               }
            }

            if (this.crystalling) {
               if (!this.mc.player.isHolding(Items.END_CRYSTAL) && !this.crystalSelected) {
                  if (this.switchClock > 0) {
                     this.switchClock--;
                     return;
                  }

                  randomNum = MathUtils.randomInt(1, 100);
                  if (randomNum <= this.switchChance.getValueInt()) {
                     this.crystalSelected = InventoryUtils.selectItemFromHotbar(Items.END_CRYSTAL);
                     this.switchClock = this.switchDelay.getValueInt();
                  }
               }

               if (this.mc.player.isHolding(Items.END_CRYSTAL)) {
                  AutoCrystal autoCrystal = CrystalPvP.module(AutoCrystal.class);
                  if (!autoCrystal.isEnabled()) {
                     autoCrystal.onTick();
                  }
               }
            }
         } else {
            this.reset();
         }
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      ItemStack mainHandStack = this.mc.player.getMainHandStack();
      if ((mainHandStack.isOf(Items.END_CRYSTAL) || mainHandStack.isOf(obsidian()))
         && GLFW.glfwGetMouseButton(Compat.window(), 1) != 1) {
         event.cancel();
      }
   }

   /** Obsidian as an item (1.12 has no Items.OBSIDIAN; block items come from their block). */
   private static Item obsidian() {
      return Item.fromBlock(Blocks.OBSIDIAN);
   }

   public void reset() {
      this.placeClock = this.placeDelay.getValueInt();
      this.switchClock = this.switchDelay.getValueInt();
      this.active = false;
      this.crystalling = false;
      this.crystalSelected = false;
   }

   @Override
   public void onAttack(AttackListener.AttackEvent event) {
      if (this.mc.player.getMainHandStack().isOf(Items.END_CRYSTAL) && GLFW.glfwGetMouseButton(Compat.window(), 0) != 1) {
         event.cancel();
      }
   }
}
//?}
