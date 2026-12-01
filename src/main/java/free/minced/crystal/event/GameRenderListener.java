package free.minced.crystal.event;

import net.minecraft.client.util.math.MatrixStack;

/** Every rendered frame, while the world is drawn. */
public interface GameRenderListener {
    void onGameRender(GameRenderEvent event);

    class GameRenderEvent {
        public MatrixStack matrices;
        public float delta;

        public GameRenderEvent(MatrixStack matrices, float delta) {
            this.matrices = matrices;
            this.delta = delta;
        }
    }
}
