package free.minced.modules.impl.misc;

import free.minced.compat.Compat;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;

@ModuleDescriptor(name = "AutoTool", category = ModuleCategory.MISC)
public class AutoTool extends Module {

    private int previousSlot = -1;

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {

            if (isNull() || mc.player.abilities.creativeMode) {
                previousSlot = -1;
                return;
            }

            if (mc.interactionManager.isBreakingBlock() && previousSlot == -1) {
                previousSlot = Compat.selectedSlot(mc.player.getInventory());
            }

            if (mc.interactionManager.isBreakingBlock()) {
                int toolSlot = findOptimalTool();
                if (toolSlot != -1) {
                    Compat.setSelectedSlot(mc.player.getInventory(), toolSlot);
                }
            } else {
                if (previousSlot != -1) {
                    Compat.setSelectedSlot(mc.player.getInventory(), previousSlot);
                    previousSlot = -1;
                }
            }
        }
    }

    private int findOptimalTool() {
        if (isNull()) return 0;

        // old Minecraft has one hit result class: the crosshair is on a block when its type is BLOCK
        BlockHitResult hit = mc.result;
        if (hit != null && hit.type == BlockHitResult.Type.BLOCK && hit.getBlockPos() != null) {
            Block block = mc.world.getBlockState(hit.getBlockPos()).getBlock();
            return findTool(block);
        }
        return -1;

    }

    private int findTool(Block block) {
        int bestSlot = -1;
        float bestSpeed = 1.0f;

        for (int i = 0; i < 9; i++) {
            float speed = getMiningSpeed(i, block);

            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = i;
            }
        }
        return bestSlot;
    }

    private float getMiningSpeed(int slot, Block block) {
        if (isNull()) return 0.0f;
        ItemStack stack = mc.player.getInventory().getStack(slot);
        if (Compat.isEmpty(stack)) return 1.0f; // bare hand (1.8.9 keeps empty slots as null)
        //? if >=1.12 {
        return stack.getBlockBreakingSpeed(block.getDefaultState());
        //?} else
        /*return stack.getMiningSpeedMultiplier(block);*/
    }

    private boolean isNull() {
        return mc.player == null || mc.world == null || mc.interactionManager == null;
    }

    @Override
    public void onDisable() {
        previousSlot = -1;
        super.onDisable();
    }
}
