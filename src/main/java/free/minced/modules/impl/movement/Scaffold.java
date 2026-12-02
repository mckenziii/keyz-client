package free.minced.modules.impl.movement;

import free.minced.compat.Compat;

import free.minced.events.Event;
import free.minced.events.impl.player.TickEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.game.InventoryHandler;
import free.minced.primary.game.MobilityHandler;
import free.minced.primary.time.TimerHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


@ModuleDescriptor(name = "Scaffold", category = ModuleCategory.MISC)
public class Scaffold extends Module {
    private final BooleanSetting silent = new BooleanSetting("Silent", this, false);

    private final TimerHandler timer = new TimerHandler();
    private BlockPosWithFacing currentblock;
    /** -999 = no remembered height; 0 made it look for a block at y=0, so nothing was placed unless you jumped. */
    private int prevY = -999;

    @Override
    public void onEnable() {
        prevY = -999;
        super.onEnable();
    }

    @Override
    public void onEvent(Event e) {
        if (e instanceof TickEvent event) {

            preAction();
            postAction();

        }

    }

    public void preAction() {
        currentblock = null;

        if (prePlace(false) == -1) return;

        if (mc.options.keyJump.isDown() && !MobilityHandler.isMoving())
            prevY = (int) (Math.floor(mc.player.getY() - 1));

        if (MobilityHandler.isMoving()) {
            if (mc.options.keyJump.isDown()) {
                prevY = (int) (Math.floor(mc.player.getY() - 1));
            } else if (mc.player.onGround()) {
                mc.player.jumpFromGround();
            }
        }

        BlockPos blockPos2 = prevY != -999 ?
                BlockPos.containing(mc.player.getX(), prevY, mc.player.getZ())
                : new BlockPos((int) Math.floor(mc.player.getX()), (int) (Math.floor(mc.player.getY() - 1)), (int) Math.floor(mc.player.getZ()));

        if (!mc.level.getBlockState(blockPos2).canBeReplaced()) return;

        currentblock = checkNearBlocksExtended(blockPos2);
    }

    public static Vec3 getEyesPos(@NotNull Entity entity) {
        return new Vec3(entity.getX(), entity.getY(), entity.getZ()).add(0, entity.getEyeHeight(entity.getPose()), 0);
    }

    public static float @NotNull [] calculateAngle(Vec3 to) {
        return calculateAngle(getEyesPos(mc.player), to);
    }

    public static float @NotNull [] calculateAngle(@NotNull Vec3 from, @NotNull Vec3 to) {
        double difX = to.x - from.x;
        double difY = (to.y - from.y) * -1.0;
        double difZ = to.z - from.z;
        double dist = Mth.sqrt((float) (difX * difX + difZ * difZ));

        float yD = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(difZ, difX)) - 90.0);
        float pD = (float) Mth.clamp(Mth.wrapDegrees(Math.toDegrees(Math.atan2(difY, dist))), -90f, 90f);

        return new float[]{yD, pD};
    }

    public void postAction() {
        float offset = 0.3f;

        if (mc.level.getBlockCollisions(mc.player, mc.player.getBoundingBox().inflate(-offset, 0, -offset).move(0, -0.5, 0)).iterator().hasNext())
            return;

        if (currentblock == null) return;
        int prevItemSwap = Compat.selectedSlot(mc.player.getInventory());

        int prevItem = prePlace(true);

        if (prevItem != -1) {
            timer.reset();

            BlockHitResult bhr = new BlockHitResult(new Vec3((double) currentblock.position().getX() + Math.random(), currentblock.position().getY() + 0.99f, (double) currentblock.position().getZ() + Math.random()), currentblock.facing(), currentblock.position(), false);


            float[] rotations = calculateAngle(bhr.getLocation());
            IHolder.sendPacket(new ServerboundMovePlayerPacket.PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), rotations[0], rotations[1], mc.player.onGround(), false));


            mc.gameMode.useItemOn(mc.player, prevItem == -2 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, bhr);

            free.minced.primary.IHolder.sendPacket(new ServerboundSwingPacket(prevItem == -2 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));

            prevY = currentblock.position().getY();

            IHolder.sendPacket(new ServerboundMovePlayerPacket.PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround(), false));




            if (silent.isEnabled()) {
                Compat.setSelectedSlot(mc.player.getInventory(), prevItemSwap);
            }
        }

    }

    public static @Nullable BlockPosWithFacing checkNearBlocks(@NotNull BlockPos blockPos) {
        if (mc.level.getBlockState(blockPos.offset(0, -1, 0)).isSolid())
            return new BlockPosWithFacing(blockPos.offset(0, -1, 0), Direction.UP);

        else if (mc.level.getBlockState(blockPos.offset(-1, 0, 0)).isSolid())
            return new BlockPosWithFacing(blockPos.offset(-1, 0, 0), Direction.EAST);

        else if (mc.level.getBlockState(blockPos.offset(1, 0, 0)).isSolid())
            return new BlockPosWithFacing(blockPos.offset(1, 0, 0), Direction.WEST);

        else if (mc.level.getBlockState(blockPos.offset(0, 0, 1)).isSolid())
            return new BlockPosWithFacing(blockPos.offset(0, 0, 1), Direction.NORTH);

        else if (mc.level.getBlockState(blockPos.offset(0, 0, -1)).isSolid())
            return new BlockPosWithFacing(blockPos.offset(0, 0, -1), Direction.SOUTH);
        return null;
    }

    private BlockPosWithFacing checkNearBlocksExtended(BlockPos blockPos) {
        BlockPosWithFacing ret;

        ret = checkNearBlocks(blockPos);
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(-1, 0, 0));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(1, 0, 0));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(0, 0, 1));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(0, 0, -1));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(-2, 0, 0));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(2, 0, 0));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(0, 0, 2));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(0, 0, -2));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(0, -1, 0));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(1, -1, 0));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(-1, -1, 0));
        if (ret != null) return ret;

        ret = checkNearBlocks(blockPos.offset(0, -1, 1));
        if (ret != null) return ret;

        return checkNearBlocks(blockPos.offset(0, -1, -1));
    }

    public static SearchInvResult findInHotBar(Searcher searcher) {
        if (mc.player != null) {
            for (int i = 0; i < 9; ++i) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (searcher.isValid(stack)) {
                    return new SearchInvResult(i, true, stack);
                }
            }
        }

        return SearchInvResult.notFound();
    }

    private int prePlace(boolean swap) {
        if (mc.player == null || mc.level == null)
            return -1;

        if (mc.player.getOffhandItem().getItem() instanceof BlockItem bi && !bi.getBlock().defaultBlockState().canBeReplaced())
            return -2;

        if (mc.player.getMainHandItem().getItem() instanceof BlockItem bi && !bi.getBlock().defaultBlockState().canBeReplaced())
            return Compat.selectedSlot(mc.player.getInventory());

        int prevSlot = Compat.selectedSlot(mc.player.getInventory());

        SearchInvResult hotbarResult = findInHotBar(i -> i.getItem() instanceof BlockItem bi && !bi.getBlock().defaultBlockState().canBeReplaced());

        if (swap) hotbarResult.switchTo();

        if (!hotbarResult.found()) return -1;

        return prevSlot;
    }


    public record BlockPosWithFacing(BlockPos position, Direction facing) {
    }

    public interface Searcher {
        boolean isValid(ItemStack stack);
    }

    public record SearchInvResult(int slot, boolean found, ItemStack stack) {
        private static final SearchInvResult NOT_FOUND_RESULT = new SearchInvResult(-1, false, null);

        public static SearchInvResult notFound() {
            return NOT_FOUND_RESULT;
        }

        public static SearchInvResult inOffhand(ItemStack stack) {
            return new SearchInvResult(999, true, stack);
        }

        @SuppressWarnings("BooleanMethodIsAlwaysInverted")
        public boolean isHolding() {
            if (mc.player == null) return false;

            return Compat.selectedSlot(mc.player.getInventory()) == slot;
        }

        public boolean isInHotBar() {
            return slot < 9;
        }

        public void switchTo() {
            InventoryHandler.switchTo(slot);
        }

    }
}
