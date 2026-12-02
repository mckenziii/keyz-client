package free.minced.mixin.combat;

import free.minced.modules.impl.combat.BackTrack;
import free.minced.systems.helpers.IEntityLiving;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
//? if >=1.12 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.primary.game.MobilityHandler;
import org.objectweb.asm.Opcodes;
//?}

/**
 * Every living entity's position history for BackTrack (and the last tick's position for AttackAura's Resolver),
 * and on 1.12.2 AttackAura's elytra fix: gliding steers by the aura's rotation instead of your camera's.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntityBackTrack implements IEntityLiving {

    @Unique
    private double keyz$prevServerX, keyz$prevServerY, keyz$prevServerZ;

    @Unique
    private final ArrayList<BackTrack.Position> keyz$backTrack = new ArrayList<>();

    @Inject(method = "tick", at = @At("RETURN"))
    private void keyz$recordPosition(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        keyz$prevServerX = self.x;
        keyz$prevServerY = self.y;
        keyz$prevServerZ = self.z;
        // other entities in the client's world only: BackTrack only trims those lists (yours would grow forever,
        // and so would singleplayer's server-side copies)
        if (self.world != null && self.world.isClient && self != MinecraftClient.getInstance().player && BackTrack.active()) {
            keyz$backTrack.add(new BackTrack.Position(new Vec3d(self.x, self.y, self.z), System.currentTimeMillis()));
        }
    }

    @Override
    public double getPrevServerX() {
        return keyz$prevServerX;
    }

    @Override
    public double getPrevServerY() {
        return keyz$prevServerY;
    }

    @Override
    public double getPrevServerZ() {
        return keyz$prevServerZ;
    }

    @Override
    public List<BackTrack.Position> getBackTrack() {
        return keyz$backTrack;
    }

    // elytra gliding (in travel, method_2657 on 1.12.2) reads the look vector and the pitch
    //? if >=1.12 {
    @WrapOperation(method = "method_2657", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getRotation()Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d keyz$elytraLook(LivingEntity self, Operation<Vec3d> original) {
        float[] rotation = AttackAura.elytraRotation(self);
        return rotation == null ? original.call(self) : MobilityHandler.getRotationVector(rotation[1], rotation[0]);
    }

    @ModifyExpressionValue(method = "method_2657", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/LivingEntity;pitch:F", opcode = Opcodes.GETFIELD))
    private float keyz$elytraPitch(float pitch) {
        float[] rotation = AttackAura.elytraRotation((LivingEntity) (Object) this);
        return rotation == null ? pitch : rotation[1];
    }
    //?}
}
