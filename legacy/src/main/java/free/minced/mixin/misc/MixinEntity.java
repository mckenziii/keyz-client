package free.minced.mixin.misc;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import free.minced.modules.impl.misc.MiscHooks;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class MixinEntity {
    /**
     * NoPush "Entities": entities bumping into you don't push you. pushAwayFrom pushes both entities apart (each
     * one's addVelocity); the push on you is dropped, whichever of the two the game calls it on.
     */
    @WrapWithCondition(method = "pushAwayFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
    private boolean keyz$noEntityPush(Entity pushed, double x, double y, double z) {
        return !MiscHooks.noPush(pushed, "Entities");
    }
}
