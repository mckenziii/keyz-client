package free.minced.compat.inject;

import free.minced.compat.Window;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderDispatcher;

/** Modern Minecraft's MinecraftClient methods on old Minecraft (see {@link IEntity}). */
public interface IMinecraftClient {
    default MinecraftClient keyz$client() {
        return (MinecraftClient) (Object) this;
    }

    default Window getWindow() { return Window.get(); }
    default EntityRenderDispatcher getEntityRenderDispatcher() { return keyz$client().getEntityRenderManager(); }
    default boolean isWindowFocused() { return keyz$client().focused; }
}
