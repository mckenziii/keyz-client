package free.minced.events.impl.render;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2fStack;
import free.minced.events.Event;

@Getter
@Setter
@AllArgsConstructor
public class Render2DEvent extends Event {
    private final Matrix3x2fStack stack;
    private final DrawContext context;
    private final float partialTicks;
}
