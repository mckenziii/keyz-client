package free.minced.modules.impl.display;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.misc.GlobalChatModule;
import free.minced.primary.chat.ChatHandler;
import free.minced.systems.command.api.LegacyText;
import free.minced.systems.globalchat.GlobalChat;
import net.minecraft.text.Text;

/**
 * A short getting-started note each time you join a world or server: the menu key, the basic commands,
 * and KeYZ global chat. Shown a moment after joining so it lands after the server's own join messages.
 * On by default (turned on before your config loads, so a saved "off" still wins).
 */
@ModuleDescriptor(name = "JoinMessage", category = ModuleCategory.DISPLAY)
public class JoinMessage extends Module {
    private static final long DELAY_MS = 2500;
    private static JoinMessage instance;
    private static volatile long showAt;

    /** Times the message was shown (read by the self-test). */
    public static int shown;

    /** Called when the game has joined a world or server. */
    public static void onJoin() {
        if (instance == null) instance = Minced.getInstance().getModuleHandler().get(JoinMessage.class);
        if (instance.isEnabled()) showAt = System.currentTimeMillis() + DELAY_MS;
    }

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof UpdatePlayerEvent) || showAt == 0 || System.currentTimeMillis() < showAt) return;
        showAt = 0;
        show();
    }

    private void show() {
        // the cat, in your theme color (the nearest chat color), without the [KeYZ Client] prefix so the picture stays lined up
        int color = getTheme().getAccentColor().getRGB() & 0xFFFFFF;
        for (String line : JoinArt.LINES) {
            ChatHandler.show(LegacyText.colored(line, color));
        }
        Text welcome = LegacyText.literal("");
        welcome.append(ChatHandler.themeGradient("Welcome to KeYZ Client!"));
        ChatHandler.display(welcome.append(ChatHandler.line(ChatHandler.NOTE, " Press ", ChatHandler.KEY, "Right Shift", ChatHandler.NOTE, " for the menu.")));
        ChatHandler.display(ChatHandler.line(ChatHandler.CMD, ".help", ChatHandler.NOTE, " all commands  ",
                ChatHandler.CMD, ".info <player>", ChatHandler.NOTE, " rank & game mode  ",
                ChatHandler.CMD, ".gc", ChatHandler.NOTE, " global chat"));
        boolean chatOn = Minced.getInstance().getModuleHandler().get(GlobalChatModule.class).isEnabled();
        if (chatOn) {
            GlobalChat chat = GlobalChat.get();
            Text line = ChatHandler.line(ChatHandler.NOTE, "Type ", ChatHandler.CMD, ",message", ChatHandler.NOTE, " to talk in ",
                    ChatHandler.ACCENT, "KeYZ global chat", ChatHandler.NOTE, " with every KeYZ user");
            if (chat.isConnected()) line.append(ChatHandler.line(ChatHandler.NOTE, " (", ChatHandler.VALUE, chat.online() + " online", ChatHandler.NOTE, ")"));
            ChatHandler.display(line.append(LegacyText.literal(".", ChatHandler.NOTE)));
        } else {
            ChatHandler.display(ChatHandler.line(ChatHandler.ACCENT, "KeYZ global chat", ChatHandler.NOTE, " is off: ",
                    ChatHandler.CMD, ".gc on", ChatHandler.NOTE, " to join it."));
        }
        shown++;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        showAt = 0;
    }
}
