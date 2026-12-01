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
            send(Formatting.RED + args[1] + " isn't on this server's player list." + Formatting.RESET);
            return;
        }
        String name = entry.getProfile().name();
        Text role = PlayerInfo.role(entry);

        send(Formatting.GRAY + "--- " + Formatting.WHITE + name + Formatting.GRAY + " ---");
        ChatHandler.display(Text.literal(Formatting.GRAY + "Role: ")
                .append(role == null ? Text.literal(Formatting.WHITE + "None shown") : role));
        send(Formatting.GRAY + "Game mode: " + Formatting.WHITE + PlayerInfo.gameMode(entry));
        send(Formatting.GRAY + "Ping: " + Formatting.WHITE + entry.getLatency() + " ms");
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player.getUuid().equals(entry.getProfile().id())) {
                send(Formatting.GRAY + "Distance: " + Formatting.WHITE + String.format(Locale.ROOT, "%.1f blocks", mc.player.distanceTo(player))
                        + Formatting.GRAY + ", health: " + Formatting.WHITE + String.format(Locale.ROOT, "%.1f", player.getHealth() + player.getAbsorptionAmount()));
            }
        }
    }
}
