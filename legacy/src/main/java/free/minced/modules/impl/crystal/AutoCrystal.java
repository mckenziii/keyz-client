// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;
//? if >=1.12 {

import free.minced.compat.Effects;

import free.minced.compat.Compat;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.BlockHitResult.Type;
import net.minecraft.util.math.Direction;
import free.minced.crystal.event.ItemUseListener;
import free.minced.crystal.event.TickListener;
import free.minced.mixin.accesors.IMinecraftClient;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.KeybindSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.BlockUtils;
import free.minced.crystal.util.CrystalUtils;
import free.minced.crystal.util.InventoryUtils;
import free.minced.crystal.util.KeyUtils;
import free.minced.crystal.util.MathUtils;
import free.minced.crystal.util.MouseSimulation;
import free.minced.crystal.util.WorldUtils;

@ModuleDescriptor(name = "AutoCrystal", category = ModuleCategory.CRYSTAL)
public final class AutoCrystal extends CrystalModule implements TickListener, ItemUseListener {
   private final KeybindSetting activateKey = new KeybindSetting("Activate Key", 1, false).setDescription("Key that does the crystalling");
   private final NumberSetting placeDelay = new NumberSetting("Place Delay", 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting breakDelay = new NumberSetting("Break Delay", 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting placeChance = new NumberSetting("Place Chance", 0.0, 100.0, 100.0, 1.0).setDescription("Randomization");
   private final NumberSetting breakChance = new NumberSetting("Break Chance", 0.0, 100.0, 100.0, 1.0).setDescription("Randomization");
   private final BooleanSetting stopOnKill = new BooleanSetting("Stop on Kill", false).setDescription("Won't crystal if a dead player is nearby");
   private final BooleanSetting fakePunch = new BooleanSetting("Fake Punch", false).setDescription("Will hit every entity and block if you miss a hitcrystal");
   private final BooleanSetting clickSimulation = new BooleanSetting("Click Simulation", false).setDescription("Makes the CPS hud think you're legit");
   private final BooleanSetting damageTick = new BooleanSetting("Damage Tick", false).setDescription("Times your crystals for a perfect d-tap");
   private final BooleanSetting antiWeakness = new BooleanSetting("Anti-Weakness", false)
      .setDescription("Silently switches to a sword and then hits the crystal if you have weakness");
   private final NumberSetting particleChance = new NumberSetting("Particle Chance", 0.0, 100.0, 20.0, 1.0)
      .setDescription("Adds block breaking particles to make it seem more legit from your POV (Only works with fake punch)");
   private int placeClock;
   private int breakClock;
   public boolean crystalling;

   public AutoCrystal() {
      super("Auto Crystal", "Automatically crystals fast for you", -1, Category.COMBAT);
      this.addSettings(
         this.activateKey,
         this.placeDelay,
         this.breakDelay,
         this.placeChance,
         this.breakChance,
         this.stopOnKill,
         this.fakePunch,
         this.clickSimulation,
         this.damageTick,
         this.antiWeakness,
         this.particleChance
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.placeClock = 0;
      this.breakClock = 0;
      this.crystalling = false;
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
      if (this.mc.currentScreen == null) {
         boolean dontPlace = this.placeClock != 0;
         boolean dontBreak = this.breakClock != 0;
         if (!this.stopOnKill.getValue() || !WorldUtils.isDeadBodyNearby()) {
            int randomInt = MathUtils.randomInt(1, 100);
            if (dontPlace) {
               this.placeClock--;
            }

            if (dontBreak) {
               this.breakClock--;
            }

            if (!this.mc.player.isUsingItem()) {
               if (!this.damageTick.getValue() || !this.damageTickCheck()) {
                  if (this.activateKey.getKey() != -1 && !KeyUtils.isKeyPressed(this.activateKey.getKey())) {
                     this.placeClock = 0;
                     this.breakClock = 0;
                     this.crystalling = false;
                  } else {
                     this.crystalling = true;
                     if (this.mc.player.getMainHandStack().getItem() == Items.END_CRYSTAL) {
                        BlockHitResult hit = this.mc.result;
                        if (hit != null && hit.getType() != Type.ENTITY) {
                           if (hit.getType() == Type.BLOCK) {
                              if (!dontPlace
                                 && randomInt <= this.placeChance.getValueInt()
                                 && (
                                    BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)
                                       || BlockUtils.isBlock(hit.getBlockPos(), Blocks.BEDROCK)
                                          && CrystalUtils.canPlaceCrystalClientAssumeObsidian(hit.getBlockPos())
                                 )) {
                                 if (this.clickSimulation.getValue()) {
                                    MouseSimulation.mouseClick(1);
                                 }

                                 WorldUtils.placeBlock(hit, true);
                                 if (this.fakePunch.getValue()
                                    && randomInt <= this.particleChance.getValue()
                                    && CrystalUtils.canPlaceCrystalClientAssumeObsidian(hit.getBlockPos())
                                    && hit.getSide() == Direction.UP) {
                                    this.mc.player.swingHand(Hand.MAIN_HAND);
                                 }

                                 this.placeClock = this.placeDelay.getValueInt();
                              }

                              if (this.fakePunch.getValue()) {
                                 if (!dontBreak && randomInt <= this.breakChance.getValueInt()) {
                                    if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)
                                       || BlockUtils.isBlock(hit.getBlockPos(), Blocks.BEDROCK)) {
                                       return;
                                    }

                                    if (this.clickSimulation.getValue()) {
                                       if (!BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)
                                          && !BlockUtils.isBlock(hit.getBlockPos(), Blocks.BEDROCK)) {
                                          MouseSimulation.mouseClick(0);
                                       } else if (CrystalUtils.canPlaceCrystalClientAssumeObsidian(hit.getBlockPos())) {
                                          MouseSimulation.mouseClick(0);
                                       }
                                    }

                                    this.mc.interactionManager.attackBlock(hit.getBlockPos(), hit.getSide());
                                    this.mc.player.swingHand(Hand.MAIN_HAND);
                                    this.mc.interactionManager.updateBlockBreakingProgress(hit.getBlockPos(), hit.getSide());
                                    this.breakClock = this.breakDelay.getValueInt();
                                 }

                                 if (!dontPlace && randomInt <= this.placeChance.getValueInt() && dontBreak && this.clickSimulation.getValue()) {
                                    MouseSimulation.mouseClick(1);
                                 }
                              }
                           }

                           if (hit.getType() == Type.MISS && this.fakePunch.getValue()) {
                              if (!dontBreak && randomInt <= this.breakChance.getValueInt()) {
                                  if (this.mc.interactionManager.hasLimitedAttackSpeed()) {
                                     ((IMinecraftClient) this.mc).setAttackCooldown(10);
                                  }

                                 if (this.clickSimulation.getValue()) {
                                    MouseSimulation.mouseClick(0);
                                 }

                                 this.mc.player.swingHand(Hand.MAIN_HAND);
                                 this.breakClock = this.breakDelay.getValueInt();
                              }

                              if (!dontPlace && randomInt <= this.placeChance.getValueInt() && dontBreak && this.clickSimulation.getValue()) {
                                 MouseSimulation.mouseClick(1);
                              }
                           }
                        }

                        randomInt = MathUtils.randomInt(1, 100);
                        BlockHitResult entityHit = this.mc.result;
                        if (entityHit != null && entityHit.getType() == Type.ENTITY && entityHit.getEntity() != null
                           && !dontBreak && randomInt <= this.breakChance.getValueInt()) {
                           Entity entity = entityHit.getEntity();
                           if (!this.fakePunch.getValue() && !(entity instanceof EndCrystalEntity) && !(entity instanceof SlimeEntity)) {
                              return;
                           }

                           int previousSlot = Compat.selectedSlot(this.mc.player.getInventory());
                           if ((entity instanceof EndCrystalEntity || entity instanceof SlimeEntity) && this.antiWeakness.getValue() && this.cantBreakCrystal()) {
                              InventoryUtils.selectSword();
                           }

                           if (this.clickSimulation.getValue()) {
                              MouseSimulation.mouseClick(0);
                           }

                           WorldUtils.hitEntity(entity, true);
                           this.breakClock = this.breakDelay.getValueInt();
                           if (this.antiWeakness.getValue()) {
                              InventoryUtils.setInvSlot(previousSlot);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      BlockHitResult h = this.mc.result;
      if (this.mc.player.getMainHandStack().getItem() == Items.END_CRYSTAL
         && h != null
         && h.getType() == Type.BLOCK
         && (BlockUtils.isBlock(h.getBlockPos(), Blocks.OBSIDIAN) || BlockUtils.isBlock(h.getBlockPos(), Blocks.BEDROCK))) {
         event.cancel();
      }
   }

   private boolean cantBreakCrystal() {
      assert this.mc.player != null;
      StatusEffectInstance weakness = this.mc.player.getStatusEffect(Effects.WEAKNESS);
      StatusEffectInstance strength = this.mc.player.getStatusEffect(Effects.STRENGTH);
      return weakness != null && (strength == null || strength.getAmplifier() <= weakness.getAmplifier()) && !WorldUtils.isTool(this.mc.player.getMainHandStack());
   }

   private boolean damageTickCheck() {
      return this.mc
            .world
            .getPlayers()
            .parallelStream()
            .filter(e -> e != this.mc.player)
            .filter(e -> e.squaredDistanceTo(this.mc.player) < 36.0)
            .filter(e -> e.getAttacker() == null)
            .filter(e -> !e.isOnGround())
            .anyMatch(e -> e.hurtTime >= 2)
         && !(this.mc.player.getAttacking() instanceof PlayerEntity);
   }
}
//?}
