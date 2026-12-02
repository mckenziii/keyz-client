package free.minced.mixin.inject;

import free.minced.compat.inject.IMinecraftClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;

/** Gives MinecraftClient the modern-name methods of {@link IMinecraftClient} at run time (Loom adds them at build time). */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientInject implements IMinecraftClient {
}
