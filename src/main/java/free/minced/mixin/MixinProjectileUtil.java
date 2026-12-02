package free.minced.mixin;

import free.minced.Minced;
import free.minced.mixin.accesors.ILivingEntity;
import free.minced.modules.impl.combat.BackTrack;
import free.minced.systems.SharedClass;
import free.minced.systems.helpers.IEntityLiving;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

@Mixin(ProjectileUtil.class)
public class MixinProjectileUtil {

    @Inject(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;", at = @At("HEAD"), cancellable = true)
    private static void raycast(Entity entity, Vec3 min, Vec3 max, AABB box, Predicate<Entity> predicate, double maxDistance, CallbackInfoReturnable<EntityHitResult> cir) {
        cir.cancel();
        EntityHitResult result = SharedClass.getEntityHitResult(entity, min, max, box, predicate, maxDistance);
        cir.setReturnValue(result);
    }

  /*  @Inject(
            at = @At("HEAD"),
            method = "raycast",
            cancellable = true
    )
    private static void beforeGetEntityHitResult(
            final Entity entity, final Vec3 vec3, final Vec3 vec32, final Box Box, final Predicate<Entity> predicate,
            final double d, final CallbackInfoReturnable<@Nullable EntityHitResult> cir) {

        if (!VSGameUtilsKt.getShipsIntersecting(entity.level, Box).iterator().hasNext()) {
            return;
        }

        cir.setReturnValue(RaycastUtilsKt.raytraceEntities(entity.level, entity, vec3, vec32, Box, predicate, d));
    }
*/
}