package free.minced.crystal.event;

import com.mojang.blaze3d.vertex.PoseStack;

/** Every rendered frame, while the world is drawn. */
public interface GameRenderListener {
    void onGameRender(GameRenderEvent event);

    class GameRenderEvent {
        public PoseStack matrices;
        public float delta;

        public GameRenderEvent(PoseStack matrices, float delta) {
            this.matrices = matrices;
            this.delta = delta;
        }
    }
}
