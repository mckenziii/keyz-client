package free.minced.compat;

import net.minecraft.enchantment.Enchantment;
//? if >=1.12 {
import net.minecraft.enchantment.Enchantments;
//?}

/** Enchantments by their modern names. 1.8 keeps them on Enchantment and lacks the 1.9+ ones (null there). */
public final class Enchants {
    private Enchants() {
    }

    //? if >=1.12 {
    public static final Enchantment PROTECTION = Enchantments.PROTECTION;
    public static final Enchantment FIRE_PROTECTION = Enchantments.FIRE_PROTECTION;
    public static final Enchantment FEATHER_FALLING = Enchantments.FEATHER_FALLING;
    public static final Enchantment BLAST_PROTECTION = Enchantments.BLAST_PROTECTION;
    public static final Enchantment PROJECTILE_PROTECTION = Enchantments.PROJECTILE_PROTECTION;
    public static final Enchantment RESPIRATION = Enchantments.RESPIRATION;
    public static final Enchantment AQUA_AFFINITY = Enchantments.AQUA_AFFINITY;
    public static final Enchantment THORNS = Enchantments.THORNS;
    public static final Enchantment DEPTH_STRIDER = Enchantments.DEPTH_STRIDER;
    public static final Enchantment SHARPNESS = Enchantments.SHARPNESS;
    public static final Enchantment SMITE = Enchantments.SMITE;
    public static final Enchantment BANE_OF_ARTHROPODS = Enchantments.BANE_OF_ARTHROPODS;
    public static final Enchantment KNOCKBACK = Enchantments.KNOCKBACK;
    public static final Enchantment FIRE_ASPECT = Enchantments.FIRE_ASPECT;
    public static final Enchantment LOOTING = Enchantments.LOOTING;
    public static final Enchantment EFFICIENCY = Enchantments.EFFICIENCY;
    public static final Enchantment SILK_TOUCH = Enchantments.SILK_TOUCH;
    public static final Enchantment UNBREAKING = Enchantments.UNBREAKING;
    public static final Enchantment FORTUNE = Enchantments.FORTUNE;
    public static final Enchantment POWER = Enchantments.POWER;
    public static final Enchantment PUNCH = Enchantments.PUNCH;
    public static final Enchantment FLAME = Enchantments.FLAME;
    public static final Enchantment INFINITY = Enchantments.INFINITY;
    public static final Enchantment LUCK_OF_THE_SEA = Enchantments.LUCK_OF_THE_SEA;
    public static final Enchantment LURE = Enchantments.LURE;
    public static final Enchantment FROST_WALKER = Enchantments.FROST_WALKER;
    public static final Enchantment BINDING_CURSE = Enchantments.BINDING_CURSE;
    public static final Enchantment SWEEPING = Enchantments.SWEEPING;
    public static final Enchantment MENDING = Enchantments.MENDING;
    public static final Enchantment VANISHING_CURSE = Enchantments.VANISHING_CURSE;
    //?} else {
    /*public static final Enchantment PROTECTION = Enchantment.PROTECTION;
    public static final Enchantment FIRE_PROTECTION = Enchantment.FIRE_PROTECTION;
    public static final Enchantment FEATHER_FALLING = Enchantment.FEATHER_FALLING;
    public static final Enchantment BLAST_PROTECTION = Enchantment.BLAST_PROTECTION;
    public static final Enchantment PROJECTILE_PROTECTION = Enchantment.PROJECTILE_PROTECTION;
    public static final Enchantment RESPIRATION = Enchantment.RESPIRATION;
    public static final Enchantment AQUA_AFFINITY = Enchantment.AQUA_AFFINITY;
    public static final Enchantment THORNS = Enchantment.THORNS;
    public static final Enchantment DEPTH_STRIDER = Enchantment.DEPTH_STRIDER;
    public static final Enchantment SHARPNESS = Enchantment.SHARPNESS;
    public static final Enchantment SMITE = Enchantment.SMITE;
    public static final Enchantment BANE_OF_ARTHROPODS = Enchantment.BANE_OF_ARTHROPODS;
    public static final Enchantment KNOCKBACK = Enchantment.KNOCKBACK;
    public static final Enchantment FIRE_ASPECT = Enchantment.FIRE_ASPECT;
    public static final Enchantment LOOTING = Enchantment.LOOTING;
    public static final Enchantment EFFICIENCY = Enchantment.EFFICIENCY;
    public static final Enchantment SILK_TOUCH = Enchantment.SILK_TOUCH;
    public static final Enchantment UNBREAKING = Enchantment.UNBREAKING;
    public static final Enchantment FORTUNE = Enchantment.FORTUNE;
    public static final Enchantment POWER = Enchantment.POWER;
    public static final Enchantment PUNCH = Enchantment.PUNCH;
    public static final Enchantment FLAME = Enchantment.FLAME;
    public static final Enchantment INFINITY = Enchantment.INFINITY;
    public static final Enchantment LUCK_OF_THE_SEA = Enchantment.LUCK_OF_THE_SEA;
    public static final Enchantment LURE = Enchantment.LURE;
    public static final Enchantment FROST_WALKER = null;
    public static final Enchantment BINDING_CURSE = null;
    public static final Enchantment SWEEPING = null;
    public static final Enchantment MENDING = null;
    public static final Enchantment VANISHING_CURSE = null;
    *///?}
}
