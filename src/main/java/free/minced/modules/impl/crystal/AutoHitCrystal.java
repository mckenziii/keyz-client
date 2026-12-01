// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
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
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import org.lwjgl.glfw.GLFW;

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
            if (this.mc.crosshairTarget instanceof BlockHitResult hitResult
               && this.mc.crosshairTarget.getType() == Type.BLOCK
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

            if (this.mc.crosshairTarget instanceof BlockHitResult hitResult
               && !this.active
               && this.swordSwap.getValue()
               && this.mc.crosshairTarget.getType() == Type.BLOCK) {
               Block block = this.mc.world.getBlockState(hitResult.getBlockPos()).getBlock();
               this.crystalling = block == Blocks.OBSIDIAN || block == Blocks.BEDROCK;
            }

            this.active = true;
            if (!this.crystalling && this.mc.crosshairTarget instanceof BlockHitResult hit) {
               if (hit.getType() == Type.MISS) {
                  return;
               }

               if (!BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)) {
                  if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.RESPAWN_ANCHOR) && BlockUtils.isAnchorCharged(hit.getBlockPos())) {
                     return;
                  }

                  this.mc.options.useKey.setPressed(false);
                  if (!this.mc.player.isHolding(Items.OBSIDIAN)) {
                     if (this.switchClock > 0) {
                        this.switchClock--;
                        return;
                     }

                     if (randomNum <= this.switchChance.getValueInt()) {
                        this.switchClock = this.switchDelay.getValueInt();
                        InventoryUtils.selectItemFromHotbar(Items.OBSIDIAN);
                     }
                  }

                  if (this.mc.player.isHolding(Items.OBSIDIAN)) {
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
      if ((mainHandStack.isOf(Items.END_CRYSTAL) || mainHandStack.isOf(Items.OBSIDIAN))
         && GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 1) != 1) {
         event.cancel();
      }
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
      if (this.mc.player.getMainHandStack().isOf(Items.END_CRYSTAL) && GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 0) != 1) {
         event.cancel();
      }
   }
}
