package free.minced.mixin;
import free.minced.Minced;
import free.minced.modules.impl.misc.Optimization;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.particle.WaterDropParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public class MixinParticleManager {
    @Inject(at = @At("HEAD"), method = "add(Lnet/minecraft/client/particle/Particle;)V", cancellable = true)
    public void addParticleHook(Particle p, CallbackInfo e) {
        Optimization optimization = Minced.getInstance().getModuleHandler().get(Optimization.class);

        if (!optimization.isEnabled()) {
            return;
        }

        if (!optimization.getLimits().get("Particles").isEnabled()) {
            return;
        }

        if (!optimization.getAllParticles().isEnabled()) {

            if (p instanceof WaterDropParticle) {
                e.cancel();
            }

            if (p instanceof HugeExplosionParticle) {
                e.cancel();
            }

            if (p instanceof CampfireSmokeParticle) {
                e.cancel();
            }

            if (p instanceof TerrainParticle) {
                e.cancel();
            }

            if ((p instanceof FireworkParticles.Starter || p instanceof FireworkParticles.OverlayParticle)) {
                e.cancel();
            }
        } else {
            e.cancel();
        }
    }
}