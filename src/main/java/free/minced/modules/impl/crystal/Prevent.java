// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.crystal.event.AttackListener;
import free.minced.crystal.event.BlockBreakingListener;
import free.minced.crystal.event.ItemUseListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.util.BlockUtils;
import free.minced.crystal.util.WorldUtils;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.hit.BlockHitResult;

@ModuleDescriptor(name = "Prevent", category = ModuleCategory.CRYSTAL)
public final class Prevent extends CrystalModule implements ItemUseListener, AttackListener, BlockBreakingListener {
   private final BooleanSetting doubleGlowstone = new BooleanSetting("Double Glowstone", false)
      .setDescription("Makes it so you can't charge the anchor again if it's already charged");
   private final BooleanSetting glowstoneMisplace = new BooleanSetting("Glowstone Misplace", false)
      .setDescription("Makes it so you can only right-click with glowstone only when aiming at an anchor");
   private final BooleanSetting anchorOnAnchor = new BooleanSetting("Anchor on Anchor", false)
      .setDescription("Makes it so you can't place an anchor on/next to another anchor unless charged");
   private final BooleanSetting obiPunch = new BooleanSetting("Obi Punch", false)
      .setDescription("Makes it so you can crystal faster by not letting you left click/start breaking the obsidian");
   private final BooleanSetting echestClick = new BooleanSetting("E-chest click", false)
      .setDescription("Makes it so you can't click on e-chests with PvP items");

   public Prevent() {
      super("Prevent", "Prevents you from certain actions", -1, Category.MISC);
      this.addSettings(this.doubleGlowstone, this.glowstoneMisplace, this.anchorOnAnchor, this.obiPunch, this.echestClick);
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
      if (this.mc.crosshairTarget instanceof BlockHitResult hit
         && BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)
         && this.obiPunch.getValue()
         && this.mc.player.isHolding(Items.END_CRYSTAL)) {
         event.cancel();
      }
   }

   @Override
   public void onBlockBreaking(BlockBreakingListener.BlockBreakingEvent event) {
      if (this.mc.crosshairTarget instanceof BlockHitResult hit
         && BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)
         && this.obiPunch.getValue()
         && this.mc.player.isHolding(Items.END_CRYSTAL)) {
         event.cancel();
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      if (this.mc.crosshairTarget instanceof BlockHitResult hit) {
         if (BlockUtils.isAnchorCharged(hit.getBlockPos()) && this.doubleGlowstone.getValue() && this.mc.player.isHolding(Items.GLOWSTONE)) {
            event.cancel();
         }

         if (!BlockUtils.isBlock(hit.getBlockPos(), Blocks.RESPAWN_ANCHOR)
            && this.glowstoneMisplace.getValue()
            && this.mc.player.isHolding(Items.GLOWSTONE)) {
            event.cancel();
         }

         if (BlockUtils.isAnchorNotCharged(hit.getBlockPos()) && this.anchorOnAnchor.getValue() && this.mc.player.isHolding(Items.RESPAWN_ANCHOR)) {
            event.cancel();
         }

         if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.ENDER_CHEST)
            && this.echestClick.getValue()
            && (
               WorldUtils.isSword(this.mc.player.getMainHandStack())
                  || this.mc.player.getMainHandStack().getItem() == Items.END_CRYSTAL
                  || this.mc.player.getMainHandStack().getItem() == Items.OBSIDIAN
                  || this.mc.player.getMainHandStack().getItem() == Items.RESPAWN_ANCHOR
                  || this.mc.player.getMainHandStack().getItem() == Items.GLOWSTONE
            )) {
            event.cancel();
         }
      }
   }
}
