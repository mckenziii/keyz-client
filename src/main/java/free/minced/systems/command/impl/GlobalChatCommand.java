package free.minced.systems.command.impl;

import free.minced.Minced;
import free.minced.modules.impl.misc.GlobalChatModule;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandInfo;
import free.minced.systems.globalchat.GlobalChat;
import net.minecraft.util.Formatting;

@CommandInfo(name = "GlobalChat", description = "KeYZ global chat status, or turn it on/off (.gc [on|off]); talk with ,message",
        aliases = {"gc", "globalchat"})
public class GlobalChatCommand extends Command {
    @Override
    public void execute(String[] args) {
        GlobalChatModule module = Minced.getInstance().getModuleHandler().get(GlobalChatModule.class);
        if (args.length >= 2 && args[1].equalsIgnoreCase("on")) {
            if (!module.isEnabled()) module.enable();
            send(Formatting.GREEN + "Global chat on." + Formatting.RESET);
        } else if (args.length >= 2 && args[1].equalsIgnoreCase("off")) {
            if (module.isEnabled()) module.disable();
            send(Formatting.GRAY + "Global chat off." + Formatting.RESET);
        } else {
            GlobalChat.get().status();
        }
    }
}
