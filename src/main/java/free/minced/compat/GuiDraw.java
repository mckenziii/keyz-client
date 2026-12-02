package free.minced.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * Vanilla GUI drawing calls whose names changed: 26.1 turned GuiGraphics into GuiGraphicsExtractor (the class name is
 * switched by Stonecutter) and renamed renderItem/drawCenteredString... to item/centeredText...
 */
public final class GuiDraw {
    private GuiDraw() {
    }

    public static void item(GuiGraphics graphics, ItemStack stack, int x, int y) {
        //? if >=26.1 {
        /*graphics.item(stack, x, y);
        *///?} else
        graphics.renderItem(stack, x, y);
    }

    /** The stack's count, durability bar and cooldown over an item drawn with {@link #item}. */
    public static void itemDecorations(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        //? if >=26.1 {
        /*graphics.itemDecorations(font, stack, x, y);
        *///?} else
        graphics.renderItemDecorations(font, stack, x, y);
    }

    public static void itemDecorations(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, String count) {
        //? if >=26.1 {
        /*graphics.itemDecorations(font, stack, x, y, count);
        *///?} else
        graphics.renderItemDecorations(font, stack, x, y, count);
    }

    /** Vanilla-font text centred on {@code x}. */
    public static void centeredText(GuiGraphics graphics, Font font, String text, int x, int y, int color) {
        //? if >=26.1 {
        /*graphics.centeredText(font, text, x, y, color);
        *///?} else
        graphics.drawCenteredString(font, text, x, y, color);
    }
}
