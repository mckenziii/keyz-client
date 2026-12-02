package free.minced.modules.impl.movement;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
//? if >=1.21.2
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;

@ModuleDescriptor(name = "ElytraBounce", category = ModuleCategory.MOVEMENT)
public class ElytraBounce extends Module {

    @Override
    public void onEvent(Event event) {
        if (event instanceof UpdatePlayerEvent e) {
            // the held keys are an immutable record from 1.21.2, plain fields before
            //? if >=1.21.2 {
            if (mc.player != null && mc.player.getInventory().getItem(38).getItem() == Items.ELYTRA && mc.player.input.keyPresses.jump()) {
                Input input = mc.player.input.keyPresses;
                mc.player.input.keyPresses = new Input(input.forward(), input.backward(), input.left(), input.right(), false, input.shift(), input.sprint());
                mc.options.keyJump.setDown(false);
            }
            //?} else {
            /*if (mc.player != null && mc.player.getInventory().getItem(38).getItem() == Items.ELYTRA && mc.player.input.jumping) {
                mc.player.input.jumping = false;
                mc.options.keyJump.setDown(false);
            }
            *///?}
        }
    }
}
