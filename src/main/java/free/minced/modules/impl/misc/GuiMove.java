package free.minced.modules.impl.misc;



import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.game.KeyPresser;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;

@ModuleDescriptor(name = "GuiMove", category = ModuleCategory.MISC)

public class GuiMove extends Module {
    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {


            final KeyMapping[] keys = {mc.options.keyUp, mc.options.keyDown,
                    mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options.keySprint};

            // only while a screen is open: without a screen the game reads the keys itself, and forcing them here
            // overrode AutoWalk and ElytraUtils' jump tap
            if (mc.screen == null || mc.screen instanceof ChatScreen || mc.screen instanceof SignEditScreen)
                return;

            for (KeyMapping keyBinding : keys) {
                // with Sprint: Toggle, setPressed flips the toggle, so leave sprint alone in that mode
                if (keyBinding == mc.options.keySprint && mc.options.toggleSprint().get()) continue;
                keyBinding.setDown(KeyPresser.isPhysicallyHeld(keyBinding)); // also works for mouse-bound keys
            }
        }
    }


}