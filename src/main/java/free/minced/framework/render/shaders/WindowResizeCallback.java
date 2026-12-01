package free.minced.framework.render.shaders;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Called when the game window is resized (fired by MixinMinecraftClient). Works on every mod loader. */
public interface WindowResizeCallback {
    Listeners EVENT = new Listeners();

    void onResized(MinecraftClient client, Window window);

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
