package free.minced.systems.command.api;

import net.minecraft.text.HoverEvent;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Chat text on 1.8.9 / 1.12.2, where there's no Text.literal, MutableText.formatted/styled or RGB colors: styled
 * {@link LiteralText}s, and RGB colors become the nearest of the 16 chat colors (as the legacy Global Chat mods do).
 */
public final class LegacyText {
    /** The 16 chat colors by color index (Formatting.byColorIndex). */
    private static final int[] COLORS = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private LegacyText() {
    }

    /** Plain text in these formats (colors and/or BOLD, ITALIC, ...). */
    public static Text literal(String text, Formatting... formats) {
        Text out = new LiteralText(text);
        if (formats.length > 0) out.setStyle(style(formats));
        return out;
    }

    /** Text in the chat color closest to an RGB color. */
    public static Text colored(String text, int rgb) {
        return literal(text, nearest(rgb));
    }

    /** Shows {@code hover} when the mouse is over this text. Returns the same text. */
    public static Text withHover(Text text, String hover) {
        text.getStyle().setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new LiteralText(hover)));
        return text;
    }

    /** The chat color closest to an RGB color (same weighting as the Global Chat mods' nearestLegacyColor). */
    public static Formatting nearest(int rgb) {
        int best = 15;
        long bestDistance = Long.MAX_VALUE;
        for (int i = 0; i < COLORS.length; i++) {
            int c = COLORS[i];
            long dr = ((rgb >> 16) & 0xFF) - ((c >> 16) & 0xFF);
            long dg = ((rgb >> 8) & 0xFF) - ((c >> 8) & 0xFF);
            long db = (rgb & 0xFF) - (c & 0xFF);
            long distance = dr * dr * 3 + dg * dg * 4 + db * db * 2;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return Formatting.byColorIndex(best);
    }

    /** A style with these formats. */
    public static Style style(Formatting... formats) {
        Style style = new Style();
        for (Formatting f : formats) {
            if (f == null) continue;
            switch (f) {
                case BOLD:
                    style.setBold(true);
                    break;
                case ITALIC:
                    style.setItalic(true);
                    break;
                case UNDERLINE:
                    style.setUnderline(true);
                    break;
                case STRIKETHROUGH:
                    style.setStrikethrough(true);
                    break;
                case OBFUSCATED:
                    style.setObfuscated(true);
                    break;
                case RESET:
                    break;
                default:
                    style.setFormatting(f);
            }
        }
        return style;
    }
}
