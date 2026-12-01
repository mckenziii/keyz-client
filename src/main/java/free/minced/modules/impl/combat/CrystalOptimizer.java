package free.minced.modules.impl.combat;

import free.minced.Minced;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;

/**
 * Removes an end crystal on your screen the moment you hit it, instead of waiting for the server to say it's gone.
 * The spot frees up straight away, so you can place the next crystal sooner (with your clicks or AutoCrystal).
 */
@ModuleDescriptor(name = "CrystalOptimizer", category = ModuleCategory.COMBAT)
public class CrystalOptimizer extends Module {

    private static CrystalOptimizer instance;

    /** Called by the attackEntity hook after the attack packet has gone out. */
    public static void onAttack(Entity target) {
        if (!(target instanceof EndCrystalEntity crystal) || mc.world == null || mc.player == null) return;
        if (instance == null) instance = Minced.getInstance().getModuleHandler().get(CrystalOptimizer.class);
        if (!instance.isEnabled() || !crystal.isAlive()) return;
        // only crystals you can actually reach, so a hit the server ignores doesn't leave a hidden crystal behind
        if (mc.player.getEyePos().distanceTo(crystal.getBoundingBox().getCenter()) > mc.player.getEntityInteractionRange() + 1.0) return;
        mc.world.removeEntity(crystal.getId(), Entity.RemovalReason.KILLED);
    }
}
