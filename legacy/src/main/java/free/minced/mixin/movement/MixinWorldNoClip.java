package free.minced.mixin.movement;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventCollision;
import free.minced.modules.impl.movement.NoClip;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * NoClip: the blocks your player's movement collides with are gathered in World's collision box search (doesBoxCollide;
 * on 1.12.2 its helper method_13689). While NoClip is on, each block state it reads for you goes through
 * EventCollision, where NoClip can turn it into air.
 */
@Mixin(World.class)
public abstract class MixinWorldNoClip {

    //? if >=1.12 {
    @WrapOperation(method = "method_13689", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/BlockState;"))
    private BlockState keyz$noClipCollision(World world, BlockPos pos, Operation<BlockState> original, @Local(argsOnly = true) Entity entity) {
        return keyz$collision(original.call(world, pos), pos, entity);
    }
    //?} else {
    /*@WrapOperation(method = "doesBoxCollide", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/BlockState;"))
    private BlockState keyz$noClipCollision(World world, BlockPos pos, Operation<BlockState> original, @Local(argsOnly = true) Entity entity) {
        return keyz$collision(original.call(world, pos), pos, entity);
    }
    *///?}

    @org.spongepowered.asm.mixin.Unique
    private static BlockState keyz$collision(BlockState state, BlockPos pos, Entity entity) {
        if (entity == null || entity != MinecraftClient.getInstance().player || NoClip.active() == null) return state;
        // the search reuses one mutable position; the event gets its own copy
        EventCollision event = new EventCollision(state, new BlockPos(pos));
        EventCollects.call(event);
        return event.getState();
    }
}
