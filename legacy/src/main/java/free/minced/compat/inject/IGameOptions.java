package free.minced.compat.inject;

import free.minced.compat.Option;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

/** Modern Minecraft's GameOptions getters on old Minecraft's option fields (see {@link IEntity}). */
public interface IGameOptions {
    default GameOptions keyz$options() {
        return (GameOptions) (Object) this;
    }

    default Option<Double> getMouseSensitivity() { return new Option<>(() -> (double) keyz$options().sensitivity, v -> keyz$options().sensitivity = v.floatValue()); }
    default Option<Double> getGamma() { return new Option<>(() -> (double) keyz$options().gamma, v -> keyz$options().gamma = v.floatValue()); }
    default Option<Integer> getFov() { return new Option<>(() -> (int) keyz$options().fov, v -> keyz$options().fov = v); }
    default Option<Boolean> getBobView() { return new Option<>(() -> keyz$options().bobView, v -> keyz$options().bobView = v); }
    default Option<Integer> getViewDistance() { return new Option<>(() -> keyz$options().viewDistance, v -> keyz$options().viewDistance = v); }
    default int getClampedViewDistance() { return keyz$options().viewDistance; }
    default Option<Integer> getGuiScale() { return new Option<>(() -> keyz$options().guiScale, v -> keyz$options().guiScale = v); }
    /** Old versions have no FOV effect slider: always full. */
    default Option<Double> getFovEffectScale() { return new Option<>(() -> 1.0, v -> { }); }
    /** Old versions have no toggle sprint. */
    default Option<Boolean> getSprintToggled() { return new Option<>(() -> false, v -> { }); }
    default Option<Boolean> getSneakToggled() { return new Option<>(() -> false, v -> { }); }

    /** 0 first person, 1 third person behind, 2 third person in front. */
    default int getPerspectiveIndex() { return keyz$options().perspective; }

    //? if >=1.12 {
    default KeyBinding getSwapHandsKey() { return keyz$options().streamCommercialKey; }
    //?}
}
