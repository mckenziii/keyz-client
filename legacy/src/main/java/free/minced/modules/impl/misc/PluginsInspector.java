package free.minced.modules.impl.misc;

import free.minced.events.Event;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.chat.ChatHandler;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.network.packet.c2s.play.RequestCommandCompletionsC2SPacket;
import net.minecraft.network.packet.s2c.play.CommandSuggestionsS2CPacket;


@ModuleDescriptor(name = "PluginsInspector", category = ModuleCategory.MISC)
public class PluginsInspector extends Module {

    int delay = 0;

    private final String[] knownPlugins = {
            "matrix",
            "aac5",
            "alice",
            "vulcan",
            "kauri",
            "spartan",
            "polar",
            "horizon",
            "intave",
            "prostoac",
            "tesla",
            "buzz",
            "grimac",
            "grim",
            "aac",
            "nocheatplus",
            "anticheatreloaded",
            "negativity",
            "cheatminecore",
            "cmcore",
            "themis"
    };

    @Override
    public void onEvent(Event event) {
        if (event instanceof UpdatePlayerEvent updatePlayerEvent) {
            delay++;
            if (delay > 40) {
                ChatHandler.display("Failed to retrieve plugin list");
                delay = 0;
                this.setEnabled(false);
            }
        } else if (event instanceof PacketEvent packetEvent) {
            if (packetEvent.getPacket() instanceof CommandSuggestionsS2CPacket commandSuggestionsS2CPacket) {
                // old servers answer a tab completion of "/" with every command ("/plugin:command" for plugin commands)
                Set<String> plugins = Arrays.stream(commandSuggestionsS2CPacket.getSuggestions())
                        .map(cmd -> {
                            String[] command = cmd.split(":");
                            if (command.length > 1) {
                                return command[0].replace("/", "");
                            } else {
                                return null;
                            }
                        })
                        .filter(Objects::nonNull)
                        .sorted()
                        .collect(Collectors.toCollection(LinkedHashSet::new));

                if (!plugins.isEmpty()) {
                    StringBuilder pluginsString = new StringBuilder();
                    for (String plugin : plugins) {
                        String formattedPlugin;
                        if (Arrays.stream(knownPlugins).map(String::toLowerCase).collect(java.util.stream.Collectors.toList()).contains(plugin.toLowerCase())) {
                            formattedPlugin = "§a" + plugin;
                        } else {
                            formattedPlugin = "§c" + plugin;
                        }
                        if (pluginsString.length() > 0) {
                            pluginsString.append(", ");
                        }
                        pluginsString.append(formattedPlugin);
                    }
                    String result = pluginsString.toString();

                    ChatHandler.display(String.format("Plugins §7(§8%s§7): %s", plugins.size(), result));
                } else {
                    ChatHandler.display("Failed to retrieve plugin list!");
                }
                this.setEnabled(false);
            }
        }
    }

    @Override
    public void onDisable() {
        delay = 0;
        super.onDisable();
    }

    @Override
    public void onEnable() {
        //? if >=1.12 {
        IHolder.sendPacket(new RequestCommandCompletionsC2SPacket("/", null, false));
        //?} else
        /*IHolder.sendPacket(new RequestCommandCompletionsC2SPacket("/"));*/
        super.onEnable();
    }
}