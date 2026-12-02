package free.minced.primary.chat;


import free.minced.compat.Compat;
import free.minced.Minced;
import free.minced.primary.IHolder;
import free.minced.systems.theme.Theme;
import java.awt.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;


/**
 * KeYZ messages in chat. Every line starts with "KeYZ »", the name fading through your theme's two colors.
 * Palette used across KeYZ messages: commands {@link #CMD}, keys {@link #KEY}, values {@link #VALUE},
 * notes {@link #NOTE}, errors {@link #ERR}.
 */
public class ChatHandler implements IHolder {
    public static final ChatFormatting CMD = ChatFormatting.AQUA, KEY = ChatFormatting.GOLD, VALUE = ChatFormatting.GREEN,
            NOTE = ChatFormatting.GRAY, TEXT = ChatFormatting.WHITE, ERR = ChatFormatting.RED, ACCENT = ChatFormatting.LIGHT_PURPLE;

    /** "KeYZ » " with KeYZ in the theme gradient. */
    public static MutableComponent prefix() {
        return themeGradient("KeYZ").append(Component.literal(" » ").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Text fading through the current theme's two colors (brightened so dark themes still read in chat). */
    public static MutableComponent themeGradient(String text) {
        Theme theme = Minced.getInstance().getThemeHandler().getTheme();
        return gradient(text, brighten(theme.getFirstColor()), brighten(theme.getSecondColor()));
    }

    /** Each character colored a step from {@code from} to {@code to}. */
    public static MutableComponent gradient(String text, Color from, Color to) {
        MutableComponent out = Component.empty();
        int n = text.length();
        for (int i = 0; i < n; i++) {
            float t = n == 1 ? 0 : (float) i / (n - 1);
            int r = Math.round(from.getRed() + (to.getRed() - from.getRed()) * t);
            int g = Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t);
            int b = Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t);
            int rgb = (r << 16) | (g << 8) | b;
            out.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(style -> style.withColor(rgb)));
        }
        return out;
    }

    private static Color brighten(Color c) {
        // lift dark colors toward white so they stay readable on the chat background
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        return Color.getHSBColor(hsb[0], hsb[1], Math.max(hsb[2], 0.85f));
    }

    public static void display(String message) {
        show(prefix().append(Component.literal(message)));
    }

    /** Same, for text that carries its own colors/styles (e.g. a server's rank prefix). */
    public static void display(Component message) {
        show(prefix().append(message));
    }

    /** Shows a line in chat exactly as given (no KeYZ prefix). Safe from any thread. */
    public static void show(Component text) {
        if (mc.player == null) return;
        if (mc.isSameThread()) {
            Compat.showChat(mc.player, text);
        } else {
            mc.execute(() -> {
                if (mc.player != null) Compat.showChat(mc.player, text);
            });
        }
    }

    /** Builds a line from alternating (formatting, text) pairs: line(CMD, ".help", NOTE, " all commands"). */
    public static MutableComponent line(Object... parts) {
        MutableComponent out = Component.empty();
        for (int i = 0; i + 1 < parts.length; i += 2) {
            Object style = parts[i], content = parts[i + 1];
            Component piece = content instanceof Component t ? t : Component.literal(String.valueOf(content));
            if (style instanceof ChatFormatting f) piece = piece.copy().withStyle(f);
            out.append(piece);
        }
        return out;
    }
}
