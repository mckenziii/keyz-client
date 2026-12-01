// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import free.minced.crystal.CrystalPvP;
import free.minced.crystal.event.HudListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.BlockUtils;
import free.minced.crystal.util.CrystalUtils;
import free.minced.crystal.util.DamageUtils;
import free.minced.crystal.util.InventoryUtils;
import free.minced.crystal.util.RotationUtils;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@ModuleDescriptor(name = "AutoDoubleHand", category = ModuleCategory.CRYSTAL)
public final class AutoDoubleHand extends CrystalModule implements HudListener {
   private final BooleanSetting stopOnCrystal = new BooleanSetting("Stop On Crystal", false).setDescription("Stops while Auto Crystal is running");
   private final BooleanSetting checkShield = new BooleanSetting("Check Shield", false).setDescription("Checks if you're blocking with a shield");
   private final BooleanSetting onPop = new BooleanSetting("On Pop", false).setDescription("Switches to a totem if you pop");
   private final BooleanSetting onHealth = new BooleanSetting("On Health", false).setDescription("Switches to totem if low on health");
   private final BooleanSetting predict = new BooleanSetting("Predict Damage", true);
   private final NumberSetting health = new NumberSetting("Health", 1.0, 20.0, 2.0, 1.0).setDescription("Health to trigger at");
   private final BooleanSetting onGround = new BooleanSetting("On Ground", true).setDescription("Whether crystal damage is checked on ground or not");
   private final BooleanSetting checkPlayers = new BooleanSetting("Check Players", true).setDescription("Checks for nearby players");
   private final NumberSetting distance = new NumberSetting("Distance", 1.0, 10.0, 5.0, 0.1).setDescription("Player distance");
   private final BooleanSetting predictCrystals = new BooleanSetting("Predict Crystals", false);
   private final BooleanSetting checkAim = new BooleanSetting("Check Aim", false).setDescription("Checks if the opponent is aiming at obsidian");
   private final BooleanSetting checkItems = new BooleanSetting("Check Items", false).setDescription("Checks if the opponent is holding crystals");
   private final NumberSetting activatesAbove = new NumberSetting("Activates Above", 0.0, 4.0, 0.2, 0.1).setDescription("Height to trigger at");
   private boolean belowHealth;
   private boolean offhandHasNoTotem;

   public AutoDoubleHand() {
      super("Auto Double Hand", "Automatically switches to your totem when you're about to pop", -1, Category.COMBAT);
      this.addSettings(
         this.stopOnCrystal,
         this.checkShield,
         this.onPop,
         this.onHealth,
         this.predict,
         this.health,
         this.onGround,
         this.checkPlayers,
         this.distance,
         this.predictCrystals,
         this.checkAim,
         this.checkItems,
         this.activatesAbove
      );
      this.belowHealth = false;
      this.offhandHasNoTotem = false;
   }

   @Override
   public void onEnable() {
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      if (this.mc.player != null) {
         if (!CrystalPvP.module(AutoCrystal.class).crystalling || !this.stopOnCrystal.getValue()) {
            double squaredDistance = this.distance.getValue() * this.distance.getValue();
            PlayerInventory inventory = this.mc.player.getInventory();
            if (!this.checkShield.getValue() || !this.mc.player.isBlocking()) {
               if (this.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING && this.onPop.getValue() && !this.offhandHasNoTotem) {
                  this.offhandHasNoTotem = true;
                  InventoryUtils.selectItemFromHotbar(Items.TOTEM_OF_UNDYING);
               }

               if (this.mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) {
                  this.offhandHasNoTotem = false;
               }

               if (this.mc.player.getHealth() <= this.health.getValue() && this.onHealth.getValue() && !this.belowHealth) {
                  this.belowHealth = true;
                  InventoryUtils.selectItemFromHotbar(Items.TOTEM_OF_UNDYING);
               }

               if (this.mc.player.getHealth() > this.health.getValue()) {
                  this.belowHealth = false;
               }

               if (this.predict.getValue()) {
                  if (!(this.mc.player.getHealth() > 19.0F)) {
                     if (this.onGround.getValue() || !this.mc.player.isOnGround()) {
                        if (!this.checkPlayers.getValue()
                           || !this.mc
                              .world
                              .getPlayers()
                              .parallelStream()
                              .filter(e -> e != this.mc.player)
                              .noneMatch(p -> this.mc.player.squaredDistanceTo(p) <= squaredDistance)) {
                           double above = this.activatesAbove.getValue();
                           int floor = (int)Math.floor(above);

                           for (int i = 1; i <= floor; i++) {
                              if (!this.mc.world.getBlockState(this.mc.player.getBlockPos().add(0, -i, 0)).isAir()) {
                                 return;
                              }
                           }

                           Vec3d playerPos = this.mc.player.getEntityPos();
                           BlockPos playerBlockPos = new BlockPos(
                              (int)playerPos.x, (int)playerPos.y - (int)above, (int)playerPos.z
                           );
                           if (this.mc.world.getBlockState(new BlockPos(playerBlockPos)).isAir()) {
                              List<EndCrystalEntity> crystals = this.nearbyCrystals();
                              ArrayList<Vec3d> pos = new ArrayList<>();
                              crystals.forEach(e -> pos.add(e.getEntityPos()));
                              if (this.predictCrystals.getValue()) {
                                 Stream<BlockPos> s = BlockUtils.getAllInBoxStream(
                                       this.mc.player.getBlockPos().add(-6, -8, -6), this.mc.player.getBlockPos().add(6, 2, 6)
                                    )
                                    .filter(
                                       e -> this.mc.world.getBlockState(e).getBlock() == Blocks.OBSIDIAN
                                          || this.mc.world.getBlockState(e).getBlock() == Blocks.BEDROCK
                                    )
                                    .filter(CrystalUtils::canPlaceCrystalClient);
                                 if (this.checkAim.getValue()) {
                                    if (this.checkItems.getValue()) {
                                       s = s.filter(this::arePeopleAimingAtBlockAndHoldingCrystals);
                                    } else {
                                       s = s.filter(this::arePeopleAimingAtBlock);
                                    }
                                 }

                                 s.forEachOrdered(e -> pos.add(Vec3d.ofBottomCenter(e).add(0.0, 1.0, 0.0)));
                              }

                              for (Vec3d crys : pos) {
                                 double damage = DamageUtils.crystalDamage(this.mc.player, crys);
                                 if (damage >= this.mc.player.getHealth() + this.mc.player.getAbsorptionAmount()) {
                                    InventoryUtils.selectItemFromHotbar(Items.TOTEM_OF_UNDYING);
                                    break;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private List<EndCrystalEntity> nearbyCrystals() {
      Vec3d pos = this.mc.player.getEntityPos();
      return this.mc.world.getEntitiesByClass(EndCrystalEntity.class, new Box(pos.add(-6.0, -6.0, -6.0), pos.add(6.0, 6.0, 6.0)), e -> true);
   }

   private boolean arePeopleAimingAtBlock(BlockPos block) {
      Vec3d[] eyesPos = new Vec3d[1];
      BlockHitResult[] hitResult = new BlockHitResult[1];
      return this.mc
         .world
         .getPlayers()
         .parallelStream()
         .filter(e -> e != this.mc.player)
         .anyMatch(
            e -> {
               eyesPos[0] = RotationUtils.getEyesPos(e);
               hitResult[0] = this.mc
                  .world
                  .raycast(
                     new RaycastContext(
                        eyesPos[0], eyesPos[0].add(RotationUtils.getPlayerLookVec(e).multiply(4.5)), ShapeType.COLLIDER, FluidHandling.NONE, e
                     )
                  );
               return hitResult[0] != null && hitResult[0].getBlockPos().equals(block);
            }
         );
   }

   private boolean arePeopleAimingAtBlockAndHoldingCrystals(BlockPos block) {
      Vec3d[] eyesPos = new Vec3d[1];
      BlockHitResult[] hitResult = new BlockHitResult[1];
      return this.mc
         .world
         .getPlayers()
         .parallelStream()
         .filter(e -> e != this.mc.player)
         .filter(e -> e.isHolding(Items.END_CRYSTAL))
         .anyMatch(
            e -> {
               eyesPos[0] = RotationUtils.getEyesPos(e);
               hitResult[0] = this.mc
                  .world
                  .raycast(
                     new RaycastContext(
                        eyesPos[0], eyesPos[0].add(RotationUtils.getPlayerLookVec(e).multiply(4.5)), ShapeType.COLLIDER, FluidHandling.NONE, e
                     )
                  );
               return hitResult[0] != null && hitResult[0].getBlockPos().equals(block);
            }
         );
   }
}
