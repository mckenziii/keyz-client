package free.minced.systems.command.impl;

import free.minced.systems.macros.MacrosHandler;
import free.minced.Minced;
import free.minced.primary.chat.ChatHandler;
import free.minced.primary.other.KeyHandler;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandInfo;
import free.minced.systems.macros.Macros;

import java.util.Arrays;
import net.minecraft.ChatFormatting;

@CommandInfo(name = "Macros", description = "Macros management", aliases = {"macro", "macros"})
public class MacrosCommand extends Command {
    @Override
    public void execute(String[] args) {
        if (args.length == 1) {
            sendErrorMessage();
        } else {
            switch (args[1].toLowerCase()) {
                case "add" -> addMacros(args);
                case "remove", "del", "delete" -> removeMacros(args);
                case "list" -> displayMacrosList();
                case "clear" -> clearMacrosList();
            }
        }
    }

    public void clearMacrosList() {
        MacrosHandler.macrosList.clear();
        ChatHandler.display("The list of macros has been cleared!");
        Minced.getInstance().getConfigHandler().saveAutoCfg();
    }

    public void displayMacrosList() {

        if (MacrosHandler.macrosList.isEmpty()) {
            ChatHandler.display("Macros list is empty :(");
        } else {
            for (Macros macros : MacrosHandler.macrosList) {
                ChatHandler.display(ChatFormatting.GRAY + String.valueOf(ChatFormatting.BOLD) + "> " + ChatFormatting.WHITE + "%s [%s]: %s".formatted(
                        ChatFormatting.GRAY + macros.getName() + ChatFormatting.RESET,
                        KeyHandler.getKeyboardKey(macros.getKey()),
                        ChatFormatting.GRAY + macros.getMessage() + ChatFormatting.RESET));
            }
        }
    }

    public void removeMacros(String[] args) {


        if (args.length != 3) {
            sendErrorMessage();
        } else {
            String name = args[2];
            Macros macros = Minced.getInstance().getMacrosHandler().get(name);

            if (macros == null) {
                ChatHandler.display("A macro with the name %s was not found!".formatted(name));
            } else {
                MacrosHandler.macrosList.remove(macros);
                ChatHandler.display("Macro %s was deleted!".formatted(name));
                Minced.getInstance().getConfigHandler().saveAutoCfg();
            }
        }
    }

    public void addMacros(String[] args) {


        if (args.length < 5) {
            sendErrorMessage();
        } else {

            String name = args[2];
            String keyName = args[3];
            String message = String.join(" ", Arrays.copyOfRange(args, 4, args.length));

            int key = KeyHandler.getKeyIndex(keyName);

            // key exists check
            if (key == - 1) {
                ChatHandler.display("Кнопки с именем %s не существует!".formatted(name));
                return;
            }

            Macros macros = new Macros(name, key, message);
            if (Minced.getInstance().getMacrosHandler().get(macros.getName()) != null) {
                ChatHandler.display("Макрос %s уже существует!".formatted(name));
            } else {
                MacrosHandler.macrosList.add(macros);
                ChatHandler.display("Макрос %s был добавлен!".formatted(name));
                Minced.getInstance().getConfigHandler().saveAutoCfg();
            }
        }
    }

    public void sendErrorMessage() {
        error();
        ChatHandler.display(ChatFormatting.GRAY + ".macros add " + ChatFormatting.WHITE + "<name> <key> <message>");
        ChatHandler.display(ChatFormatting.GRAY + ".macros remove/del/delete " + ChatFormatting.WHITE + "<name>");
        ChatHandler.display(ChatFormatting.GRAY + ".macros list");
        ChatHandler.display(ChatFormatting.GRAY + ".macros clear");
    }
}