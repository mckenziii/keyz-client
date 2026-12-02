package free.minced.mixin.movement;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import free.minced.modules.impl.movement.AutoSprint;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AutoSprint's Keep Sprint: a knockback hit slows the attacker to 60% and stops their sprint
 * ({@code velocityX *= 0.6; velocityZ *= 0.6; setSprinting(false)} in attack). For you, while Keep Sprint is on,
 * both are undone: the sprint stop is skipped and the speed from before the hit is put back.
 */
@Mixin(PlayerEntity.class)
public abstract class MixinPlayerEntityKeepSprint {
    @Unique
    private double keyz$attackVelocityX, keyz$attackVelocityZ;

    @Inject(method = "attack", at = @At("HEAD"))
    private void keyz$rememberVelocity(Entity target, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        keyz$attackVelocityX = self.velocityX;
        keyz$attackVelocityZ = self.velocityZ;
    }

    @WrapWithCondition(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;setSprinting(Z)V"))
    private boolean keyz$keepSprint(PlayerEntity player, boolean sprinting) {
        if (player != MinecraftClient.getInstance().player || !AutoSprint.keepSprintActive()) return true;
        player.velocityX = keyz$attackVelocityX;
        player.velocityZ = keyz$attackVelocityZ;
        return false;
    }
}
