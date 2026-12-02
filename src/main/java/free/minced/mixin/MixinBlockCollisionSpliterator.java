package free.minced.mixin;

import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventCollision;
import free.minced.modules.impl.movement.NoClip;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import static free.minced.primary.IHolder.mc;

@Mixin(value = BlockCollisions.class)
public abstract class MixinBlockCollisionSpliterator {

    @Redirect(method = "computeNext", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState computeNextHook(BlockGetter instance, BlockPos blockPos) {
        if ((mc.player == null || mc.isLocalServer()) || Minced.getInstance().getModuleHandler().get(NoClip.class) == null || !Minced.getInstance().getModuleHandler().get(NoClip.class).isEnabled()) {
            return instance.getBlockState(blockPos);
        }

        EventCollision event = new EventCollision(instance.getBlockState(blockPos), blockPos);
        EventCollects.call(event);
        return event.getState();
    }
}

