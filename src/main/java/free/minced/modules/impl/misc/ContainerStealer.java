package free.minced.modules.impl.misc;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.math.MathHandler;
import free.minced.primary.time.TimerHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;

@ModuleDescriptor(name = "ContainerStealer", category = ModuleCategory.MISC)
public class ContainerStealer extends Module {

    public final NumberSetting delay = new NumberSetting("Delay",this,0,0,1500,0.1f);
    private final BooleanSetting randomDelay = new BooleanSetting("Random Delay", this, false);

    private final BooleanSetting autoClose = new BooleanSetting("Auto Close", this, false);

    private final BooleanSetting autoMyst = new BooleanSetting("Auto Myst", this, false);

    public final List<String> items = new ArrayList<>();
    private final TimerHandler autoMystDelay = new TimerHandler();
    private final TimerHandler timer = new TimerHandler();
    private final Random rnd = new Random();

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {
            if (mc.player.containerMenu instanceof ChestMenu chest) {
                for (int i = 0; i < chest.getContainer().getContainerSize(); i++) {
                    Slot slot = chest.getSlot(i);
                    if (slot.hasItem()
                            && timer.every(delay.getValue().intValue() + (randomDelay.isEnabled() && delay.getValue().intValue() != 0 ? rnd.nextInt(delay.getValue().intValue()) : 0))
                            && !(mc.screen.getTitle().getString().contains("Аукцион") || mc.screen.getTitle().getString().contains("покупки"))) {
                        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, i, 0, ClickType.QUICK_MOVE, mc.player);
                        autoMystDelay.reset();
                    }
                }
                if (isContainerEmpty(chest) && autoClose.isEnabled())
                    mc.player.closeContainer();
            }

            if (autoMyst.isEnabled() && mc.screen == null && autoMystDelay.passedMs(3000)) {
                for (BlockEntity be : getBlockEntities()) {
                    if (be instanceof EnderChestBlockEntity) {
                        if (mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos())) > 39)
                            continue;
                        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()).add(MathHandler.random(-0.4f, 0.4f), 0.375, MathHandler.random(-0.4f, 0.4f)), Direction.UP, be.getBlockPos(), false));
                        free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);
                        break;
                    }
                }
            }
        }
    }



    public static List<LevelChunk> getLoadedChunks() {
        List<LevelChunk> chunks = new ArrayList<>();
        int viewDist = mc.options.renderDistance().get();
        for (int x = -viewDist; x <= viewDist; x++) {
            for (int z = -viewDist; z <= viewDist; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow((int) mc.player.getX() / 16 + x, (int) mc.player.getZ() / 16 + z);

                if (chunk != null) chunks.add(chunk);
            }
        }
        return chunks;
    }

    public static List<BlockEntity> getBlockEntities() {
        List<BlockEntity> list = new ArrayList<>();
        for (LevelChunk chunk : getLoadedChunks())
            list.addAll(chunk.getBlockEntities().values());

        return list;
    }
    private boolean isContainerEmpty(ChestMenu container) {
        // the container's own slots (27 or 54, any row count); size() was never 90, so double chests closed half-full
        for (int i = 0; i < container.getContainer().getContainerSize(); i++)
            if (container.getSlot(i).hasItem()) return false;
        return true;
    }
}
