package free.minced.modules.impl.movement;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.item.Items;
import net.minecraft.util.PlayerInput;

@ModuleDescriptor(name = "ElytraBounce", category = ModuleCategory.MOVEMENT)
public class ElytraBounce extends Module {

    @Override
    public void onEvent(Event event) {
        if (event instanceof UpdatePlayerEvent e) {
            if (mc.player != null && mc.player.getInventory().getStack(38).getItem() == Items.ELYTRA && mc.player.input.playerInput.jump()) {
                PlayerInput input = mc.player.input.playerInput;
                mc.player.input.playerInput = new PlayerInput(input.forward(), input.backward(), input.left(), input.right(), false, input.sneak(), input.sprint());
                mc.options.jumpKey.setPressed(false);
            }
        }
    }
}
