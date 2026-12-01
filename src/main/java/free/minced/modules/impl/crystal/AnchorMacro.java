// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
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
import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@ModuleDescriptor(name = "AnchorMacro", category = ModuleCategory.CRYSTAL)
public final class AnchorMacro extends CrystalModule implements TickListener, GameRenderListener {
   private final KeybindSetting triggerKey = new KeybindSetting("Trigger Key", 71).setDescription("Keybind that activates anchor macro");
   private final ModeSetting<AnchorMacro.Mode> mode = new ModeSetting<>("Mode", AnchorMacro.Mode.SILENT, AnchorMacro.Mode.class)
      .setDescription("Rotation targeting mode");
   private final BooleanSetting blatant = new BooleanSetting("Blatant", false)
      .setDescription("Place anchor, charge, and glowstone rapidly in 1-2 ticks (SILENT mode only)")
      .setVisible(() -> this.mode.isMode(AnchorMacro.Mode.SILENT));
   private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 0.0, 20.0, 2.0, 1.0).setDescription("Ticks delay between sequence steps");
   private final NumberSetting totemSlot = new NumberSetting("Totem Slot", 1.0, 9.0, 9.0, 1.0).setDescription("Hotbar slot for totem/holding item");
   private final NumberSetting range = new NumberSetting("Range", 3.0, 6.0, 4.5, 0.1).setDescription("Targeting range in blocks");
   private final NumberSetting rotationSpeed = new NumberSetting("Rotation Speed", 1.0, 9.9, 8.5, 0.1).setDescription("Rotation speed (GCD smooth-damp)");
   private final BooleanSetting checkLoot = new BooleanSetting("Check Loot", true).setDescription("Abort explosion if armor/sword/totem loot is on anchor");
   private AnchorMacro.Step currentStep = AnchorMacro.Step.IDLE;
   private int delayCounter = 0;
   private int finishCooldown = 0;
   private boolean isActive = false;
   private BlockPos targetAnchorPos = null;
   private float targetYaw = 0.0F;
   private float targetPitch = 0.0F;
   private boolean hasRotationTarget = false;
   private float cameraYaw = 0.0F;
   private float cameraPitch = 0.0F;
   private long lastFrameTime = 0L;
   private boolean cameraInitialized = false;

   public AnchorMacro() {
      super("Anchor Macro", "GrimAC-bypassing fast anchor macro without self protection", -1, Category.COMBAT);
      this.addSettings(this.triggerKey, this.mode, this.blatant, this.switchDelay, this.totemSlot, this.range, this.rotationSpeed, this.checkLoot);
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
      if (this.mc.player != null && this.isActive && this.mode.isMode(AnchorMacro.Mode.CAMERA) && this.hasRotationTarget) {
         long now = System.nanoTime();
         if (!this.cameraInitialized) {
            this.cameraYaw = this.mc.player.getYaw();
            this.cameraPitch = this.mc.player.getPitch();
            this.lastFrameTime = now;
            this.cameraInitialized = true;
         } else {
            float deltaTime = (float)(now - this.lastFrameTime) / 1.0E9F;
            this.lastFrameTime = now;
            deltaTime = Math.min(deltaTime, 0.1F);
            float speed = this.rotationSpeed.getValueFloat() * 3.0F;
            float factor = 1.0F - (float)Math.exp(-speed * deltaTime);
            float yawDiff = MathHelper.wrapDegrees(this.targetYaw - this.cameraYaw);
            float pitchDiff = this.targetPitch - this.cameraPitch;
            this.cameraYaw += yawDiff * factor;
            this.cameraPitch += pitchDiff * factor;
            this.cameraPitch = MathHelper.clamp(this.cameraPitch, -90.0F, 90.0F);
            if (this.mc.options != null && this.mc.options.getMouseSensitivity() != null) {
               float sens = ((Double)this.mc.options.getMouseSensitivity().getValue()).floatValue() * 0.6F + 0.2F;
               float gcd = sens * sens * sens * 1.2F;
               float finalYawDiff = this.cameraYaw - this.mc.player.getYaw();
               float finalPitchDiff = this.cameraPitch - this.mc.player.getPitch();
               float yawGridDiff = Math.round(finalYawDiff / gcd) * gcd;
               float pitchGridDiff = Math.round(finalPitchDiff / gcd) * gcd;
               this.cameraYaw = this.mc.player.getYaw() + yawGridDiff;
               this.cameraPitch = MathHelper.clamp(this.mc.player.getPitch() + pitchGridDiff, -90.0F, 90.0F);
            }

            this.mc.player.setYaw(this.cameraYaw);
            this.mc.player.setPitch(this.cameraPitch);
         }
      }
   }

   @Override
   public void onTick() {
      if (this.mc.currentScreen == null && this.mc.player != null && this.mc.world != null) {
         if (this.finishCooldown > 0) {
            this.finishCooldown--;
         } else {
            if (!this.isActive && KeyUtils.isKeyPressed(this.triggerKey.getKey())) {
               this.isActive = true;
               this.currentStep = AnchorMacro.Step.FIND_TARGET;
               this.delayCounter = 0;
               this.hasRotationTarget = false;
               this.cameraInitialized = false;
            }

            if (this.isActive) {
               if (this.hasRotationTarget) {
                  this.applyRotation(this.targetYaw, this.targetPitch);
               }

               boolean isBlatant = this.blatant.getValue() && this.mode.isMode(AnchorMacro.Mode.SILENT);
               int maxStepsPerTick = isBlatant ? 6 : 1;
               int stepsExecuted = 0;

               while (this.isActive && stepsExecuted < maxStepsPerTick) {
                  int requiredDelay = isBlatant ? 0 : this.switchDelay.getValueInt();
                  if (this.delayCounter < requiredDelay) {
                     this.delayCounter++;
                     break;
                  }

                  AnchorMacro.Step prevStep = this.currentStep;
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
                  if (this.currentStep == prevStep || this.currentStep == AnchorMacro.Step.IDLE) {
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
         BlockState hitState = this.mc.world.getBlockState(hitPos);
         if (hitState.isOf(Blocks.RESPAWN_ANCHOR)) {
            this.targetAnchorPos = hitPos;
            if (this.mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(this.targetAnchorPos)) > this.range.getValue()) {
               this.fullReset();
            } else {
               Vec3d chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
               this.setRotationTarget(chargeTarget);
               if (BlockUtils.isAnchorCharged(this.targetAnchorPos)) {
                  this.advanceTo(AnchorMacro.Step.SWAP_TOTEM);
               } else {
                  this.advanceTo(AnchorMacro.Step.CHARGE_ANCHOR);
               }
            }
         } else {
            if (this.isReplaceable(hitPos)) {
               this.targetAnchorPos = hitPos;
            } else {
               this.targetAnchorPos = hitPos.offset(hitResult.getSide());
            }

            if (this.mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(this.targetAnchorPos)) > this.range.getValue()) {
               this.fullReset();
            } else if (this.mc.world.getBlockState(this.targetAnchorPos).isOf(Blocks.RESPAWN_ANCHOR)) {
               Vec3d chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
               this.setRotationTarget(chargeTarget);
               if (BlockUtils.isAnchorCharged(this.targetAnchorPos)) {
                  this.advanceTo(AnchorMacro.Step.SWAP_TOTEM);
               } else {
                  this.advanceTo(AnchorMacro.Step.CHARGE_ANCHOR);
               }
            } else {
               BlockHitResult placementHit = this.findPlacementSide(this.targetAnchorPos);
               if (placementHit != null) {
                  Vec3d aimTarget = this.calculateMinimalAngleTarget(placementHit.getBlockPos(), placementHit.getSide());
                  this.setRotationTarget(aimTarget);
               }

               this.advanceTo(AnchorMacro.Step.PLACE_ANCHOR);
            }
         }
      }
   }

   private void executePlaceAnchor() {
      if (this.targetAnchorPos == null) {
         this.fullReset();
      } else if (this.mc.world.getBlockState(this.targetAnchorPos).isOf(Blocks.RESPAWN_ANCHOR)) {
         Vec3d chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
         this.setRotationTarget(chargeTarget);
         this.advanceTo(AnchorMacro.Step.CHARGE_ANCHOR);
      } else if (!this.isReplaceable(this.targetAnchorPos)) {
         this.fullReset();
      } else if (!this.hasItem(Items.RESPAWN_ANCHOR)) {
         this.fullReset();
      } else {
         BlockHitResult hit = this.findPlacementSide(this.targetAnchorPos);
         if (hit == null) {
            this.fullReset();
         } else {
            Vec3d aimTarget = this.calculateMinimalAngleTarget(hit.getBlockPos(), hit.getSide());
            this.setRotationTarget(aimTarget);
            this.applyRotation(this.targetYaw, this.targetPitch);
            if (this.isRotationClose()) {
               if (!this.swapTo(Items.RESPAWN_ANCHOR)) {
                  this.fullReset();
               } else {
                  BlockHitResult placementHit = new BlockHitResult(aimTarget, hit.getSide(), hit.getBlockPos(), false);
                  this.performBlockInteraction(placementHit);
                  Vec3d chargeTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
                  this.setRotationTarget(chargeTarget);
                  this.advanceTo(AnchorMacro.Step.CHARGE_ANCHOR);
               }
            }
         }
      }
   }

   private void executeChargeAnchor() {
      if (this.targetAnchorPos == null) {
         this.fullReset();
      } else if (BlockUtils.isAnchorCharged(this.targetAnchorPos)) {
         this.advanceTo(AnchorMacro.Step.SWAP_TOTEM);
      } else if (!this.hasItem(Items.GLOWSTONE)) {
         this.fullReset();
      } else {
         Vec3d aimTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
         this.setRotationTarget(aimTarget);
         this.applyRotation(this.targetYaw, this.targetPitch);
         if (this.isRotationClose()) {
            if (!this.swapTo(Items.GLOWSTONE)) {
               this.fullReset();
            } else {
               BlockHitResult hit = new BlockHitResult(aimTarget, Direction.UP, this.targetAnchorPos, false);
               this.performBlockInteraction(hit);
               this.advanceTo(AnchorMacro.Step.SWAP_TOTEM);
            }
         }
      }
   }

   private void executeSwapTotem() {
      if (this.mc.player != null) {
         boolean foundInHotbar = false;

         for (int i = 0; i < 9; i++) {
            if (this.mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
               InventoryUtils.setInvSlot(i);
               foundInHotbar = true;
               break;
            }
         }

         if (!foundInHotbar) {
            int safeSlot = this.findSafeSlotForExplode();
            InventoryUtils.setInvSlot(safeSlot);
         } else {
            ItemStack mainHandItem = this.mc.player.getMainHandStack();
            if (mainHandItem.isOf(Items.GLOWSTONE) || mainHandItem.isOf(Items.RESPAWN_ANCHOR)) {
               int safeSlot = this.findSafeSlotForExplode();
               InventoryUtils.setInvSlot(safeSlot);
            }
         }
      }

      if (this.targetAnchorPos != null && this.hasRotationTarget) {
         this.applyRotation(this.targetYaw, this.targetPitch);
      }

      this.advanceTo(AnchorMacro.Step.EXPLODE);
   }

   private void executeExplode() {
      if (this.targetAnchorPos == null) {
         this.fullReset();
      } else if (this.checkLoot.getValue() && this.hasLootNearby(this.targetAnchorPos)) {
         this.fullReset();
      } else {
         Vec3d aimTarget = this.calculateMinimalAngleTarget(this.targetAnchorPos, Direction.UP);
         this.setRotationTarget(aimTarget);
         this.applyRotation(this.targetYaw, this.targetPitch);
         if (this.isRotationClose()) {
            BlockHitResult hit = new BlockHitResult(aimTarget, Direction.UP, this.targetAnchorPos, false);
            this.performBlockInteraction(hit);
            this.finishCooldown = this.switchDelay.getValueInt() + 2;
            this.advanceTo(AnchorMacro.Step.DONE);
         }
      }
   }

   private void advanceTo(AnchorMacro.Step next) {
      this.currentStep = next;
      this.delayCounter = 0;
   }

   private void fullReset() {
      this.isActive = false;
      this.currentStep = AnchorMacro.Step.IDLE;
      this.delayCounter = 0;
      this.targetAnchorPos = null;
      this.hasRotationTarget = false;
      this.cameraInitialized = false;
      RotationHandler.clearSilent();
      if (this.mc.player != null) {
         this.targetYaw = this.mc.player.getYaw();
         this.targetPitch = this.mc.player.getPitch();
      }
   }

   private void setRotationTarget(Vec3d worldPos) {
      if (this.mc.player != null) {
         Vec3d eyes = this.mc.player.getCameraPosVec(RenderUtils.tickProgress());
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
         if (this.mode.isMode(AnchorMacro.Mode.SILENT)) {
            float speed = Math.min(9.5F, Math.max(1.0F, this.rotationSpeed.getValueFloat()));
            RotationHandler.setSilent(yaw, pitch, speed);
         } else if (this.mode.isMode(AnchorMacro.Mode.CAMERA)) {
            float speed = Math.min(9.5F, Math.max(1.0F, this.rotationSpeed.getValueFloat()));
            RotationHandler.setSilent(this.mc.player.getYaw(), this.mc.player.getPitch(), speed);
         }
      }
   }

   private boolean isRotationClose() {
      if (this.blatant.getValue() && this.mode.isMode(AnchorMacro.Mode.SILENT)) {
         return true;
      }

      if (this.mc.player == null) {
         return false;
      }

      float currentYaw;
      float currentPitch;
      if (this.mode.isMode(AnchorMacro.Mode.SILENT) && RotationHandler.isSilentActive()) {
         currentYaw = RotationHandler.getSilentYaw();
         currentPitch = RotationHandler.getSilentPitch();
      } else {
         currentYaw = this.mc.player.getYaw();
         currentPitch = this.mc.player.getPitch();
      }

      float yawDiff = Math.abs(MathHelper.wrapDegrees(this.targetYaw - currentYaw));
      float pitchDiff = Math.abs(this.targetPitch - currentPitch);
      return yawDiff < 5.0F && pitchDiff < 5.0F;
   }

   private Vec3d calculateMinimalAngleTarget(BlockPos pos, Direction side) {
      if (this.mc.player != null && this.mc.world != null) {
         float currentYaw = this.mode.isMode(AnchorMacro.Mode.SILENT) && RotationHandler.isSilentActive()
            ? RotationHandler.getSilentYaw()
            : this.mc.player.getYaw();
         float currentPitch = this.mode.isMode(AnchorMacro.Mode.SILENT) && RotationHandler.isSilentActive()
            ? RotationHandler.getSilentPitch()
            : this.mc.player.getPitch();
         BlockHitResult currentHit = this.rayTraceBlocks(currentYaw, currentPitch, this.range.getValue());
         if (currentHit != null && currentHit.getType() == Type.BLOCK && currentHit.getBlockPos().equals(pos)) {
            return currentHit.getPos();
         }

         Vec3d bestTarget = Vec3d.ofCenter(pos);
         double minAngleDelta = Double.MAX_VALUE;
         Box box = new Box(pos);
         double[] xSamples = new double[]{box.minX + 0.1, box.minX + 0.3, box.minX + 0.5, box.maxX - 0.3, box.maxX - 0.1};
         double[] ySamples = new double[]{box.minY + 0.1, box.minY + 0.3, box.minY + 0.5, box.maxY - 0.3, box.maxY - 0.1};
         double[] zSamples = new double[]{box.minZ + 0.1, box.minZ + 0.3, box.minZ + 0.5, box.maxZ - 0.3, box.maxZ - 0.1};
         Vec3d eyes = this.mc.player.getCameraPosVec(RenderUtils.tickProgress());

         for (double x : xSamples) {
            for (double y : ySamples) {
               for (double z : zSamples) {
                  Vec3d sample = new Vec3d(x, y, z);
                  RaycastContext clipContext = new RaycastContext(eyes, sample, ShapeType.COLLIDER, FluidHandling.NONE, this.mc.player);
                  BlockHitResult blockCheck = this.mc.world.raycast(clipContext);
                  if (blockCheck.getType() == Type.MISS || !(blockCheck.getPos().squaredDistanceTo(eyes) < sample.squaredDistanceTo(eyes) - 0.05)) {
                     double dx = sample.x - eyes.x;
                     double dy = sample.y - eyes.y;
                     double dz = sample.z - eyes.z;
                     double distXZ = Math.sqrt(dx * dx + dz * dz);
                     float yRot = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
                     float xRot = (float)(-Math.toDegrees(Math.atan2(dy, distXZ)));
                     float yDiff = Math.abs(MathHelper.wrapDegrees(yRot - currentYaw));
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
         return Vec3d.ofCenter(pos);
      }
   }

   private BlockHitResult rayTraceBlocks(float yaw, float pitch, double reach) {
      if (this.mc.player != null && this.mc.world != null) {
         Vec3d src = this.mc.player.getCameraPosVec(RenderUtils.tickProgress());
         float yawRad = (float)Math.toRadians(yaw);
         float pitchRad = (float)Math.toRadians(pitch);
         double f = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
         double g = -MathHelper.sin(pitchRad);
         double h = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);
         Vec3d end = src.add(f * reach, g * reach, h * reach);
         return this.mc.world.raycast(new RaycastContext(src, end, ShapeType.OUTLINE, FluidHandling.NONE, this.mc.player));
      } else {
         return null;
      }
   }

   private void performBlockInteraction(BlockHitResult hit) {
      if (this.mc.player != null && this.mc.interactionManager != null && hit != null) {
         if (this.mode.isMode(AnchorMacro.Mode.CAMERA)) {
            if (this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, hit).isAccepted()) {
               this.mc.player.swingHand(Hand.MAIN_HAND);
            } else {
               this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
            }
         } else {
            WorldUtils.placeBlock(hit, true);
         }
      }
   }

   private BlockHitResult getTargetBlockHitResult() {
      if (this.mc.player != null && this.mc.world != null) {
         if (this.mc.crosshairTarget instanceof BlockHitResult hitResult && hitResult.getType() == Type.BLOCK) {
            return hitResult;
         } else {
            Vec3d src = this.mc.player.getCameraPosVec(RenderUtils.tickProgress());
            Vec3d look = this.mc.player.getRotationVector();
            Vec3d end = src.add(look.multiply(this.range.getValue()));
            BlockHitResult blockRaytrace = this.mc
               .world
               .raycast(new RaycastContext(src, end, ShapeType.OUTLINE, FluidHandling.NONE, this.mc.player));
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
         BlockPos neighbor = pos.offset(dir);
         if (!this.isReplaceable(neighbor)) {
            return new BlockHitResult(
               Vec3d.ofCenter(neighbor)
                  .add(dir.getOpposite().getOffsetX() * 0.5, dir.getOpposite().getOffsetY() * 0.5, dir.getOpposite().getOffsetZ() * 0.5),
               dir.getOpposite(),
               neighbor,
               false
            );
         }
      }

      return null;
   }

   private boolean isReplaceable(BlockPos pos) {
      if (this.mc.world != null && pos != null) {
         BlockState blockState = this.mc.world.getBlockState(pos);
         return blockState.isAir()
            ? true
            : blockState.isOf(Blocks.SHORT_GRASS)
               || blockState.isOf(Blocks.TALL_GRASS)
               || blockState.isOf(Blocks.FERN)
               || blockState.isOf(Blocks.LARGE_FERN)
               || blockState.isOf(Blocks.DEAD_BUSH)
               || blockState.isOf(Blocks.VINE)
               || blockState.isOf(Blocks.FIRE)
               || blockState.isOf(Blocks.SOUL_FIRE)
               || blockState.isOf(Blocks.WATER)
               || blockState.isOf(Blocks.LAVA)
               || blockState.isOf(Blocks.SNOW)
               || blockState.isOf(Blocks.SEAGRASS)
               || blockState.isOf(Blocks.TALL_SEAGRASS)
               || blockState.isOf(Blocks.KELP)
               || blockState.isReplaceable();
      } else {
         return false;
      }
   }

   private boolean hasItem(Item item) {
      if (this.mc.player == null) {
         return false;
      }

      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getStack(i).isOf(item)) {
            return true;
         }
      }

      return this.mc.player.getOffHandStack().isOf(item);
   }

   private int findSafeSlotForExplode() {
      if (this.mc.player == null) {
         return this.totemSlot.getValueInt() - 1;
      }

      int preferredSlot = this.totemSlot.getValueInt() - 1;
      ItemStack preferredStack = this.mc.player.getInventory().getStack(preferredSlot);
      if (!preferredStack.isOf(Items.GLOWSTONE) && !preferredStack.isOf(Items.RESPAWN_ANCHOR)) {
         return preferredSlot;
      }

      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.getInventory().getStack(i);
         if (!stack.isOf(Items.GLOWSTONE) && !stack.isOf(Items.RESPAWN_ANCHOR)) {
            return i;
         }
      }

      return preferredSlot;
   }

   private boolean swapTo(Item item) {
      if (this.mc.player == null) {
         return false;
      }

      if (this.mc.player.getMainHandStack().isOf(item)) {
         return true;
      }

      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getStack(i).isOf(item)) {
            InventoryUtils.setInvSlot(i);
            return true;
         }
      }

      return false;
   }

   private boolean hasLootNearby(BlockPos anchorPos) {
      if (this.mc.world == null) {
         return false;
      }

      Box searchBox = new Box(anchorPos).expand(3.5);

      for (Entity entity : this.mc.world.getOtherEntities(null, searchBox)) {
         if (entity instanceof ItemEntity itemEntity) {
            ItemStack stack = itemEntity.getStack();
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
      SWAP_TOTEM,
      EXPLODE,
      DONE;
   }
}
