package free.minced.systems.command.impl;

import free.minced.compat.Compat;

import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.PlayerInfo;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandHandler;
import free.minced.systems.command.api.CommandInfo;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

@CommandInfo(name = "Info", description = "a player's game mode, server role and ping (.info <player>)", aliases = {"info", "whois", "gm"})
public class InfoCommand extends Command {
    @Override
    public void execute(String[] args) {
        if (args.length < 2) {
            error(CommandHandler.PREFIX + "info <player>");
            return;
        }
        net.minecraft.client.multiplayer.PlayerInfo entry = PlayerInfo.entry(args[1]);
        if (entry == null) {
            // the tab list is case-sensitive; try ignoring case
            for (net.minecraft.client.multiplayer.PlayerInfo e : mc.getConnection().getOnlinePlayers()) {
                if (Compat.profileName(e.getProfile()).equalsIgnoreCase(args[1])) entry = e;
            }
        }
        if (entry == null) {
            ChatHandler.display(ChatHandler.line(ChatHandler.KEY, args[1], ChatHandler.ERR, " isn't on this server's player list."));
            return;
        }
        String name = Compat.profileName(entry.getProfile());
        Component role = PlayerInfo.role(entry);
        String mode = PlayerInfo.gameMode(entry);
        int ping = entry.getLatency();

        ChatHandler.display(Component.empty().append(ChatHandler.themeGradient(name)).append(Component.literal(" info").withStyle(ChatHandler.NOTE)));
        ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Role: ").append(role == null ? Component.literal("none shown").withStyle(ChatFormatting.DARK_GRAY) : role));
        ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Game mode: ", modeColor(mode), mode));
        ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Ping: ", ping < 80 ? ChatFormatting.GREEN : ping < 150 ? ChatFormatting.YELLOW : ChatFormatting.RED, ping + " ms"));
        for (Player player : mc.level.players()) {
            if (player.getUUID().equals(Compat.profileId(entry.getProfile()))) {
                float health = player.getHealth() + player.getAbsorptionAmount();
                ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Distance: ", ChatHandler.KEY, String.format(Locale.ROOT, "%.1f blocks", mc.player.distanceTo(player)),
                        ChatHandler.NOTE, "  Health: ", health > 15 ? ChatFormatting.GREEN : health > 7 ? ChatFormatting.YELLOW : ChatFormatting.RED, String.format(Locale.ROOT, "%.1f", health)));
            }
        }
    }

    private static ChatFormatting modeColor(String mode) {
        return switch (mode) {
            case "Survival" -> ChatFormatting.GREEN;
            case "Creative" -> ChatFormatting.GOLD;
            case "Adventure" -> ChatFormatting.AQUA;
            case "Spectator" -> ChatFormatting.GRAY;
            default -> ChatFormatting.DARK_GRAY;
        };
    }
}
