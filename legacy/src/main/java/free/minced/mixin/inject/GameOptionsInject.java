package free.minced.mixin.inject;

import free.minced.compat.inject.IGameOptions;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;

/** Gives GameOptions the modern-name methods of {@link IGameOptions} at run time (Loom adds them at build time). */
@Mixin(GameOptions.class)
public abstract class GameOptionsInject implements IGameOptions {
}
