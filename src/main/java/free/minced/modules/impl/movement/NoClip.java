package free.minced.modules.impl.movement;

import free.minced.compat.Compat;

import free.minced.events.Event;
import free.minced.events.impl.mobility.EventBreakBlock;
import free.minced.events.impl.mobility.EventCollision;
import free.minced.events.impl.player.EventSync;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.game.InventoryHandler;
import free.minced.primary.game.MobilityHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;

import static free.minced.primary.game.InventoryHandler.getTool;

@ModuleDescriptor(name = "NoClip", category = ModuleCategory.MOVEMENT)
public class NoClip extends Module {
    public final ModeSetting mode = new ModeSetting("Mode", this, "None", "None", "Matrix");
    public final BooleanSetting noCrawling = new BooleanSetting("No Crawling", this, false, () -> !mode.is("Matrix"));

    public final BooleanSetting silent = new BooleanSetting("Silent", this, false, () -> !mode.is("Matrix"));
    public final BooleanSetting waitBreak = new BooleanSetting("Wait Break", this, false, () -> !mode.is("Matrix"));

    public int clipTimer;

    @Override
    public void onEvent(Event event) {
        if (IHolder.fullNullCheck()) {
            return;
        }

        if (event instanceof EventCollision e) {
            BlockPos playerPos = BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ());

            if (canNoClip() && playerInsideBlock()) {
                if (!e.getPos().equals(playerPos.below()) || mc.options.keyShift.isDown()) {
                    e.setState(Blocks.AIR.defaultBlockState());
                }
            }
        }
        if (event instanceof EventSync e) {
            if (clipTimer > 0) clipTimer--;
            // "No Crawling" on = stand up (it was inverted, so NoClip stopped you crawling unless you ticked it)
            if (mode.is("Matrix") && noCrawling.isEnabled() && mc.player.isVisuallyCrawling()) {
                mc.player.setPose(Pose.STANDING);
            }
            if (mode.is("Matrix") && (mc.player.horizontalCollision || playerInsideBlock()) && !mc.player.isUnderWater() && !mc.player.isInLava()) {
                double[] dir = MobilityHandler.forward(0.5);

                BlockPos blockToBreak = null;

                if (mc.options.keyJump.isDown()) {
                    blockToBreak = BlockPos.containing(mc.player.getX() + dir[0], mc.player.getY() + 2, mc.player.getZ() + dir[1]);
                } else if (mc.options.keyShift.isDown()) {
                    blockToBreak = BlockPos.containing(mc.player.getX() + dir[0], mc.player.getY() - 1, mc.player.getZ() + dir[1]);
                } else if (MobilityHandler.isMoving()) {
                    blockToBreak = BlockPos.containing(mc.player.getX() + dir[0], mc.player.getY(), mc.player.getZ() + dir[1]);
                }

                if (blockToBreak == null) return;
                int best_tool = getTool(blockToBreak);
                if (best_tool == -1) return;

                int prevItem = Compat.selectedSlot(mc.player.getInventory());


                InventoryHandler.switchTo(best_tool);

                mc.gameMode.continueDestroyBlock(blockToBreak, mc.player.getDirection());
                free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);

                if (silent.isEnabled()) {
                    InventoryHandler.switchTo(prevItem);
                }
            }
        }
        if (event instanceof EventBreakBlock e) {
            clipTimer = 3;
        }
    }

    @Override
    public void onEnable() {
        clipTimer = 0;
        super.onEnable();
    }

    public boolean canNoClip() {
        if (mode.is("None")) return true;
        if (!waitBreak.isEnabled()) return true;
        return clipTimer != 0;
    }

    public boolean playerInsideBlock() {
        return !mc.level.isEmptyBlock(BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
    }

}
