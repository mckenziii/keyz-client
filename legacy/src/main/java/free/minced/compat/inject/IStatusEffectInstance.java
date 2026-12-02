package free.minced.compat.inject;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;

/** Modern Minecraft's StatusEffectInstance methods on old Minecraft (see {@link IEntity}). */
public interface IStatusEffectInstance {
    default StatusEffectInstance keyz$instance() {
        return (StatusEffectInstance) (Object) this;
    }

    default StatusEffect getEffectType() {
        //? if >=1.12 {
        return keyz$instance().getStatusEffect();
        //?} else
        /*return StatusEffect.STATUS_EFFECTS[keyz$instance().getEffectId()];*/
    }

    default boolean isInfinite() { return false; }
}
