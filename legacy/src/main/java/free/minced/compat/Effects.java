package free.minced.compat;

import net.minecraft.entity.effect.StatusEffect;
//? if >=1.12 {
import net.minecraft.entity.effect.StatusEffects;
//?}

/**
 * Status effects by their modern names. 1.8 keeps them on StatusEffect and lacks the 1.9+ ones (glowing,
 * levitation, luck), which are null there; none of these versions has slow falling (1.13+).
 */
public final class Effects {
    private Effects() {
    }

    //? if >=1.12 {
    public static final StatusEffect SPEED = StatusEffects.SPEED;
    public static final StatusEffect SLOWNESS = StatusEffects.SLOWNESS;
    public static final StatusEffect HASTE = StatusEffects.HASTE;
    public static final StatusEffect MINING_FATIGUE = StatusEffects.MINING_FATIGUE;
    public static final StatusEffect STRENGTH = StatusEffects.STRENGTH;
    public static final StatusEffect INSTANT_HEALTH = StatusEffects.INSTANT_HEALTH;
    public static final StatusEffect INSTANT_DAMAGE = StatusEffects.INSTANT_DAMAGE;
    public static final StatusEffect JUMP_BOOST = StatusEffects.JUMP_BOOST;
    public static final StatusEffect NAUSEA = StatusEffects.NAUSEA;
    public static final StatusEffect REGENERATION = StatusEffects.REGENERATION;
    public static final StatusEffect RESISTANCE = StatusEffects.RESISTANCE;
    public static final StatusEffect FIRE_RESISTANCE = StatusEffects.FIRE_RESISTANCE;
    public static final StatusEffect WATER_BREATHING = StatusEffects.WATER_BREATHING;
    public static final StatusEffect INVISIBILITY = StatusEffects.INVISIBILITY;
    public static final StatusEffect BLINDNESS = StatusEffects.BLINDNESS;
    public static final StatusEffect NIGHT_VISION = StatusEffects.NIGHT_VISION;
    public static final StatusEffect HUNGER = StatusEffects.HUNGER;
    public static final StatusEffect WEAKNESS = StatusEffects.WEAKNESS;
    public static final StatusEffect POISON = StatusEffects.POISON;
    public static final StatusEffect WITHER = StatusEffects.WITHER;
    public static final StatusEffect HEALTH_BOOST = StatusEffects.HEALTH_BOOST;
    public static final StatusEffect ABSORPTION = StatusEffects.ABSORPTION;
    public static final StatusEffect SATURATION = StatusEffects.SATURATION;
    public static final StatusEffect GLOWING = StatusEffects.GLOWING;
    public static final StatusEffect LEVITATION = StatusEffects.LEVITATION;
    public static final StatusEffect LUCK = StatusEffects.LUCK;
    public static final StatusEffect UNLUCK = StatusEffects.UNLUCK;
    //?} else {
    /*public static final StatusEffect SPEED = StatusEffect.SPEED;
    public static final StatusEffect SLOWNESS = StatusEffect.SLOWNESS;
    public static final StatusEffect HASTE = StatusEffect.HASTE;
    public static final StatusEffect MINING_FATIGUE = StatusEffect.MINING_FATIGUE;
    public static final StatusEffect STRENGTH = StatusEffect.STRENGTH;
    public static final StatusEffect INSTANT_HEALTH = StatusEffect.INSTANT_HEALTH;
    public static final StatusEffect INSTANT_DAMAGE = StatusEffect.INSTANT_DAMAGE;
    public static final StatusEffect JUMP_BOOST = StatusEffect.JUMP_BOOST;
    public static final StatusEffect NAUSEA = StatusEffect.NAUSEA;
    public static final StatusEffect REGENERATION = StatusEffect.REGENERATION;
    public static final StatusEffect RESISTANCE = StatusEffect.RESISTANCE;
    public static final StatusEffect FIRE_RESISTANCE = StatusEffect.FIRE_RESISTANCE;
    public static final StatusEffect WATER_BREATHING = StatusEffect.WATER_BREATHING;
    public static final StatusEffect INVISIBILITY = StatusEffect.INVISIBILITY;
    public static final StatusEffect BLINDNESS = StatusEffect.BLINDNESS;
    public static final StatusEffect NIGHT_VISION = StatusEffect.NIGHTVISION;
    public static final StatusEffect HUNGER = StatusEffect.HUNGER;
    public static final StatusEffect WEAKNESS = StatusEffect.WEAKNESS;
    public static final StatusEffect POISON = StatusEffect.POISON;
    public static final StatusEffect WITHER = StatusEffect.WITHER;
    public static final StatusEffect HEALTH_BOOST = StatusEffect.HEALTH_BOOST;
    public static final StatusEffect ABSORPTION = StatusEffect.ABSORPTION;
    public static final StatusEffect SATURATION = StatusEffect.SATURATION;
    public static final StatusEffect GLOWING = null;
    public static final StatusEffect LEVITATION = null;
    public static final StatusEffect LUCK = null;
    public static final StatusEffect UNLUCK = null;
    *///?}

    /** Not in 1.8.9-1.12.2. */
    public static final StatusEffect SLOW_FALLING = null;
}
