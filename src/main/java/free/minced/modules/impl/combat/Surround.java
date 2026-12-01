package free.minced.modules.impl.combat;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.game.CrystalUtil;
import free.minced.primary.game.KeyPresser;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;

import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Surrounds your feet with obsidian so crystals can't be placed next to you. Places the block under each spot
 * first if it's missing, re-places blocks that get broken while it's on, and turns off when you jump.
 */
@ModuleDescriptor(name = "Surround", category = ModuleCategory.COMBAT)
public class Surround extends Module {

    public final ModeSetting input = new ModeSetting("Input", this, "Key Presses", "Key Presses", "Packets");
    public final NumberSetting blocksPerTick = new NumberSetting("Blocks Per Tick", this, 4, 1, 8, 1);
    public final BooleanSetting center = new BooleanSetting("Center", this, true);
    public final BooleanSetting disableOnJump = new BooleanSetting("Disable On Jump", this, true);
    public final BooleanSetting switchBack = new BooleanSetting("Switch Back", this, true);
    public final BooleanSetting render = new BooleanSetting("Render", this, true);

    private double startY;
    private final List<BlockPos> missing = new ArrayList<>();

    @Override
    public void onEnable() {
        super.onEnable();
        if (mc.player == null) return;
        startY = mc.player.getY();
        if (center.isEnabled() && mc.player.isOnGround()) {
            // stand in the middle of the block so the four sides are the only blocks you touch
            double x = MathHelper.floor(mc.player.getX()) + 0.5, z = MathHelper.floor(mc.player.getZ()) + 0.5;
            mc.player.setPosition(x, mc.player.getY(), z);
            mc.player.setVelocity(0, mc.player.getVelocity().y, 0);
        }
    }

    @Override
    public void onEvent(Event event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        if (event instanceof UpdatePlayerEvent) {
            if (disableOnJump.isEnabled() && mc.player.getY() > startY + 0.4) {
                disable();
                return;
            }
            tick();
        } else if (event instanceof Render3DEvent && render.isEnabled()) {
            Color color = getTheme().getAccentColor();
            for (BlockPos pos : missing) {
                DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(new Box(pos), color, 2f));
            }
        }
    }

    private void tick() {
        missing.clear();
        missing.addAll(missingBlocks());
        if (missing.isEmpty()) return;

        boolean keys = input.is("Key Presses");
        if (keys && (!KeyPresser.canPress() || KeyPresser.isBusy())) return;
        int slot = CrystalUtil.hotbarSlot(Surround::isSurroundBlock);
        if (slot == -1) return;

        int previous = mc.player.getInventory().getSelectedSlot();
        int placed = 0;
        BlockState obsidian = Blocks.OBSIDIAN.getDefaultState();
        for (BlockPos pos : missing) {
            if (placed >= blocksPerTick.getValue().intValue()) break;
            BlockHitResult click = CrystalUtil.placeClick(pos, obsidian);
            if (click == null) continue; // nothing to place against yet, or something standing there
            if (placed == 0) CrystalUtil.select(slot, keys);
            CrystalUtil.use(click, Hand.MAIN_HAND, keys);
            placed++;
        }
        if (placed == 0 || !switchBack.isEnabled() || previous == slot) return;
        if (keys) KeyPresser.sequence(() -> { }, () -> KeyPresser.selectHotbar(previous));
        else mc.player.getInventory().setSelectedSlot(previous);
    }

    /** The spots around your feet still to fill, supports (the block under a spot) first. */
    private List<BlockPos> missingBlocks() {
        Box box = mc.player.getBoundingBox();
        int y = MathHelper.floor(box.minY + 0.1);
        Set<BlockPos> feet = new LinkedHashSet<>();
        for (int x = MathHelper.floor(box.minX); x <= MathHelper.floor(box.maxX - 1.0E-4); x++) {
            for (int z = MathHelper.floor(box.minZ); z <= MathHelper.floor(box.maxZ - 1.0E-4); z++) {
                feet.add(new BlockPos(x, y, z));
            }
        }
        List<BlockPos> result = new ArrayList<>();
        for (BlockPos foot : feet) {
            for (Direction dir : Direction.Type.HORIZONTAL) {
                BlockPos side = foot.offset(dir);
                if (feet.contains(side) || !mc.world.getBlockState(side).isReplaceable()) continue;
                if (mc.world.getBlockState(side.down()).isReplaceable() && !result.contains(side.down())) result.add(side.down());
                if (!result.contains(side)) result.add(side);
            }
        }
        return result;
    }

    private static boolean isSurroundBlock(ItemStack stack) {
        return stack.isOf(Items.OBSIDIAN) || stack.isOf(Items.CRYING_OBSIDIAN);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        missing.clear();
    }
}
