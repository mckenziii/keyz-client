package free.minced.mixin.combat;

import net.minecraft.entity.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.12 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.primary.game.MobilityHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.injection.At;
//?}

/**
 * AttackAura's elytra fix for firework boosts: a rocket pushes you along the aura's rotation instead of your
 * camera's. Elytra boosting is 1.11+, so this mixin does nothing on 1.8.9.
 */
@Mixin(FireworkRocketEntity.class)
public abstract class MixinFireworkRocketElytra {

    //? if >=1.12 {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getRotation()Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d keyz$boostDirection(LivingEntity shooter, Operation<Vec3d> original) {
        float[] rotation = AttackAura.elytraRotation(shooter);
        return rotation == null ? original.call(shooter) : MobilityHandler.getRotationVector(rotation[1], rotation[0]);
    }
    //?}
}
