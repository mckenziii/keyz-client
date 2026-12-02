package free.minced.systems.command.impl;


import free.minced.systems.SharedClass;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandInfo;
import free.minced.compat.SlotActionType;


@CommandInfo(name = "Drop", description = "clean's inventory", aliases = {"drop", "dropall", "clean"})

public class DropCommand extends Command {

    /** Throws out slots 5-45 (armor, inventory, hotbar, offhand); 1.8 has no offhand, so its last slot is 44. */
    private static void dropAll() {
        if (mc.player == null || mc.interactionManager == null) return;
        int last = Math.min(45, mc.player.openScreenHandler.slots.size() - 1);
        for (int i = 5; i <= last; i++) {
            mc.interactionManager.clickSlot(mc.player.openScreenHandler.syncId, i, 1, SlotActionType.THROW, mc.player);
        }
    }

    @Override
    public void execute(String[] args) {
        if (args.length == 1) {
            SharedClass.run(DropCommand::dropAll);
        } else if (args.length == 2) {
            try {
                int delay = Integer.parseInt(args[1]);
                SharedClass.run(DropCommand::dropAll, delay);
            } catch (NumberFormatException e) {
                error(".drop delay requires a number");
            }
        } else {
            error(".drop delay [.drop 5 / .drop]");
        }
    }
}