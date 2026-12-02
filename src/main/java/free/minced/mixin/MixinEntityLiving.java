package free.minced.mixin;

import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.ElytraFixEvent;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.modules.impl.combat.BackTrack;
import free.minced.modules.impl.render.SwingAnimations;
import free.minced.primary.game.MobilityHandler;
import free.minced.systems.helpers.IEntityLiving;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(LivingEntity.class)
public class MixinEntityLiving implements IEntityLiving {

    @Unique
    double prevServerX, prevServerY, prevServerZ;

    @Unique
    private final ArrayList<BackTrack.Position> backtrack = new ArrayList<>();

    @Inject(method = "tick", at = {@At("RETURN")})
    private void onTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        prevServerX = self.getX();
        prevServerY = self.getY();
        prevServerZ = self.getZ();
        try {
            // not for yourself: BackTrack only trims other entities' history, so yours grew forever
            if (self != Minecraft.getInstance().player && Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled()) {
                backtrack.add(new BackTrack.Position(new Vec3(self.getX(), self.getY(), self.getZ()), System.currentTimeMillis()));
            }
        } catch (Exception ignored) {
        }
    }

    //? if >=26.3 {
    /*@Inject(method = "getModifiedSwingDuration", at = {@At("HEAD")}, cancellable = true)
    *///?} else
    @Inject(method = "getCurrentSwingDuration", at = {@At("HEAD")}, cancellable = true)
    private void getArmSwingAnimationEnd(final CallbackInfoReturnable<Integer> info) {
        if (Minced.getInstance().getModuleHandler().get(SwingAnimations.class).isEnabled() && Minced.getInstance().getModuleHandler().get(SwingAnimations.class).slowAnimation.isEnabled())
            info.setReturnValue(Minced.getInstance().getModuleHandler().get(SwingAnimations.class).slowAnimationSpeed.getValue().intValue());
    }

    // Elytra flight math: updateFallFlyingMovement() from 1.21.2, travel() before
    //? if >=1.21.2 {
    @Redirect(method = "updateFallFlyingMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getXRot()F"))
    //?} else
    /*@Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getXRot()F"))*/
    private float hookModifyFallFlyingPitch(LivingEntity instance) {
        if ((Object) this != Minecraft.getInstance().player ||
                !Minced.getInstance().getModuleHandler().get(AttackAura.class).isEnabled()) {
            return instance.getXRot();
        }

        ElytraFixEvent event = new ElytraFixEvent(Minecraft.getInstance().player.getYRot(), Minecraft.getInstance().player.getXRot());
        EventCollects.call(event);


        return event.getPitch();
    }

    //? if >=1.21.2 {
    @Redirect(method = "updateFallFlyingMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    //?} else
    /*@Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))*/
    private Vec3 hookModifyFallFlyingRotationVector(LivingEntity original) {
        if ((Object) this != Minecraft.getInstance().player ||
                !Minced.getInstance().getModuleHandler().get(AttackAura.class).isEnabled()) {
            return original.getLookAngle();
        }

        ElytraFixEvent event = new ElytraFixEvent(Minecraft.getInstance().player.getYRot(), Minecraft.getInstance().player.getXRot());
        EventCollects.call(event);

        Vec3 vec31 = MobilityHandler.getRotationVector(event.getPitch(), event.getYaw());

        return vec31;
    }

    @Override
    public double getPrevServerX() {
        return prevServerX;
    }

    @Override
    public double getPrevServerY() {
        return prevServerY;
    }

    @Override
    public double getPrevServerZ() {
        return prevServerZ;
    }

    @Override
    public List<BackTrack.Position> getBackTrack() {
        return backtrack;
    }
}
