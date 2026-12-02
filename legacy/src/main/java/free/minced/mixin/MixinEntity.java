package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventFixVelocity;
import free.minced.events.impl.mobility.EventMove;
import free.minced.primary.IHolder;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The local player's input-to-velocity step (EventFixVelocity), and on 1.8.9 its movement (EventMove). */
@Mixin(Entity.class)
public abstract class MixinEntity {
    @Unique
    private static boolean keyz$moving;

    /** Vanilla's input-to-velocity, rotated by yaw (the same maths on every version). */
    @Unique
    private static Vec3d keyz$inputToVelocity(Vec3d input, float speed, float yaw) {
        double d = input.x * input.x + input.y * input.y + input.z * input.z;
        if (d < 1.0E-7) return new Vec3d(0, 0, 0);
        double scale = (d > 1.0 ? 1.0 / Math.sqrt(d) : 1.0) * speed;
        double x = input.x * scale, y = input.y * scale, z = input.z * scale;
        float sin = MathHelper.sin(yaw * ((float) Math.PI / 180F));
        float cos = MathHelper.cos(yaw * ((float) Math.PI / 180F));
        return new Vec3d(x * cos - z * sin, y, z * cos + x * sin);
    }

    @Unique
    private void keyz$applyVelocity(float sideways, float upward, float forward, float speed, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self != IHolder.mc.player) return;
        ci.cancel();
        Vec3d input = new Vec3d(sideways, upward, forward);
        EventFixVelocity event = new EventFixVelocity(input, speed, self.yaw, keyz$inputToVelocity(input, speed, self.yaw));
        EventCollects.call(event);
        Vec3d v = event.getVelocity();
        self.velocityX += v.x;
        self.velocityY += v.y;
        self.velocityZ += v.z;
    }

    //? if >=1.12 {
    @Inject(method = "method_2492", at = @At("HEAD"), cancellable = true)
    private void keyz$updateVelocity(float sideways, float upward, float forward, float speed, CallbackInfo ci) {
        keyz$applyVelocity(sideways, upward, forward, speed, ci);
    }
    //?} else {
    /*@Inject(method = "updateVelocity", at = @At("HEAD"), cancellable = true)
    private void keyz$updateVelocity(float sideways, float forward, float speed, CallbackInfo ci) {
        keyz$applyVelocity(sideways, 0.0F, forward, speed, ci);
    }

    // 1.8.9's player has no move() of its own: EventMove comes from Entity.move for the local player
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void keyz$move(double x, double y, double z, CallbackInfo ci) {
        if (keyz$moving || IHolder.mc.player != (Object) this) return;
        EventMove event = new EventMove(x, y, z);
        EventCollects.call(event);
        if (event.isCancel()) {
            keyz$moving = true;
            try {
                ((Entity) (Object) this).move(event.getX(), event.getY(), event.getZ());
            } finally {
                keyz$moving = false;
            }
            ci.cancel();
        }
    }
    *///?}
}
