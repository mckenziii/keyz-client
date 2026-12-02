package free.minced.systems.command.impl;

import free.minced.systems.command.api.CommandHandler;
import free.minced.primary.chat.ChatHandler;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;

@CommandInfo(name = "Help", description = "shows a command list", aliases = {"help", "helpme"})
public class HelpCommand extends Command {
    @Override
    public void execute(String[] args) {
        ChatHandler.display(ChatHandler.line(ChatHandler.TEXT, "Commands ", ChatHandler.NOTE, "(type them in chat; they never reach the server)"));
        CommandHandler.commands.forEach(command -> {
            String[] aliases = command.getAliases();
            MutableComponent line = ChatHandler.line(ChatFormatting.DARK_GRAY, "  \u2022 ", ChatHandler.CMD, CommandHandler.PREFIX + aliases[0]);
            if (aliases.length > 1) {
                line.append(ChatHandler.line(ChatFormatting.DARK_GRAY, " (" + String.join(", ", java.util.Arrays.copyOfRange(aliases, 1, aliases.length)) + ")"));
            }
            ChatHandler.show(line.append(ChatHandler.line(ChatHandler.NOTE, " - ", ChatHandler.TEXT, command.getDescription())));
        });
        ChatHandler.show(ChatHandler.line(ChatFormatting.DARK_GRAY, "  \u2022 ", ChatHandler.CMD, ",message", ChatHandler.NOTE, " - ", ChatHandler.TEXT, "talk in ",
                ChatHandler.ACCENT, "KeYZ global chat"));
    }
}
