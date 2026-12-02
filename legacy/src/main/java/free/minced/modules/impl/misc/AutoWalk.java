package free.minced.modules.impl.misc;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.game.KeyPresser;

@ModuleDescriptor(name = "AutoWalk", category = ModuleCategory.MISC)
public class AutoWalk extends Module {


    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {
            mc.options.forwardKey.setPressed(true);
        }
    }

    /** Without this you kept walking after turning AutoWalk off, until you tapped W yourself. */
    @Override
    public void onDisable() {
        // also runs while saved settings load at startup, before the game options exist
        if (mc.options != null && mc.getWindow() != null) {
            mc.options.forwardKey.setPressed(KeyPresser.isPhysicallyHeld(mc.options.forwardKey));
        }
        super.onDisable();
    }
}
