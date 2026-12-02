package free.minced.modules.impl.misc;

import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
//? if >=1.12
import net.minecraft.block.ShulkerBoxBlock;

/**
 * Right clicks on containers, workstations, note blocks, jukeboxes, fences and gates do nothing (so you use your item
 * instead). The hook is free.minced.mixin.misc.MixinClientPlayerInteractionManager.
 */
@ModuleDescriptor(name = "NoInteract", category = ModuleCategory.MISC)
public class NoInteract extends Module {

    /** Should a right click on this block be skipped? */
    public static boolean skips(Block block) {
        if (block == null || !MiscHooks.enabled(NoInteract.class)) return false;
        //? if >=1.12 {
        if (block instanceof ShulkerBoxBlock) return true; // shulker boxes are 1.11+
        //?}
        return block == Blocks.CHEST
                || block == Blocks.TRAPPED_CHEST
                || block == Blocks.FURNACE
                || block == Blocks.LIT_FURNACE // a burning furnace is its own block before 1.13
                || block == Blocks.ANVIL
                || block == Blocks.CRAFTING_TABLE
                || block == Blocks.HOPPER
                || block == Blocks.JUKEBOX
                || block == Blocks.NOTEBLOCK
                || block == Blocks.ENDERCHEST
                || block == Blocks.DISPENSER
                || block == Blocks.DROPPER
                || block instanceof FenceBlock
                || block instanceof FenceGateBlock;
    }
}
