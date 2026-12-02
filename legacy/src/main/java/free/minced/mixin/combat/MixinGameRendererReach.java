package free.minced.mixin.combat;

import free.minced.modules.impl.combat.Reach;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Reach ("Players"): the crosshair pick drops entity hits further than 3 blocks (both 3.0s in updateTargetedEntity:
 * "is the reach over 3" and "is the hit further than 3"); they become the Range setting.
 */
@Mixin(GameRenderer.class)
public abstract class MixinGameRendererReach {

    @ModifyConstant(method = "updateTargetedEntity", constant = @Constant(doubleValue = 3.0))
    private double keyz$entityReach(double vanilla) {
        Reach reach = Reach.active();
        return reach != null && reach.getPlayers() ? reach.getRange() : vanilla;
    }
}
