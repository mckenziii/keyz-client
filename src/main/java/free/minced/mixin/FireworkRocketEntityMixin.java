package free.minced.mixin;

import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.ElytraFixEvent;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.primary.game.MobilityHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FireworkRocketEntity.class)
public class FireworkRocketEntityMixin {

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    public Vec3 tick(LivingEntity instance) {

        if (instance != Minecraft.getInstance().player ||
                !Minced.getInstance().getModuleHandler().get(AttackAura.class).isEnabled()) {
            return instance.getLookAngle();
        }


        ElytraFixEvent event = new ElytraFixEvent(instance.getYRot(), instance.getXRot());
        EventCollects.call(event);


        return MobilityHandler.getRotationVector(event.getPitch(), event.getYaw());
    }

}