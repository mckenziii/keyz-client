package free.minced.modules.impl.misc;

import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import net.minecraft.client.particle.BlockDustParticle;
import net.minecraft.client.particle.FireworksSparkParticle;
import net.minecraft.client.particle.LargeExplosionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.RainSplashParticle;

/**
 * Less to draw: dropped item stacks as one item, and fewer (or no) particles. The hooks are in free.minced.mixin.misc
 * (MixinItemEntityRenderer, MixinParticleManager).
 */
// wip
@ModuleDescriptor(name = "Optimization", category = ModuleCategory.MISC)
public class Optimization extends Module {
    private final MultiBoxSetting limits = new MultiBoxSetting("Limits", this, "Dropped Items", "Particles");
    private final BooleanSetting allParticles = new BooleanSetting("All Particles", this, false);

    public MultiBoxSetting getLimits() {
        return this.limits;
    }

    public BooleanSetting getAllParticles() {
        return this.allParticles;
    }

    /** Draw each dropped stack as a single item instead of up to five? */
    public static boolean singleDroppedItems() {
        Optimization optimization = MiscHooks.optimization();
        return optimization != null && optimization.isEnabled() && optimization.limits.get("Dropped Items").isEnabled();
    }

    /**
     * Should this particle not be added? With "Particles" on: rain splashes, big explosions, block break dust and
     * fireworks, or every particle with "All Particles" (campfire smoke, also skipped on new versions, is 1.14+).
     */
    public static boolean skipsParticle(Particle particle) {
        Optimization optimization = MiscHooks.optimization();
        if (optimization == null || !optimization.isEnabled() || !optimization.limits.get("Particles").isEnabled()) return false;
        if (optimization.allParticles.isEnabled()) return true;
        return particle instanceof RainSplashParticle
                || particle instanceof LargeExplosionParticle
                || particle instanceof BlockDustParticle
                || particle instanceof FireworksSparkParticle.FireworkParticle
                || particle instanceof FireworksSparkParticle.Flash;
    }
}
