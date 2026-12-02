package free.minced.events.impl.render;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;
import free.minced.events.Event;

@Getter
@Setter
@AllArgsConstructor
public class Render2DEvent extends Event {
    private final Matrix3x2fStack stack;
    private final GuiGraphics context;
    private final float partialTicks;
}
