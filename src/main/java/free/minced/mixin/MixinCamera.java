package free.minced.mixin;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.modules.impl.misc.FreeCam;
import free.minced.modules.impl.movement.Flight;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import static free.minced.primary.IHolder.mc;

@Mixin(Camera.class)
public abstract class MixinCamera {
    @Shadow
    private boolean detached;
    
    //? if >=26.1 {
    /*@ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V"))
    *///?} else
    @ModifyArgs(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V"))
    private void setPosHook(Args args) {
        if (Minced.getInstance().getModuleHandler().get(FreeCam.class).isEnabled())
            args.setAll(Minced.getInstance().getModuleHandler().get(FreeCam.class).getFakeX(), Minced.getInstance().getModuleHandler().get(FreeCam.class).getFakeY(), Minced.getInstance().getModuleHandler().get(FreeCam.class).getFakeZ());
        
        Flight flight = Minced.getInstance().getModuleHandler().get(Flight.class);
        if (flight.shouldFixElytra()) {
            if (mc.player != null) {
                args.set(1, flight.getFakeY() + mc.player.getEyeHeight(Pose.STANDING));
            }
        }
    }
    //? if >=26.1 {
    /*@Inject(method = "alignWithEntity", at = @At("TAIL"))
    *///?} else
    @Inject(method = "setup", at = @At("TAIL"))
    // no target parameters: setup's first one is a Level from 1.21.11, a BlockGetter before
    private void updateHook(CallbackInfo ci) {
        if (Minced.getInstance().getModuleHandler().get(FreeCam.class).isEnabled()) {
            this.detached = true;
        }
    }

    //? if >=26.1 {
    /*@ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
    *///?} else
    @ModifyArgs(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
    private void setRotationHook(Args args) {
        if (Minced.getInstance().getModuleHandler().get(FreeCam.class).isEnabled())
            args.setAll(Minced.getInstance().getModuleHandler().get(FreeCam.class).getFakeYaw(), Minced.getInstance().getModuleHandler().get(FreeCam.class).getFakePitch());
    }



    // ---- Crystal PvP: camera follows the silent rotation of AnchorMacro / SafeAnchor (ported from Respect)

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "setRotation", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float crystalSilentYaw(float yaw) {
        if (!free.minced.crystal.rotation.RotationHandler.isSilentActive()) return yaw;
        return net.minecraft.util.Mth.lerp(Compat.partialTick(true),
                free.minced.crystal.rotation.RotationHandler.getPrevRenderYaw(), free.minced.crystal.rotation.RotationHandler.getRenderYaw());
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "setRotation", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private float crystalSilentPitch(float pitch) {
        if (!free.minced.crystal.rotation.RotationHandler.isSilentActive()) return pitch;
        return net.minecraft.util.Mth.lerp(Compat.partialTick(true),
                free.minced.crystal.rotation.RotationHandler.getPrevRenderPitch(), free.minced.crystal.rotation.RotationHandler.getRenderPitch());
    }
}
