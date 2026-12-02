package free.minced.mixin.combat;

import free.minced.modules.impl.combat.HitBox;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HitBox: other living entities' boxes are wider by the Size setting (half on each side), so the crosshair and the
 * aura's ray casts hit them more easily. Only client-side entities (singleplayer's server copies keep their real
 * boxes) and never your own.
 */
@Mixin(Entity.class)
public abstract class MixinEntityHitBox {

    @Inject(method = "getBoundingBox", at = @At("RETURN"), cancellable = true)
    private void keyz$hitBox(CallbackInfoReturnable<Box> cir) {
        float size = HitBox.activeSize();
        if (size <= 0.0F) return;
        Entity self = (Entity) (Object) this;
        if (!(self instanceof LivingEntity) || self.world == null || !self.world.isClient) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || self == mc.player) return;
        Box box = cir.getReturnValue();
        if (box == null) return;
        double half = size / 2.0;
        cir.setReturnValue(new Box(box.minX - half, box.minY, box.minZ - half, box.maxX + half, box.maxY, box.maxZ + half));
    }
}
