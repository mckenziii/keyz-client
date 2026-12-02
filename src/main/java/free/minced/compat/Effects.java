package free.minced.compat;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

/** Status effects Mojang renamed in 1.21.5 (STRENGTH was DAMAGE_BOOST, and so on). */
public final class Effects {
    //? if >=1.21.5 {
    public static final Holder<MobEffect> STRENGTH = MobEffects.STRENGTH;
    public static final Holder<MobEffect> SPEED = MobEffects.SPEED;
    public static final Holder<MobEffect> JUMP_BOOST = MobEffects.JUMP_BOOST;
    public static final Holder<MobEffect> RESISTANCE = MobEffects.RESISTANCE;
    //?} else {
    /*public static final Holder<MobEffect> STRENGTH = MobEffects.DAMAGE_BOOST;
    public static final Holder<MobEffect> SPEED = MobEffects.MOVEMENT_SPEED;
    public static final Holder<MobEffect> JUMP_BOOST = MobEffects.JUMP;
    public static final Holder<MobEffect> RESISTANCE = MobEffects.DAMAGE_RESISTANCE;
    *///?}

    private Effects() {
    }
}
