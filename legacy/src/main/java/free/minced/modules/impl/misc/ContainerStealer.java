package free.minced.modules.impl.misc;

import free.minced.compat.MathUtil;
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
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.screen.ChestScreenHandler;
import net.minecraft.inventory.slot.Slot;
import free.minced.compat.SlotActionType;
//? if >=1.12
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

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
            if (mc.player.openScreenHandler instanceof ChestScreenHandler chest) {
                // the chest's title (a server's custom name, e.g. its auction menu, or "Chest")
                String title = chest.getInventory().getName().asUnformattedString();
                for (int i = 0; i < chest.getInventory().getInvSize(); i++) {
                    Slot slot = chest.getSlot(i);
                    if (slot.hasStack()
                            && timer.every(delay.getValue().intValue() + (randomDelay.isEnabled() && delay.getValue().intValue() != 0 ? rnd.nextInt(delay.getValue().intValue()) : 0))
                            && !(title.contains("Аукцион") || title.contains("покупки"))) {
                        mc.interactionManager.clickSlot(mc.player.openScreenHandler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
                        autoMystDelay.reset();
                    }
                }
                if (isContainerEmpty(chest) && autoClose.isEnabled())
                    mc.player.closeHandledScreen();
            }

            if (autoMyst.isEnabled() && mc.currentScreen == null && autoMystDelay.passedMs(3000)) {
                for (BlockEntity be : getBlockEntities()) {
                    if (be instanceof EnderChestBlockEntity) {
                        Vec3d center = MathUtil.ofCenter(be.getPos());
                        if (mc.player.squaredDistanceTo(center.x, center.y, center.z) > 39)
                            continue;
                        BlockHitResult hit = new BlockHitResult(center.add(MathHandler.random(-0.4f, 0.4f), 0.375, MathHandler.random(-0.4f, 0.4f)), Direction.UP, be.getPos());
                        //? if >=1.12 {
                        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
                        mc.player.swingHand(Hand.MAIN_HAND);
                        //?} else {
                        /*mc.interactionManager.interactBlock(mc.player, hit);
                        mc.player.swingHand();
                        *///?}
                        break;
                    }
                }
            }
        }
    }



    /** Block entities in the loaded chunks (the world keeps one list of them on old versions). */
    public static List<BlockEntity> getBlockEntities() {
        return new ArrayList<>(mc.world.blockEntities);
    }

    private boolean isContainerEmpty(ChestScreenHandler container) {
        // the container's own slots (27 or 54, any row count); size() was never 90, so double chests closed half-full
        for (int i = 0; i < container.getInventory().getInvSize(); i++)
            if (container.getSlot(i).hasStack()) return false;
        return true;
    }
}
