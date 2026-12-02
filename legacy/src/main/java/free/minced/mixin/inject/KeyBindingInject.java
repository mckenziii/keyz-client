package free.minced.mixin.inject;

import free.minced.compat.inject.IKeyBinding;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;

/** Gives KeyBinding the modern-name methods of {@link IKeyBinding} at run time (Loom adds them at build time). */
@Mixin(KeyBinding.class)
public abstract class KeyBindingInject implements IKeyBinding {
}
