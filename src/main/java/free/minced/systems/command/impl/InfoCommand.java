package free.minced.systems.command.impl;

import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.PlayerInfo;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandHandler;
import free.minced.systems.command.api.CommandInfo;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

@CommandInfo(name = "Info", description = "a player's game mode, server role and ping (.info <player>)", aliases = {"info", "whois", "gm"})
public class InfoCommand extends Command {
    @Override
    public void execute(String[] args) {
        if (args.length < 2) {
            error(CommandHandler.PREFIX + "info <player>");
            return;
        }
        PlayerListEntry entry = PlayerInfo.entry(args[1]);
        if (entry == null) {
            // the tab list is case-sensitive; try ignoring case
            for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) {
                if (e.getProfile().name().equalsIgnoreCase(args[1])) entry = e;
            }
        }
        if (entry == null) {
            ChatHandler.display(ChatHandler.line(ChatHandler.KEY, args[1], ChatHandler.ERR, " isn't on this server's player list."));
            return;
        }
        String name = entry.getProfile().name();
        Text role = PlayerInfo.role(entry);
        String mode = PlayerInfo.gameMode(entry);
        int ping = entry.getLatency();

        ChatHandler.display(Text.empty().append(ChatHandler.themeGradient(name)).append(Text.literal(" info").formatted(ChatHandler.NOTE)));
        ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Role: ").append(role == null ? Text.literal("none shown").formatted(Formatting.DARK_GRAY) : role));
        ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Game mode: ", modeColor(mode), mode));
        ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Ping: ", ping < 80 ? Formatting.GREEN : ping < 150 ? Formatting.YELLOW : Formatting.RED, ping + " ms"));
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player.getUuid().equals(entry.getProfile().id())) {
                float health = player.getHealth() + player.getAbsorptionAmount();
                ChatHandler.show(ChatHandler.line(ChatHandler.NOTE, "  Distance: ", ChatHandler.KEY, String.format(Locale.ROOT, "%.1f blocks", mc.player.distanceTo(player)),
                        ChatHandler.NOTE, "  Health: ", health > 15 ? Formatting.GREEN : health > 7 ? Formatting.YELLOW : Formatting.RED, String.format(Locale.ROOT, "%.1f", health)));
            }
        }
    }

    private static Formatting modeColor(String mode) {
        return switch (mode) {
            case "Survival" -> Formatting.GREEN;
            case "Creative" -> Formatting.GOLD;
            case "Adventure" -> Formatting.AQUA;
            case "Spectator" -> Formatting.GRAY;
            default -> Formatting.DARK_GRAY;
        };
    }
}
