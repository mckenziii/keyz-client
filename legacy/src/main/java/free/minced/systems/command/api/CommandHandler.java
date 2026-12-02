package free.minced.systems.command.api;

import free.minced.systems.command.Command;
import free.minced.systems.command.impl.*;
import java.util.ArrayList;
import java.util.List;

public class CommandHandler {
    public static boolean isOtmenaCommand;
    public static final String PREFIX = ".";
    public static final List<Command> commands = new ArrayList<>();

    public void initCommands() {
        // allow events to work
        register(new GpsCommand());
        register(new ParseCommand());
        register(new ConfigCommand());
        register(new DropCommand());
        register(new WorkForceCommand());
        register(new VClipCommand());
        // no elytra (so no .eclip) on 1.8.9
        //? if >=1.12
        register(new EClipCommand());
        register(new HelpCommand());
        register(new InfoCommand());
        register(new GlobalChatCommand());
        register(new MacrosCommand());
        register(new PartnerCommand());
    }

    public void register(Command command) {
        commands.add(command);
    }

    /**
     * The command with this name or alias (any case), or null.
     */
    public static Command find(String alias) {
        for (Command command : commands) {
            for (String a : command.getAliases()) {
                if (a.equalsIgnoreCase(alias)) return command;
            }
        }
        return null;
    }
}
