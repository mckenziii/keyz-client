package free.minced.crystal.event;

import net.minecraft.client.gui.GuiGraphics;

/** Every frame the HUD is drawn. */
public interface HudListener {
    void onRenderHud(HudEvent event);

    class HudEvent {
        public GuiGraphics context;
        public float delta;

        public HudEvent(GuiGraphics context, float delta) {
            this.context = context;
            this.delta = delta;
        }
    }
}
