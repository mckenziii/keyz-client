package free.minced.compat.inject;

import net.minecraft.client.option.KeyBinding;

/** Modern Minecraft's KeyBinding methods on old Minecraft (see {@link IEntity}). */
public interface IKeyBinding {
    default KeyBinding keyz$binding() {
        return (KeyBinding) (Object) this;
    }

    /** Holds or releases this binding, like pressing its key. */
    default void setPressed(boolean pressed) {
        ((free.minced.mixin.accesors.IKeyBinding) keyz$binding()).setPressedField(pressed);
    }

    default String getBoundKeyTranslationKey() { return keyz$binding().getTranslationKey(); }
}
