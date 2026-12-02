package free.minced.systems.command.impl;



import free.minced.primary.chat.ChatHandler;
import free.minced.primary.game.InventoryHandler;
import free.minced.systems.command.Command;
import free.minced.systems.command.api.CommandInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * @author jbk
 */
@CommandInfo(name = "EClip", description = "Elytra clip", aliases = {"eclip", "elytraclip"})
public final class EClipCommand extends Command {

    @Override
    public void execute(String[] args) {
        if (args.length == 2) {
            try {
                int delay = Integer.parseInt(args[1]);
                execute(delay);
            } catch (NumberFormatException e) {
                error(".eclip delay requires a number");
            }
        } else {
            error(".eclip y [.eclip 5 / .eclip -5]");
        }

    }

    private void executeDown() {
        int i;
        float y = 0.0f;
        for (i = 1; i < 255; ++i) {
            if (mc.level.getBlockState(BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()).offset(0, -i, 0)) == Blocks.AIR.defaultBlockState()) {
                y = -i - 1;
                break;
            }
            if (mc.level.getBlockState(BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()).offset(0, -i, 0)) == Blocks.BEDROCK.defaultBlockState()) {
                ChatHandler.display(ChatFormatting.RED + "Можно телепортироваться только под бедрок");
                ChatHandler.display(ChatFormatting.RED + ".eclip bedrock");
                return;
            }
        }
        execute(y);
    }

    private void executeDown(float y) {
        int i;
        float tempY = 0.0f;
        for (i = 1; i < 255; ++i) {
            if (mc.level.getBlockState(BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()).offset(0, -i, 0)) == Blocks.AIR.defaultBlockState()) {
                tempY = -i - 1;
                break;
            }
            if (mc.level.getBlockState(BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()).offset(0, -i, 0)) == Blocks.BEDROCK.defaultBlockState()) {
                ChatHandler.display(ChatFormatting.RED + "Можно телепортироваться только под бедрок");
                ChatHandler.display(ChatFormatting.RED + ".eclip bedrock");
                return;
            }
        }
        if (tempY == 0.0f) tempY = y;
        execute(tempY);
    }

    private void executeUp() {
        int i;
        float y = 0.0f;
        for (i = 4; i < 255; ++i) {
            if (mc.level.getBlockState(BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()).offset(0, i, 0)) != Blocks.AIR.defaultBlockState()) {
                continue;
            }
            y = i + 1;
            break;
        }
        execute(y);
    }

    private void executeUp(float y) {
        int i;
        float tempY = 0.0f;
        for (i = 4; i < 255; ++i) {
            if (mc.level.getBlockState(BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()).offset(0, i, 0)) != Blocks.AIR.defaultBlockState()) {
                continue;
            }
            tempY = i + 1;
            break;
        }
        if (tempY == 0.0f) tempY = y;
        execute(tempY);
    }
    private void execute(float y) {
        int elytra;

        if ((elytra = InventoryHandler.findItemInInventory(Items.ELYTRA).slot()) == -1) {
            ChatHandler.display(ChatFormatting.RED + "Вам нужны элитры в инвентаре!");
            return;
        }
        if (elytra != -2) {
            mc.gameMode.handleInventoryMouseClick(0, elytra, 1, ClickType.PICKUP, mc.player);
            mc.gameMode.handleInventoryMouseClick(0, 6, 1, ClickType.PICKUP, mc.player);
        }

        free.minced.primary.IHolder.sendPacket(new ServerboundMovePlayerPacket.Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, false));
        free.minced.primary.IHolder.sendPacket(new ServerboundMovePlayerPacket.Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, false));
        free.minced.primary.IHolder.sendPacket(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
        free.minced.primary.IHolder.sendPacket(new ServerboundMovePlayerPacket.Pos(mc.player.getX(), mc.player.getY() + (double) y, mc.player.getZ(), false, false));
        free.minced.primary.IHolder.sendPacket(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));

        if (elytra != -2) {
            mc.gameMode.handleInventoryMouseClick(0, 6, 1, ClickType.PICKUP, mc.player);
            mc.gameMode.handleInventoryMouseClick(0, elytra, 1, ClickType.PICKUP, mc.player);
        }

        mc.player.setPos(mc.player.getX(), mc.player.getY() + (double) y, mc.player.getZ());
    }
}
