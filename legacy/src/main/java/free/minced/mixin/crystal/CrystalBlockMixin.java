package free.minced.mixin.crystal;

import free.minced.events.EventCollects;
import free.minced.events.impl.input.EventObsidianPlace;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fires EventObsidianPlace when obsidian is placed in the client's world. */
@Mixin(Block.class)
public abstract class CrystalBlockMixin {
    @Inject(method = "onPlaced", at = @At("HEAD"))
    private void keyz$obsidianPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack, CallbackInfo ci) {
        // the integrated server places it too: only the client's placement is an event (and only on the client thread)
        if (world.isClient && state.getBlock() == Blocks.OBSIDIAN) {
            EventCollects.call(new EventObsidianPlace(pos));
        }
    }
}
