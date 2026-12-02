package free.minced.compat.inject;

import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;

/** Modern Minecraft's PlayerEntity methods on old Minecraft (see {@link IEntity}). */
public interface IPlayerEntity {
    default PlayerEntity keyz$player() {
        return (PlayerEntity) (Object) this;
    }

    default PlayerInventory getInventory() { return keyz$player().inventory; }
    default PlayerAbilities getAbilities() { return keyz$player().abilities; }
    default ScreenHandler getCurrentScreenHandler() { return keyz$player().openScreenHandler; }

    /** How far the attack cooldown has recovered, 0-1 (always 1 before 1.9's attack cooldown). */
    default float getAttackCooldownProgress(float baseTime) {
        //? if >=1.12 {
        return keyz$player().method_13275(baseTime);
        //?} else
        /*return 1.0F;*/
    }

    default void resetLastAttackedTicks() {
        //? if >=1.12 {
        keyz$player().method_13269();
        //?}
    }

}
