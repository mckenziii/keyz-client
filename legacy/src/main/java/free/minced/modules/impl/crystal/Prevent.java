// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.compat.Compat;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import free.minced.crystal.event.AttackListener;
import free.minced.crystal.event.BlockBreakingListener;
import free.minced.crystal.event.ItemUseListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.util.BlockUtils;
import free.minced.crystal.util.WorldUtils;
//? if >=1.12 {
import net.minecraft.item.Items;
//?}

/**
 * Respect's Prevent without its respawn anchor settings (Double Glowstone, Glowstone Misplace, Anchor on Anchor):
 * anchors don't exist before 1.16. Obi Punch needs end crystals in hand, so 1.8 (no placeable crystals) only has
 * E-chest click.
 */
@ModuleDescriptor(name = "Prevent", category = ModuleCategory.CRYSTAL)
public final class Prevent extends CrystalModule implements ItemUseListener, AttackListener, BlockBreakingListener {
   //? if >=1.12 {
   private final BooleanSetting obiPunch = new BooleanSetting("Obi Punch", false)
      .setDescription("Makes it so you can crystal faster by not letting you left click/start breaking the obsidian");
   //?}
   private final BooleanSetting echestClick = new BooleanSetting("E-chest click", false)
      .setDescription("Makes it so you can't click on e-chests with PvP items");

   public Prevent() {
      super("Prevent", "Prevents you from certain actions", -1, Category.MISC);
      //? if >=1.12 {
      this.addSettings(this.obiPunch, this.echestClick);
      //?} else
      /*this.addSettings(this.echestClick);*/
   }

   @Override
   public void onEnable() {
      this.eventManager.add(BlockBreakingListener.class, this);
      this.eventManager.add(AttackListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(BlockBreakingListener.class, this);
      this.eventManager.remove(AttackListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      super.onDisable();
   }

   @Override
   public void onAttack(AttackListener.AttackEvent event) {
      if (this.obiPunching()) {
         event.cancel();
      }
   }

   @Override
   public void onBlockBreaking(BlockBreakingListener.BlockBreakingEvent event) {
      if (this.obiPunching()) {
         event.cancel();
      }
   }

   /** Left-clicking obsidian with a crystal in hand (Obi Punch blocks that so the crystal can go down faster). */
   private boolean obiPunching() {
      //? if >=1.12 {
      BlockHitResult hit = this.aimedBlock();
      return hit != null
         && BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)
         && this.obiPunch.getValue()
         && this.mc.player.isHolding(Items.END_CRYSTAL);
      //?} else
      /*return false;*/
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      BlockHitResult hit = this.aimedBlock();
      if (hit != null) {
         ItemStack held = Compat.mainHand(this.mc.player);
         Item item = Compat.isEmpty(held) ? null : held.getItem();
         if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.ENDERCHEST)
            && this.echestClick.getValue()
            && item != null
            && (
               WorldUtils.isSword(held)
                  || isCrystal(item)
                  || item == Item.fromBlock(Blocks.OBSIDIAN)
                  || item == Item.fromBlock(Blocks.GLOWSTONE)
            )) {
            event.cancel();
         }
      }
   }

   private static boolean isCrystal(Item item) {
      //? if >=1.12 {
      return item == Items.END_CRYSTAL;
      //?} else
      /*return false;*/
   }

   /** The block under the crosshair (modern Minecraft's block or miss hit result; old misses have a position too). */
   private BlockHitResult aimedBlock() {
      BlockHitResult hit = this.mc.result;
      return hit != null && hit.getType() != BlockHitResult.Type.ENTITY && hit.getBlockPos() != null ? hit : null;
   }
}
