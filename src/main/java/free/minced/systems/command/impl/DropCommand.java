package free.minced.systems.command.impl;


import free.minced.systems.SharedClass;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandInfo;
import net.minecraft.world.inventory.ClickType;


@CommandInfo(name = "Drop", description = "clean's inventory", aliases = {"drop", "dropall", "clean"})

public class DropCommand extends Command {

    @Override
    public void execute(String[] args) {
        if (args.length == 1) {
            SharedClass.run(() -> {
                for (int i = 5; i <= 45; i++) {
                    mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, i, 1, ClickType.THROW, mc.player);
                }
            });
        } else if (args.length == 2) {
            try {
                int delay = Integer.parseInt(args[1]);
                SharedClass.run(() -> {
                    for (int i = 5; i <= 45; i++) {
                        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, i, 1, ClickType.THROW, mc.player);
                    }
                }, delay);
            } catch (NumberFormatException e) {
                error(".drop delay requires a number");
            }
        } else {
            error(".drop delay [.drop 5 / .drop]");
        }
    }
}