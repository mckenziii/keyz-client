package free.minced.compat.inject;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
//? if >=1.12 {
import net.minecraft.util.Hand;
//?}

/** Modern Minecraft's LivingEntity methods on old Minecraft (see {@link IEntity}). */
public interface ILivingEntity {
    default LivingEntity keyz$living() {
        return (LivingEntity) (Object) this;
    }

    default float getAbsorptionAmount() { return keyz$living().getAbsorption(); }
    default int getArmor() { return keyz$living().getArmorProtectionValue(); }
    default boolean isDead() { return keyz$living().getHealth() <= 0.0F; }
    default float getBodyYaw() { return keyz$living().bodyYaw; }
    default void setBodyYaw(float yaw) { keyz$living().bodyYaw = yaw; }
    default float getHeadYaw() { return keyz$living().headYaw; }

    /** An attribute's value, 0 if this entity hasn't got it. */
    default double getAttributeValue(EntityAttribute attribute) {
        EntityAttributeInstance instance = keyz$living().initializeAttribute(attribute);
        return instance == null ? 0.0 : instance.getValue();
    }

    /** The entity's instance of an effect, null if it hasn't got it (or the effect doesn't exist on this version). */
    default StatusEffectInstance getStatusEffect(StatusEffect effect) { return effect == null ? null : keyz$living().getEffectInstance(effect); }

    default Map<StatusEffect, StatusEffectInstance> getActiveStatusEffects() {
        //? if >=1.12 {
        return keyz$living().getStatusEffects();
        //?} else {
        /*Map<StatusEffect, StatusEffectInstance> effects = new HashMap<>();
        for (StatusEffectInstance instance : keyz$living().getStatusEffectInstances()) {
            effects.put(StatusEffect.STATUS_EFFECTS[instance.getEffectId()], instance);
        }
        return effects;
        *///?}
    }

    // Using items: 1.9+ tracks it on every living entity, 1.8 only on players.

    default boolean isUsingItem() {
        //? if >=1.12 {
        return keyz$living().method_13061();
        //?} else
        /*return keyz$living() instanceof PlayerEntity && ((PlayerEntity) keyz$living()).isUsingItem();*/
    }

    /** The item being used (eaten, drawn, blocked with), empty if none. */
    default ItemStack getActiveItem() {
        //? if >=1.12 {
        return keyz$living().method_13064();
        //?} else
        /*return keyz$living() instanceof PlayerEntity ? ((PlayerEntity) keyz$living()).getUsedItem() : null;*/
    }

    /** Ticks the current use has left. */
    default int getItemUseTimeLeft() {
        //? if >=1.12 {
        return keyz$living().method_13065();
        //?} else
        /*return keyz$living() instanceof PlayerEntity ? ((PlayerEntity) keyz$living()).getItemUseTicks() : 0;*/
    }

    /** Ticks the current use has gone on for. */
    default int getItemUseTime() {
        //? if >=1.12 {
        return keyz$living().method_13066();
        //?} else
        /*return keyz$living() instanceof PlayerEntity ? ((PlayerEntity) keyz$living()).getRemainingUseTime() : 0;*/
    }

    default boolean isFallFlying() {
        //? if >=1.12 {
        return keyz$living().method_13055();
        //?} else
        /*return false;*/
    }

    default boolean isBlocking() {
        //? if >=1.12 {
        return keyz$living().method_13054();
        //?} else
        /*return keyz$living() instanceof PlayerEntity && ((PlayerEntity) keyz$living()).method_2611();*/
    }

    //? if >=1.12 {
    default Hand getActiveHand() { return keyz$living().method_13062(); }
    //?}

    /** Holding {@code item} in either hand. */
    default boolean isHolding(Item item) {
        //? if >=1.12 {
        return keyz$living().getMainHandStack().getItem() == item || keyz$living().getOffHandStack().getItem() == item;
        //?} else {
        /*ItemStack held = keyz$living().getStackInHand();
        return held != null && held.getItem() == item;
        *///?}
    }
}
