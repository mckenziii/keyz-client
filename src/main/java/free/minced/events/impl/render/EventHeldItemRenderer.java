package free.minced.events.impl.render;

import com.mojang.blaze3d.vertex.PoseStack;
import free.minced.events.Event;
import lombok.Getter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

@Getter
public class EventHeldItemRenderer extends Event {
    private final InteractionHand hand;
    private final ItemStack item;
    private final float ep;
    private final PoseStack stack;

    public EventHeldItemRenderer(InteractionHand hand, ItemStack item, float equipProgress, PoseStack stack) {
        this.hand = hand;
        this.item = item;
        this.ep = equipProgress;
        this.stack = stack;
    }

}