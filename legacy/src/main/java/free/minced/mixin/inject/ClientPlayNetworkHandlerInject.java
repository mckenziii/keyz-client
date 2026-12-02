package free.minced.mixin.inject;

import free.minced.compat.inject.INetworkHandler;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;

/** Gives ClientPlayNetworkHandler the modern-name methods of {@link INetworkHandler} at run time (Loom adds them at build time). */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerInject implements INetworkHandler {
}
