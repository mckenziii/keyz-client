package free.minced.systems.command.impl;

import free.minced.compat.Compat;

import free.minced.primary.chat.ChatHandler;
import free.minced.systems.FileHandler;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandInfo;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.PlayerInfo;

@CommandInfo(name = "Parser", description = "parse a player's list", aliases = {"parse", "parser"})
public class ParseCommand extends Command {
    public final File PARSE_DATA = new File(FileHandler.DIRECTORY, free.minced.Minced.NAME + "/");

    @Override
    public void execute(String[] args) {
        String serverIP = "unknown_server";
        if (mc.getConnection().getServerData()!= null && mc.getConnection().getServerData().ip!= null)
            serverIP = mc.getConnection().getServerData().ip.replace(':', '_');

        String randomSuffix = generateRandomString(5);
        String fileName = "parser_out_" + serverIP + "-" + new SimpleDateFormat("dd.MM.yyyy").format(new Date()) + "-" + randomSuffix + ".txt";

        File file = new File(new File(FileHandler.DIRECTORY, ""), fileName);

        try {
            file.createNewFile();
            OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8);
            writer.write("Server: " + mc.getConnection().getServerData().ip + "\n");
            writer.write("Date: " + new SimpleDateFormat("dd.MM.yyyy").format(new Date()) + "\n\n");

            List<PlayerInfo> sortedPlayers = new ArrayList<>(mc.getConnection().getOnlinePlayers());
            sortedPlayers.sort((player1, player2) -> {
                String prefix1 = player1.getTeam().getPlayerPrefix().getString();
                String prefix2 = player2.getTeam().getPlayerPrefix().getString();
                return prefix2.compareTo(prefix1);
            });

            Map<String, List<String>> ranks = new HashMap<>();
            for (PlayerInfo entry : sortedPlayers) {
                String prefix = ChatFormatting.stripFormatting(entry.getTeam().getPlayerPrefix().getString());
                String name = ChatFormatting.stripFormatting(Compat.profileName(entry.getProfile()));
                if (!ranks.containsKey(prefix)) {
                    ranks.put(prefix, new ArrayList<>());
                }
                ranks.get(prefix).add(name);
            }

            for (Map.Entry<String, List<String>> entry : ranks.entrySet()) {
                writer.write(entry.getKey() + " {\n");
                for (String name : entry.getValue()) {
                    writer.write("   " + name + "\n");
                }
                writer.write("}\n\n");
            }

            writer.close();
            ChatHandler.display(ChatFormatting.GREEN + "Tab was successfully saved in " + ChatFormatting.WHITE + file.getPath());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private String generateRandomString(int length) {
        char[] chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < length; i++) {
            char c = chars[random.nextInt(chars.length)];
            sb.append(c);
        }
        return sb.toString();
    }
}
