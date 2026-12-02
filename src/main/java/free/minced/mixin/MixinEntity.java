package free.minced.mixin;

import free.minced.framework.interfaces.InterfaceScreen;
import free.minced.modules.impl.combat.HitBox;
import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventFixVelocity;
import free.minced.modules.impl.misc.NoPush;
import free.minced.primary.IHolder;
import free.minced.primary.UnknownModuleException;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import static free.minced.primary.IHolder.mc;

@Mixin(Entity.class)
public abstract class MixinEntity  {
    @Shadow
    private AABB bb;

    @ModifyArgs(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;push(DDD)V"))
    public void pushAwayFromHook(Args args) {

        //Condition '...' is always 'false' is a lie!!! do not delete
        if ((Object) this == mc.player &&
                Minced.getInstance().getModuleHandler().get(NoPush.class).isEnabled() &&
                Minced.getInstance().getModuleHandler().get(NoPush.class).getRemoveFrom().get("Entities").isEnabled()) {
            args.set(0, 0.);
            args.set(1, 0.);
            args.set(2, 0.);
        }
    }
    @Inject(method = "getBoundingBox", at = {@At("HEAD")}, cancellable = true)
    public final void getBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if (mc == null || mc.screen instanceof InterfaceScreen || mc.player == null || mc.isLocalServer()) return;
        HitBox hitBox;
        try {
            hitBox = Minced.getInstance().getModuleHandler().get(HitBox.class);
        } catch (UnknownModuleException ignored) {
            return;
        }
        if (mc.screen instanceof InterfaceScreen || (mc.player==null||mc.isLocalServer()) || hitBox == null) return;// я хуй знает из за чего крашит
        if (hitBox.isEnabled() && mc != null && mc.player != null && ((Entity) (Object) this).getId() != mc.player.getId()) {// поэтому напихал кучу проверок
            cir.setReturnValue(new AABB(this.bb.minX - hitBox.size.getValue().floatValue() / 2f, this.bb.minY, this.bb.minZ - hitBox.size.getValue().floatValue() / 2f, this.bb.maxX + hitBox.size.getValue().floatValue() / 2f, this.bb.maxY, this.bb.maxZ + hitBox.size.getValue().floatValue() / 2f));
        }
    }
    @Inject(method = "moveRelative", at = {@At("HEAD")}, cancellable = true)
    public void updateVelocityHook(float speed, Vec3 movementInput, CallbackInfo ci) {
        if ((Object) this == mc.player) {
            ci.cancel();
            EventFixVelocity event = new EventFixVelocity(movementInput, speed, mc.player.getYRot(), movementInputToVelocityC(movementInput, speed, mc.player.getYRot()));
            EventCollects.call(event);
            mc.player.setDeltaMovement(mc.player.getDeltaMovement().add(event.getVelocity()));
        }
    }

    @Unique
    private static Vec3 movementInputToVelocityC(Vec3 movementInput, float speed, float yaw) {
        double d = movementInput.lengthSqr();
        if (d < 1.0E-7) {
            return Vec3.ZERO;
        }
        Vec3 vec3d = (d > 1.0 ? movementInput.normalize() : movementInput).scale(speed);
        float f = Mth.sin(yaw * ((float) Math.PI / 180));
        float g = Mth.cos(yaw * ((float) Math.PI / 180));
        return new Vec3(vec3d.x * (double) g - vec3d.z * (double) f, vec3d.y, vec3d.z * (double) g + vec3d.x * (double) f);
    }
}
