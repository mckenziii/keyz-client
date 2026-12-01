package free.minced.systems.command.api;

import free.minced.Minced;
import free.minced.modules.impl.misc.UnHook;
import free.minced.primary.chat.ChatHandler;
import free.minced.systems.command.Command;
import free.minced.systems.globalchat.GlobalChat;
import net.minecraft.util.Formatting;


/**
 * What you type in chat, before it goes to the server:
 * - ".command args" runs a KeYZ command on your client ("..." and other messages starting with ".." are normal chat)
 * - ",message" goes to KeYZ global chat (",," and longer are normal chat)
 * Neither is ever sent to the server.
 */
public final class ChatInput {
    public static final String GLOBAL_PREFIX = ",";

    private ChatInput() {
    }

    /** Returns true if the message was handled here and must not be sent to the server. */
    public static boolean handle(String message) {
        if (isPrefixed(message, GLOBAL_PREFIX)) {
            if (!unhooked()) GlobalChat.get().sendFromChat(message.substring(GLOBAL_PREFIX.length()).trim());
            return true;
        }
        if (!isPrefixed(message, CommandHandler.PREFIX)) return false;
        if (unhooked()) return true; // UnHook hides the client: swallow it, but never let it reach public chat

        String[] args = message.substring(CommandHandler.PREFIX.length()).trim().split("\\s+");
        if (args.length == 0 || args[0].isEmpty()) {
            ChatHandler.display(ChatHandler.line(ChatHandler.NOTE, "Type ", ChatHandler.CMD, CommandHandler.PREFIX + "help", ChatHandler.NOTE, " for the KeYZ command list."));
            return true;
        }
        Command command = CommandHandler.find(args[0]);
        if (command == null) {
            ChatHandler.display(ChatHandler.line(ChatHandler.ERR, "Unknown command ", ChatHandler.KEY, CommandHandler.PREFIX + args[0],
                    ChatHandler.ERR, ". Type ", ChatHandler.CMD, CommandHandler.PREFIX + "help", ChatHandler.ERR, " for the list."));
            return true;
        }
        try {
            command.execute(args);
        } catch (Exception e) {
            // a broken command must not crash the game (the old handler rethrew here)
            Minced.LOGGER.error("Command {} failed", args[0], e);
            ChatHandler.display(ChatHandler.line(ChatHandler.ERR, "That command failed: ", ChatHandler.KEY, e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : " - " + e.getMessage())));
        }
        return true;
    }

    /** "prefix" followed by something other than the same character, e.g. ".help" but not "...". */
    private static boolean isPrefixed(String message, String prefix) {
        if (!message.startsWith(prefix)) return false;
        return message.length() == prefix.length() || message.charAt(prefix.length()) != prefix.charAt(0);
    }

    private static boolean unhooked() {
        return Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled();
    }
}
