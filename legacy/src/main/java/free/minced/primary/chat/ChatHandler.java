package free.minced.primary.chat;

import free.minced.Minced;
import free.minced.primary.IHolder;
import free.minced.systems.theme.Theme;
import java.awt.Color;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * KeYZ messages in chat. Every line starts with "KeYZ »", the name fading through your theme's two colors.
 * Palette used across KeYZ messages: commands {@link #CMD}, keys {@link #KEY}, values {@link #VALUE},
 * notes {@link #NOTE}, errors {@link #ERR}.
 * <p>
 * Old Minecraft's chat only has the 16 formatting colors, so gradients use the nearest one for each letter.
 */
public class ChatHandler implements IHolder {
    public static final Formatting CMD = Formatting.AQUA, KEY = Formatting.GOLD, VALUE = Formatting.GREEN,
            NOTE = Formatting.GRAY, TEXT = Formatting.WHITE, ERR = Formatting.RED, ACCENT = Formatting.LIGHT_PURPLE;

    private static final Formatting[] COLORS = {
            Formatting.BLACK, Formatting.DARK_BLUE, Formatting.DARK_GREEN, Formatting.DARK_AQUA, Formatting.DARK_RED,
            Formatting.DARK_PURPLE, Formatting.GOLD, Formatting.GRAY, Formatting.DARK_GRAY, Formatting.BLUE,
            Formatting.GREEN, Formatting.AQUA, Formatting.RED, Formatting.LIGHT_PURPLE, Formatting.YELLOW, Formatting.WHITE};
    private static final int[] COLOR_RGB = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    /** "KeYZ » " with KeYZ in the theme gradient. */
    public static Text prefix() {
        return themeGradient("KeYZ").append(colored(" » ", Formatting.DARK_GRAY));
    }

    /** Text fading through the current theme's two colors (brightened so dark themes still read in chat). */
    public static Text themeGradient(String text) {
        Theme theme = Minced.getInstance().getThemeHandler().getTheme();
        return gradient(text, brighten(theme.getFirstColor()), brighten(theme.getSecondColor()));
    }

    /** Each character colored a step from {@code from} to {@code to} (the nearest chat color). */
    public static Text gradient(String text, Color from, Color to) {
        Text out = new LiteralText("");
        int n = text.length();
        for (int i = 0; i < n; i++) {
            float t = n == 1 ? 0 : (float) i / (n - 1);
            int r = Math.round(from.getRed() + (to.getRed() - from.getRed()) * t);
            int g = Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t);
            int b = Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t);
            out.append(colored(String.valueOf(text.charAt(i)), nearest(r, g, b)));
        }
        return out;
    }

    /** The chat color closest to an RGB color. */
    public static Formatting nearest(int r, int g, int b) {
        Formatting best = Formatting.WHITE;
        long bestDistance = Long.MAX_VALUE;
        for (int i = 0; i < COLORS.length; i++) {
            int c = COLOR_RGB[i];
            long dr = r - (c >> 16 & 255), dg = g - (c >> 8 & 255), db = b - (c & 255);
            long distance = dr * dr * 3 + dg * dg * 4 + db * db * 2;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = COLORS[i];
            }
        }
        return best;
    }

    /** {@code text} in one chat color. */
    public static Text colored(String text, Formatting formatting) {
        return styled(new LiteralText(text), formatting);
    }

    /** Gives {@code text} a formatting (color or bold/italic/...), like modern Text.formatted. */
    public static Text styled(Text text, Formatting formatting) {
        Style style = text.getStyle().copy();
        if (formatting == Formatting.BOLD) style.setBold(true);
        else if (formatting == Formatting.ITALIC) style.setItalic(true);
        else if (formatting == Formatting.UNDERLINE) style.setUnderline(true);
        else if (formatting == Formatting.STRIKETHROUGH) style.setStrikethrough(true);
        else if (formatting == Formatting.OBFUSCATED) style.setObfuscated(true);
        else style.setFormatting(formatting);
        text.setStyle(style);
        return text;
    }

    private static Color brighten(Color c) {
        // lift dark colors toward white so they stay readable on the chat background
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        return Color.getHSBColor(hsb[0], hsb[1], Math.max(hsb[2], 0.85f));
    }

    public static void display(String message) {
        show(prefix().append(new LiteralText(message)));
    }

    /** Same, for text that carries its own colors/styles (e.g. a server's rank prefix). */
    public static void display(Text message) {
        show(prefix().append(message));
    }

    /** Shows a line in chat exactly as given (no KeYZ prefix). Safe from any thread. */
    public static void show(Text text) {
        if (mc.player == null) return;
        if (mc.isOnThread()) {
            mc.inGameHud.getChatHud().addMessage(text);
        } else {
            mc.submit(() -> {
                if (mc.player != null) mc.inGameHud.getChatHud().addMessage(text);
            });
        }
    }

    /** Builds a line from alternating (formatting, text) pairs: line(CMD, ".help", NOTE, " all commands"). */
    public static Text line(Object... parts) {
        Text out = new LiteralText("");
        for (int i = 0; i + 1 < parts.length; i += 2) {
            Object style = parts[i], content = parts[i + 1];
            Text piece = content instanceof Text ? ((Text) content).copy() : new LiteralText(String.valueOf(content));
            if (style instanceof Formatting) piece = styled(piece, (Formatting) style);
            out.append(piece);
        }
        return out;
    }
}
