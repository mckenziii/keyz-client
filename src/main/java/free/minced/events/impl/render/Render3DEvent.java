package free.minced.events.impl.render;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import com.mojang.blaze3d.vertex.PoseStack;
import free.minced.events.Event;

@Getter
@Setter
@AllArgsConstructor
public class Render3DEvent extends Event {

    private final PoseStack stack;

    private final float partialTicks;

}