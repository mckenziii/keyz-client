package free.minced.modules.impl.misc;

import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.globalchat.GlobalChat;

/**
 * KeYZ global chat: type ",message" to talk to every KeYZ user, on any server or game version.
 * On by default (turned on before your config loads, so a saved "off" still wins).
 */
@ModuleDescriptor(name = "GlobalChat", category = ModuleCategory.MISC)
public class GlobalChatModule extends Module {

    @Override
    public void onEnable() {
        super.onEnable();
        GlobalChat.get().start();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        GlobalChat.get().stop();
    }
}
