// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import free.minced.crystal.event.GameRenderListener;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.setting.BooleanSetting;
import free.minced.crystal.setting.KeybindSetting;
import free.minced.crystal.setting.ModeSetting;
import free.minced.crystal.setting.NumberSetting;
import free.minced.crystal.util.BlockUtils;
import free.minced.crystal.util.InventoryUtils;
import free.minced.crystal.util.KeyUtils;
import free.minced.crystal.util.RenderUtils;
import free.minced.crystal.util.WorldUtils;
import free.minced.crystal.rotation.RotationHandler;

@ModuleDescriptor(name = "SafeAnchor", category = ModuleCategory.CRYSTAL)
public final class SafeAnchor extends CrystalModule implements TickListener, GameRenderListener {
   private final KeybindSetting triggerKey = new KeybindSetting("Trigger Key", 71).setDescription("Keybind that activates safe anchor macro");
   private final ModeSetting<SafeAnchor.Mode> mode = new ModeSetting<>("Mode", SafeAnchor.Mode.SILENT, SafeAnchor.Mode.class)
      .setDescription("Rotation targeting mode");
   private final BooleanSetting blatant = new BooleanSetting("Blatant", false)
      .setDescription("Place anchor, charge, and glowstone rapidly in 1-2 ticks (SILENT mode only)")
      .setVisible(() -> this.mode.isMode(SafeAnchor.Mode.SILENT));
   private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 0.0, 20.0, 2.0, 1.0).setDescription("Ticks delay between sequence steps");
   private final NumberSetting totemSlot = new NumberSetting("Totem Slot", 1.0, 9.0, 9.0, 1.0).setDescription("Hotbar slot for totem/holding item");
   private final NumberSetting range = new NumberSetting("Range", 3.0, 6.0, 4.5, 0.1).setDescription("Targeting range in blocks");
   private final NumberSetting rotationSpeed = new NumberSetting("Rotation Speed", 1.0, 9.9, 8.5, 0.1).setDescription("Rotation speed (GCD smooth-damp)");
   private final BooleanSetting protectSelf = new BooleanSetting("Self Protection", true)
      .setDescription("Place protective glowstone block between anchor and self");
   private final BooleanSetting checkLoot = new BooleanSetting("Check Loot", true).setDescription("Abort explosion if armor/sword/totem loot is on anchor");
   private SafeAnchor.Step currentStep = SafeAnchor.Step.IDLE;
   private int delayCounter = 0;
   private int finishCooldown = 0;
   private boolean isActive = false;
   private BlockPos targetAnchorPos = null;
   private BlockPos protectionBlockPos = null;
   private float targetYaw = 0.0F;
   private float targetPitch = 0.0F;
   private boolean hasRotationTarget = false;
   private float cameraYaw = 0.0F;
   private float cameraPitch = 0.0F;
   private long lastFrameTime = 0L;
   private boolean cameraInitialized = false;

   public SafeAnchor() {
      super("Safe Anchor", "GrimAC-bypassing safe anchor macro", -1, Category.COMBAT);
      this.addSettings(
         this.triggerKey, this.mode, this.blatant, this.switchDelay, this.totemSlot, this.range, this.rotationSpeed, this.protectSelf, this.checkLoot
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(GameRenderListener.class, this);
      this.fullReset();
      this.finishCooldown = 0;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(GameRenderListener.class, this);
      this.fullReset();
      this.finishCooldown = 0;
      super.onDisable();
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent event) {
      if (this.mc.player != null && this.isActive && this.mode.isMode(SafeAnchor.Mode.CAMERA) && this.hasRotationTarget) {
         long now = System.nanoTime();
         if (!this.cameraInitialized) {
            this.cameraYaw = this.mc.player.getYRot();
            this.cameraPitch = this.mc.player.getXRot();
            this.lastFrameTime = now;
            this.cameraInitialized = true;
         } else {
            float deltaTime = (float)(now - this.lastFrameTime) / 1.0E9F;
            this.lastFrameTime = now;
            deltaTime = Math.min(deltaTime, 0.1F);
            float speed = this.rotationSpeed.getValueFloat() * 3.0F;
            float factor = 1.0F - (float)Math.exp(-speed * deltaTime);
            float yawDiff = Mth.wrapDegrees(this.targetYaw - this.cameraYaw);
            float pitchDiff = this.targetPitch - this.cameraPitch;
            this.cameraYaw += yawDiff * factor;
            this.cameraPitch += pitchDiff * factor;
            this.cameraPitch = Mth.clamp(this.cameraPitch, -90.0F, 90.0F);
            if (this.mc.options != null && this.mc.options.sensitivity() != null) {
               float sens = ((Double)this.mc.options.sensitivity().get()).floatValue() * 0.6F + 0.2F;
               float gcd = sens * sens * sens * 1.2F;
               float finalYawDiff = this.cameraYaw - this.mc.player.getYRot();
               float finalPitchDiff = this.cameraPitch - this.mc.player.getXRot();
               float yawGridDiff = Math.round(finalYawDiff / gcd) * gcd;
               float pitchGridDiff = Math.round(finalPitchDiff / gcd) * gcd;
               this.cameraYaw = this.mc.player.getYRot() + yawGridDiff;
               this.cameraPitch = Mth.clamp(this.mc.player.getXRot() + pitchGridDiff, -90.0F, 90.0F);
            }

            this.mc.player.setYRot(this.cameraYaw);
            this.mc.player.setXRot(this.cameraPitch);
         }
      }
   }

   @Override
   public void onTick() {
      if (this.mc.screen == null && this.mc.player != null && this.mc.level != null) {
         if (this.finishCooldown > 0) {
            this.finishCooldown--;
         } else {
            if (!this.isActive && KeyUtils.isKeyPressed(this.triggerKey.getKey())) {
               this.isActive = true;
               this.currentStep = SafeAnchor.Step.FIND_TARGET;
               this.delayCounter = 0;
               this.hasRotationTarget = false;
               this.cameraInitialized = false;
            }

            if (this.isActive) {
               if (this.hasRotationTarget) {
                  this.applyRotation(this.targetYaw, this.targetPitch);
               }

               boolean isBlatant = this.blatant.getValue() && this.mode.isMode(SafeAnchor.Mode.SILENT);
               int maxStepsPerTick = isBlatant ? 6 : 1;
               int stepsExecuted = 0;

               while (this.isActive && stepsExecuted < maxStepsPerTick) {
                  int requiredDelay = isBlatant ? 0 : this.switchDelay.getValueInt();
                  if (this.delayCounter < requiredDelay) {
                     this.delayCounter++;
                     break;
                  }

                  SafeAnchor.Step prevStep = this.currentStep;
                  switch (this.currentStep) {
                     case FIND_TARGET:
                        this.executeFindTarget();
                        break;
                     case PLACE_ANCHOR:
                        this.executePlaceAnchor();
                        break;
                     case CHARGE_ANCHOR:
                        this.executeChargeAnchor();
                        break;
                     case PLACE_SHIELD:
                        this.executePlaceShield();
                        break;
                     case SWAP_TOTEM:
                        this.executeSwapTotem();
                        break;
                     case EXPLODE:
                        this.executeExplode();
                        break;
                     case DONE:
                        this.fullReset();
                  }

                  stepsExecuted++;
                  if (this.currentStep == prevStep || this.currentStep == SafeAnchor.Step.IDLE) {
                     break;
                  }
               }
            }
         }
      }
   }

   private void executeFindTarget() {
      BlockHitResult hitResult = this.getTargetBlockHitResult();
      if (hitResult == null) {
         this.fullReset();
      } else {
         BlockPos hitPos = hitResult.getBlockPos();
         BlockState hitState = this.mc.level.getBlockState(hitPos);
         if (hitState.is(Blocks.RESPAWN_ANCHOR)) {
            this.targetAnchorPos = hitPos;
            if (this.mc.player.position().distanceTo(Vec3.atCenterOf(this.targetAnchorPos)) > this.range.getValue()) {
               this.fullReset();
            } else {
               this.computeProtectionPos();
               Vec3 chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
               this.setRotationTarget(chargeTarget);
               if (BlockUtils.isAnchorCharged(this.targetAnchorPos)) {
                  this.advanceTo(SafeAnchor.Step.PLACE_SHIELD);
               } else {
                  this.advanceTo(SafeAnchor.Step.CHARGE_ANCHOR);
               }
            }
         } else {
            if (this.isReplaceable(hitPos)) {
               this.targetAnchorPos = hitPos;
            } else {
               this.targetAnchorPos = hitPos.relative(hitResult.getDirection());
            }

            if (this.mc.player.position().distanceTo(Vec3.atCenterOf(this.targetAnchorPos)) > this.range.getValue()) {
               this.fullReset();
            } else if (this.mc.level.getBlockState(this.targetAnchorPos).is(Blocks.RESPAWN_ANCHOR)) {
               this.computeProtectionPos();
               Vec3 chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
               this.setRotationTarget(chargeTarget);
               if (BlockUtils.isAnchorCharged(this.targetAnchorPos)) {
                  this.advanceTo(SafeAnchor.Step.PLACE_SHIELD);
               } else {
                  this.advanceTo(SafeAnchor.Step.CHARGE_ANCHOR);
               }
            } else {
               this.computeProtectionPos();
               BlockHitResult placementHit = this.findPlacementSide(this.targetAnchorPos);
               if (placementHit != null) {
                  Vec3 aimTarget = this.calculateMinimalAngleTarget(placementHit.getBlockPos(), placementHit.getDirection());
                  this.setRotationTarget(aimTarget);
               }

               this.advanceTo(SafeAnchor.Step.PLACE_ANCHOR);
            }
         }
      }
   }

   private void executePlaceAnchor() {
      if (this.targetAnchorPos == null) {
         this.fullReset();
      } else if (this.mc.level.getBlockState(this.targetAnchorPos).is(Blocks.RESPAWN_ANCHOR)) {
         Vec3 chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
         this.setRotationTarget(chargeTarget);
         this.advanceTo(SafeAnchor.Step.CHARGE_ANCHOR);
      } else if (!this.isReplaceable(this.targetAnchorPos)) {
         this.fullReset();
      } else if (!this.hasItem(Items.RESPAWN_ANCHOR)) {
         this.fullReset();
      } else {
         BlockHitResult hit = this.findPlacementSide(this.targetAnchorPos);
         if (hit == null) {
            this.fullReset();
         } else {
            Vec3 aimTarget = this.calculateMinimalAngleTarget(hit.getBlockPos(), hit.getDirection());
            this.setRotationTarget(aimTarget);
            this.applyRotation(this.targetYaw, this.targetPitch);
            if (this.isRotationClose()) {
               if (!this.swapTo(Items.RESPAWN_ANCHOR)) {
                  this.fullReset();
               } else {
                  BlockHitResult placementHit = new BlockHitResult(aimTarget, hit.getDirection(), hit.getBlockPos(), false);
                  this.performBlockInteraction(placementHit);
                  Vec3 chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
                  this.setRotationTarget(chargeTarget);
                  this.advanceTo(SafeAnchor.Step.CHARGE_ANCHOR);
               }
            }
         }
      }
   }

   private void executeChargeAnchor() {
      if (this.targetAnchorPos == null) {
         this.fullReset();
      } else if (BlockUtils.isAnchorCharged(this.targetAnchorPos)) {
         this.advanceTo(SafeAnchor.Step.PLACE_SHIELD);
      } else if (!this.hasItem(Items.GLOWSTONE)) {
         this.fullReset();
      } else {
         Vec3 aimTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
         this.setRotationTarget(aimTarget);
         this.applyRotation(this.targetYaw, this.targetPitch);
         if (this.isRotationClose()) {
            if (!this.swapTo(Items.GLOWSTONE)) {
               this.fullReset();
            } else {
               BlockHitResult hit = new BlockHitResult(aimTarget, Direction.UP, this.targetAnchorPos, false);
               this.performBlockInteraction(hit);
               this.advanceTo(SafeAnchor.Step.PLACE_SHIELD);
            }
         }
      }
   }

   private void executePlaceShield() {
      if (this.protectSelf.getValue() && this.protectionBlockPos != null && this.isReplaceable(this.protectionBlockPos)) {
         BlockHitResult hit = this.findPlacementSide(this.protectionBlockPos);
         if (hit == null) {
            this.skipShield();
         } else {
            Vec3 aimTarget = this.calculateMinimalAngleTarget(hit.getBlockPos(), hit.getDirection());
            if (aimTarget == null) {
               this.skipShield();
            } else {
               this.setRotationTarget(aimTarget);
               this.applyRotation(this.targetYaw, this.targetPitch);
               if (this.isRotationClose()) {
                  if (this.hasItem(Items.GLOWSTONE) && this.swapTo(Items.GLOWSTONE)) {
                     BlockHitResult placementHit = new BlockHitResult(aimTarget, hit.getDirection(), hit.getBlockPos(), false);
                     this.performBlockInteraction(placementHit);
                     this.skipShield();
                  } else {
                     this.skipShield();
                  }
               }
            }
         }
      } else {
         this.skipShield();
      }
   }

   private void skipShield() {
      if (this.targetAnchorPos != null) {
         Vec3 explodeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
         this.setRotationTarget(explodeTarget);
      }

      this.advanceTo(SafeAnchor.Step.SWAP_TOTEM);
   }

   private void executeSwapTotem() {
      if (this.mc.player != null) {
         boolean foundInHotbar = false;

         for (int i = 0; i < 9; i++) {
            if (this.mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
               InventoryUtils.setInvSlot(i);
               foundInHotbar = true;
               break;
            }
         }

         if (!foundInHotbar) {
            int safeSlot = this.findSafeSlotForExplode();
            InventoryUtils.setInvSlot(safeSlot);
         } else {
            ItemStack mainHandItem = this.mc.player.getMainHandItem();
            if (mainHandItem.is(Items.GLOWSTONE) || mainHandItem.is(Items.RESPAWN_ANCHOR)) {
               int safeSlot = this.findSafeSlotForExplode();
               InventoryUtils.setInvSlot(safeSlot);
            }
         }
      }

      if (this.targetAnchorPos != null && this.hasRotationTarget) {
         this.applyRotation(this.targetYaw, this.targetPitch);
      }

      this.advanceTo(SafeAnchor.Step.EXPLODE);
   }

   private void executeExplode() {
      if (this.targetAnchorPos == null) {
         this.fullReset();
      } else if (this.checkLoot.getValue() && this.hasLootNearby(this.targetAnchorPos)) {
         this.fullReset();
      } else {
         Vec3 aimTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
         this.setRotationTarget(aimTarget);
         this.applyRotation(this.targetYaw, this.targetPitch);
         if (this.isRotationClose()) {
            BlockHitResult hit = new BlockHitResult(aimTarget, Direction.UP, this.targetAnchorPos, false);
            this.performBlockInteraction(hit);
            this.finishCooldown = this.switchDelay.getValueInt() + 2;
            this.advanceTo(SafeAnchor.Step.DONE);
         }
      }
   }

   private void advanceTo(SafeAnchor.Step next) {
      this.currentStep = next;
      this.delayCounter = 0;
   }

   private void fullReset() {
      this.isActive = false;
      this.currentStep = SafeAnchor.Step.IDLE;
      this.delayCounter = 0;
      this.targetAnchorPos = null;
      this.protectionBlockPos = null;
      this.hasRotationTarget = false;
      this.cameraInitialized = false;
      RotationHandler.clearSilent();
      if (this.mc.player != null) {
         this.targetYaw = this.mc.player.getYRot();
         this.targetPitch = this.mc.player.getXRot();
      }
   }

   private void setRotationTarget(Vec3 worldPos) {
      if (this.mc.player != null) {
         Vec3 eyes = this.mc.player.getEyePosition(RenderUtils.tickProgress());
         double dx = worldPos.x - eyes.x;
         double dy = worldPos.y - eyes.y;
         double dz = worldPos.z - eyes.z;
         double distXZ = Math.sqrt(dx * dx + dz * dz);
         this.targetYaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
         this.targetPitch = (float)(-Math.toDegrees(Math.atan2(dy, distXZ)));
         this.hasRotationTarget = true;
      }
   }

   private void applyRotation(float yaw, float pitch) {
      if (this.mc.player != null) {
         if (this.mode.isMode(SafeAnchor.Mode.SILENT)) {
            float speed = Math.min(9.5F, Math.max(1.0F, this.rotationSpeed.getValueFloat()));
            RotationHandler.setSilent(yaw, pitch, speed);
         } else if (this.mode.isMode(SafeAnchor.Mode.CAMERA)) {
            float speed = Math.min(9.5F, Math.max(1.0F, this.rotationSpeed.getValueFloat()));
            RotationHandler.setSilent(this.mc.player.getYRot(), this.mc.player.getXRot(), speed);
         }
      }
   }

   private boolean isRotationClose() {
      if (this.blatant.getValue() && this.mode.isMode(SafeAnchor.Mode.SILENT)) {
         return true;
      }

      if (this.mc.player == null) {
         return false;
      }

      float currentYaw;
      float currentPitch;
      if (this.mode.isMode(SafeAnchor.Mode.SILENT) && RotationHandler.isSilentActive()) {
         currentYaw = RotationHandler.getSilentYaw();
         currentPitch = RotationHandler.getSilentPitch();
      } else {
         currentYaw = this.mc.player.getYRot();
         currentPitch = this.mc.player.getXRot();
      }

      float yawDiff = Math.abs(Mth.wrapDegrees(this.targetYaw - currentYaw));
      float pitchDiff = Math.abs(this.targetPitch - currentPitch);
      return yawDiff < 5.0F && pitchDiff < 5.0F;
   }

   private Vec3 calculateMinimalAngleTarget(BlockPos pos, Direction side) {
      if (this.mc.player != null && this.mc.level != null) {
         float currentYaw = this.mode.isMode(SafeAnchor.Mode.SILENT) && RotationHandler.isSilentActive()
            ? RotationHandler.getSilentYaw()
            : this.mc.player.getYRot();
         float currentPitch = this.mode.isMode(SafeAnchor.Mode.SILENT) && RotationHandler.isSilentActive()
            ? RotationHandler.getSilentPitch()
            : this.mc.player.getXRot();
         BlockHitResult currentHit = this.rayTraceBlocks(currentYaw, currentPitch, this.range.getValue());
         if (currentHit != null && currentHit.getType() == Type.BLOCK && currentHit.getBlockPos().equals(pos)) {
            return currentHit.getLocation();
         }

         Vec3 bestTarget = Vec3.atCenterOf(pos);
         double minAngleDelta = Double.MAX_VALUE;
         AABB box = new AABB(pos);
         double[] xSamples = new double[]{box.minX + 0.1, box.minX + 0.3, box.minX + 0.5, box.maxX - 0.3, box.maxX - 0.1};
         double[] ySamples = new double[]{box.minY + 0.1, box.minY + 0.3, box.minY + 0.5, box.maxY - 0.3, box.maxY - 0.1};
         double[] zSamples = new double[]{box.minZ + 0.1, box.minZ + 0.3, box.minZ + 0.5, box.maxZ - 0.3, box.maxZ - 0.1};
         Vec3 eyes = this.mc.player.getEyePosition(RenderUtils.tickProgress());

         for (double x : xSamples) {
            for (double y : ySamples) {
               for (double z : zSamples) {
                  Vec3 sample = new Vec3(x, y, z);
                  ClipContext clipContext = new ClipContext(eyes, sample, Block.COLLIDER, Fluid.NONE, this.mc.player);
                  BlockHitResult blockCheck = this.mc.level.clip(clipContext);
                  if (blockCheck.getType() == Type.MISS || !(blockCheck.getLocation().distanceToSqr(eyes) < sample.distanceToSqr(eyes) - 0.05)) {
                     double dx = sample.x - eyes.x;
                     double dy = sample.y - eyes.y;
                     double dz = sample.z - eyes.z;
                     double distXZ = Math.sqrt(dx * dx + dz * dz);
                     float yRot = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
                     float xRot = (float)(-Math.toDegrees(Math.atan2(dy, distXZ)));
                     float yDiff = Math.abs(Mth.wrapDegrees(yRot - currentYaw));
                     float xDiff = Math.abs(xRot - currentPitch);
                     double delta = yDiff + xDiff;
                     if (delta < minAngleDelta) {
                        minAngleDelta = delta;
                        bestTarget = sample;
                     }
                  }
               }
            }
         }

         return bestTarget;
      } else {
         return Vec3.atCenterOf(pos);
      }
   }

   private BlockHitResult rayTraceBlocks(float yaw, float pitch, double reach) {
      if (this.mc.player != null && this.mc.level != null) {
         Vec3 src = this.mc.player.getEyePosition(RenderUtils.tickProgress());
         float yawRad = (float)Math.toRadians(yaw);
         float pitchRad = (float)Math.toRadians(pitch);
         double f = -Mth.sin(yawRad) * Mth.cos(pitchRad);
         double g = -Mth.sin(pitchRad);
         double h = Mth.cos(yawRad) * Mth.cos(pitchRad);
         Vec3 end = src.add(f * reach, g * reach, h * reach);
         return this.mc.level.clip(new ClipContext(src, end, Block.OUTLINE, Fluid.NONE, this.mc.player));
      } else {
         return null;
      }
   }

   private void performBlockInteraction(BlockHitResult hit) {
      if (this.mc.player != null && this.mc.gameMode != null && hit != null) {
         if (this.mode.isMode(SafeAnchor.Mode.CAMERA)) {
            if (this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
               free.minced.compat.Compat.swing(this.mc.player, InteractionHand.MAIN_HAND);
            } else {
               this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
            }
         } else {
            WorldUtils.placeBlock(hit, true);
         }
      }
   }

   private BlockHitResult getTargetBlockHitResult() {
      if (this.mc.player != null && this.mc.level != null) {
         if (this.mc.hitResult instanceof BlockHitResult hitResult && hitResult.getType() == Type.BLOCK) {
            return hitResult;
         } else {
            Vec3 src = this.mc.player.getEyePosition(RenderUtils.tickProgress());
            Vec3 look = this.mc.player.getLookAngle();
            Vec3 end = src.add(look.scale(this.range.getValue()));
            BlockHitResult blockRaytrace = this.mc
               .level
               .clip(new ClipContext(src, end, Block.OUTLINE, Fluid.NONE, this.mc.player));
            return blockRaytrace != null && blockRaytrace.getType() == Type.BLOCK ? blockRaytrace : null;
         }
      } else {
         return null;
      }
   }

   private BlockHitResult findPlacementSide(BlockPos pos) {
      Direction[] directions = new Direction[]{
         Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
      };

      for (Direction dir : directions) {
         BlockPos neighbor = pos.relative(dir);
         if (!this.isReplaceable(neighbor)) {
            return new BlockHitResult(
               Vec3.atCenterOf(neighbor)
                  .add(dir.getOpposite().getStepX() * 0.5, dir.getOpposite().getStepY() * 0.5, dir.getOpposite().getStepZ() * 0.5),
               dir.getOpposite(),
               neighbor,
               false
            );
         }
      }

      return null;
   }

   private void computeProtectionPos() {
      if (this.mc.player != null && this.targetAnchorPos != null) {
         Vec3 playerPos = this.mc.player.position();
         Vec3 anchorPos = Vec3.atCenterOf(this.targetAnchorPos);
         Vec3 midpoint = playerPos.add(0.0, 0.5, 0.0).add(anchorPos).scale(0.5);
         BlockPos protPos = BlockPos.containing(midpoint.x, midpoint.y, midpoint.z);
         if (this.mc.player.blockPosition().getY() > this.targetAnchorPos.getY()) {
            int playerY = this.mc.player.blockPosition().getY();
            int anchorY = this.targetAnchorPos.getY();
            int targetY = (playerY + anchorY) / 2;
            protPos = new BlockPos((int)Math.floor(midpoint.x), targetY, (int)Math.floor(midpoint.z));
         }

         if (protPos.equals(this.targetAnchorPos) || protPos.equals(this.mc.player.blockPosition())) {
            Direction facing = Direction.fromYRot(this.mc.player.getYRot());
            protPos = this.mc.player.blockPosition().relative(facing);
            if (this.mc.player.blockPosition().getY() > this.targetAnchorPos.getY()) {
               protPos = protPos.below();
            }

            if (protPos.equals(this.targetAnchorPos)) {
               protPos = this.targetAnchorPos.above();
            }
         }

         this.protectionBlockPos = protPos;
      }
   }

   private boolean isReplaceable(BlockPos pos) {
      if (this.mc.level != null && pos != null) {
         BlockState blockState = this.mc.level.getBlockState(pos);
         return blockState.isAir()
            ? true
            //? if >=1.20.3 {
            : blockState.is(Blocks.SHORT_GRASS)
            //?} else
            /*: blockState.is(Blocks.GRASS)*/
               || blockState.is(Blocks.TALL_GRASS)
               || blockState.is(Blocks.FERN)
               || blockState.is(Blocks.LARGE_FERN)
               || blockState.is(Blocks.DEAD_BUSH)
               || blockState.is(Blocks.VINE)
               || blockState.is(Blocks.FIRE)
               || blockState.is(Blocks.SOUL_FIRE)
               || blockState.is(Blocks.WATER)
               || blockState.is(Blocks.LAVA)
               || blockState.is(Blocks.SNOW)
               || blockState.is(Blocks.SEAGRASS)
               || blockState.is(Blocks.TALL_SEAGRASS)
               || blockState.is(Blocks.KELP)
               || blockState.canBeReplaced();
      } else {
         return false;
      }
   }

   private boolean hasItem(Item item) {
      if (this.mc.player == null) {
         return false;
      }

      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getItem(i).is(item)) {
            return true;
         }
      }

      return this.mc.player.getOffhandItem().is(item);
   }

   private int findSafeSlotForExplode() {
      if (this.mc.player == null) {
         return this.totemSlot.getValueInt() - 1;
      }

      int preferredSlot = this.totemSlot.getValueInt() - 1;
      ItemStack preferredStack = this.mc.player.getInventory().getItem(preferredSlot);
      if (!preferredStack.is(Items.GLOWSTONE) && !preferredStack.is(Items.RESPAWN_ANCHOR)) {
         return preferredSlot;
      }

      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.is(Items.GLOWSTONE) && !stack.is(Items.RESPAWN_ANCHOR)) {
            return i;
         }
      }

      return preferredSlot;
   }

   private boolean swapTo(Item item) {
      if (this.mc.player == null) {
         return false;
      }

      if (this.mc.player.getMainHandItem().is(item)) {
         return true;
      }

      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getItem(i).is(item)) {
            InventoryUtils.setInvSlot(i);
            return true;
         }
      }

      return false;
   }

   private boolean hasLootNearby(BlockPos anchorPos) {
      if (this.mc.level == null) {
         return false;
      }

      AABB searchBox = new AABB(anchorPos).inflate(3.5);

      for (Entity entity : this.mc.level.getEntities(null, searchBox)) {
         if (entity instanceof ItemEntity itemEntity) {
            ItemStack stack = itemEntity.getItem();
            if (this.isHighValueLoot(stack)) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean isHighValueLoot(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         Item item = stack.getItem();
         if (item == Items.TOTEM_OF_UNDYING) {
            return true;
         } else {
            return item == Items.NETHERITE_HELMET
                  || item == Items.NETHERITE_CHESTPLATE
                  || item == Items.NETHERITE_LEGGINGS
                  || item == Items.NETHERITE_BOOTS
                  || item == Items.NETHERITE_SWORD
               ? true
               : item == Items.DIAMOND_HELMET
                  || item == Items.DIAMOND_CHESTPLATE
                  || item == Items.DIAMOND_LEGGINGS
                  || item == Items.DIAMOND_BOOTS
                  || item == Items.DIAMOND_SWORD;
         }
      }
   }

   public enum Mode {
      SILENT,
      CAMERA;
   }

   private enum Step {
      IDLE,
      FIND_TARGET,
      PLACE_ANCHOR,
      CHARGE_ANCHOR,
      PLACE_SHIELD,
      SWAP_TOTEM,
      EXPLODE,
      DONE;
   }
}
