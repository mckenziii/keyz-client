package free.minced.mixin.inject;

import free.minced.compat.inject.IInteractionManager;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;

/** Gives ClientPlayerInteractionManager the modern-name methods of {@link IInteractionManager} at run time (Loom adds them at build time). */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerInject implements IInteractionManager {
}
