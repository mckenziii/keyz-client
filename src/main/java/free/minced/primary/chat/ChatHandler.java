package free.minced.primary.chat;


import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import free.minced.Minced;
import free.minced.primary.IHolder;


public class ChatHandler implements IHolder {
    private static final String PREFIX = Formatting.BOLD + "" + Formatting.WHITE + "[" + Formatting.GRAY + Minced.NAME + Formatting.WHITE  + "]" + Formatting.BOLD + " -> " + Formatting.RESET;


    public static void display(String message) {
        show(Text.of(PREFIX + message));
    }

    /** Same, for text that carries its own colors/styles (e.g. a server's rank prefix). */
    public static void display(Text message) {
        show(Text.literal(PREFIX).append(message));
    }

    /** Shows a line in chat exactly as given (no KeYZ prefix). Safe from any thread. */
    public static void show(Text text) {
        if (mc.player == null) return;
        if (mc.isOnThread()) {
            mc.player.sendMessage(text, false);
        } else {
            mc.execute(() -> {
                if (mc.player != null) mc.player.sendMessage(text, false);
            });
        }
    }

}
