package free.minced.framework.render.shaders;

import com.mojang.blaze3d.platform.Window;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;

/** Called when the game window is resized (fired by MixinMinecraftClient). Works on every mod loader. */
public interface WindowResizeCallback {
    Listeners EVENT = new Listeners();

    void onResized(Minecraft client, Window window);

    final class Listeners {
        private final List<WindowResizeCallback> callbacks = new CopyOnWriteArrayList<>();

        public void register(WindowResizeCallback callback) {
            callbacks.add(callback);
        }

        public WindowResizeCallback invoker() {
            return (client, window) -> {
                for (WindowResizeCallback callback : callbacks) callback.onResized(client, window);
            };
        }
    }
}
