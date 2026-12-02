package free.minced.crystal.event;

import free.minced.compat.DrawContext;

/** Every frame the HUD is drawn. */
public interface HudListener {
    void onRenderHud(HudEvent event);

    class HudEvent {
        public DrawContext context;
        public float delta;

        public HudEvent(DrawContext context, float delta) {
            this.context = context;
            this.delta = delta;
        }
    }
}
