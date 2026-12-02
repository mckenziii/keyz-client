package free.minced.mixin.accesors;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.inventory.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface IHandledScreen {
    @Accessor("focusedSlot")
    Slot getFocusedSlot();

    @Accessor("x")
    int getX();

    @Accessor("y")
    int getY();
}
