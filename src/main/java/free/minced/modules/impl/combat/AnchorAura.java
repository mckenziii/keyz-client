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
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.awt.*;

/**
 * Respawn anchor PvP: places an anchor by the target, charges it with glowstone and sets it off, in the spot that
 * hurts them most while keeping your own damage under "Max Self Damage". Anchors only explode outside the Nether.
 * With key presses each step (place, charge, explode) is one click per tick; with packets all three go in one tick.
 */
@ModuleDescriptor(name = "AnchorAura", category = ModuleCategory.COMBAT)
public class AnchorAura extends Module {

    public final ModeSetting input = new ModeSetting("Input", this, "Key Presses", "Key Presses", "Packets");
    public final MultiBoxSetting targets = new MultiBoxSetting("Targets", this, "Players", "Mobs");
    public final NumberSetting targetRange = new NumberSetting("Target Range", this, 10, 4, 16, 0.5);
    public final NumberSetting placeRange = new NumberSetting("Place Range", this, 4.5, 2, 6, 0.1);
    public final NumberSetting minDamage = new NumberSetting("Min Damage", this, 6, 0, 20, 0.5);
    public final NumberSetting maxSelfDamage = new NumberSetting("Max Self Damage", this, 8, 0, 20, 0.5);
    public final BooleanSetting antiSuicide = new BooleanSetting("Anti Suicide", this, true);
    public final NumberSetting delay = new NumberSetting("Delay", this, 0, 0, 10, 1);
    public final BooleanSetting pauseWhileEating = new BooleanSetting("Pause While Eating", this, true);
    public final BooleanSetting render = new BooleanSetting("Render", this, true);

    private int ticks, lastAction = -100;
    private BlockPos renderPos;
    private int renderUntil;

    /** Counters the self-test reads. */
    public int placed, charged, exploded;

    public AnchorAura() {
        targets.get("Players").setEnabled(true);
    }

    @Override
    public void onEvent(Event event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        if (event instanceof UpdatePlayerEvent) {
            ticks++;
            tick();
        } else if (event instanceof Render3DEvent && render.isEnabled() && renderPos != null && ticks <= renderUntil) {
            Color color = getTheme().getAccentColor();
            DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(new Box(renderPos), color, 2f));
            DrawHandler.FILLED_QUEUE.add(new DrawHandler.FillAction(new Box(renderPos), new Color(color.getRed(), color.getGreen(), color.getBlue(), 50)));
        }
    }

    private void tick() {
        if (mc.world.getRegistryKey() == World.NETHER) return; // anchors set your spawn there instead of exploding
        boolean keys = input.is("Key Presses");
        if (keys && (!KeyPresser.canPress() || KeyPresser.isBusy())) return;
        if (pauseWhileEating.isEnabled() && mc.player.isUsingItem()) return;
        if (ticks - lastAction <= delay.getValue().intValue()) return;

        int anchorSlot = CrystalUtil.hotbarSlot(stack -> stack.isOf(Items.RESPAWN_ANCHOR));
        int glowstoneSlot = CrystalUtil.hotbarSlot(stack -> stack.isOf(Items.GLOWSTONE));
        int detonateSlot = CrystalUtil.hotbarSlot(AnchorAura::canDetonateWith);
        if (glowstoneSlot == -1 || detonateSlot == -1) return;

        LivingEntity target = CrystalUtil.findTarget(targetRange.getValue().doubleValue(),
                targets.get("Players").isEnabled(), targets.get("Mobs").isEnabled());
        if (target == null) return;

        BlockPos spot = bestSpot(target, anchorSlot != -1);
        if (spot == null) return;
        renderPos = spot;
        renderUntil = ticks + 10;
        lastAction = ticks;

        BlockState state = mc.world.getBlockState(spot);
        boolean isAnchor = state.isOf(Blocks.RESPAWN_ANCHOR);
        if (keys) {
            // one click per tick; the anchor's state moves it on to the next step
            if (!isAnchor) {
                place(spot, anchorSlot, true);
            } else if (state.get(RespawnAnchorBlock.CHARGES) == 0) {
                charge(spot, glowstoneSlot, true);
            } else {
                detonate(spot, detonateSlot, true);
            }
        } else {
            // the client predicts each step, so all three can go out in one tick
            int previous = mc.player.getInventory().getSelectedSlot();
            if (!isAnchor && !place(spot, anchorSlot, false)) return;
            if (!mc.world.getBlockState(spot).isOf(Blocks.RESPAWN_ANCHOR)) return;
            if (mc.world.getBlockState(spot).get(RespawnAnchorBlock.CHARGES) == 0) charge(spot, glowstoneSlot, false);
            detonate(spot, detonateSlot, false);
            mc.player.getInventory().setSelectedSlot(previous);
        }
    }

    private boolean place(BlockPos spot, int anchorSlot, boolean keys) {
        BlockHitResult click = CrystalUtil.placeClick(spot, Blocks.RESPAWN_ANCHOR.getDefaultState());
        if (click == null || anchorSlot == -1) return false;
        CrystalUtil.select(anchorSlot, keys);
        CrystalUtil.use(click, Hand.MAIN_HAND, keys);
        placed++;
        return true;
    }

    private void charge(BlockPos spot, int glowstoneSlot, boolean keys) {
        CrystalUtil.select(glowstoneSlot, keys);
        CrystalUtil.use(face(spot), Hand.MAIN_HAND, keys);
        charged++;
    }

    private void detonate(BlockPos spot, int detonateSlot, boolean keys) {
        CrystalUtil.select(detonateSlot, keys);
        CrystalUtil.use(face(spot), Hand.MAIN_HAND, keys);
        exploded++;
    }

    /** Sets a charged anchor off without charging it more or placing a block: anything but glowstone and blocks. */
    private static boolean canDetonateWith(ItemStack stack) {
        return !stack.isOf(Items.GLOWSTONE) && !(stack.getItem() instanceof BlockItem);
    }

    /** A click on the anchor's face nearest to you. */
    private static BlockHitResult face(BlockPos pos) {
        Vec3d center = Vec3d.ofCenter(pos);
        Direction side = Direction.getFacing(mc.player.getEyePos().subtract(center));
        return new BlockHitResult(center.add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5), side, pos, false);
    }

    /**
     * Best anchor spot near the target: an anchor already there, or an empty spot an anchor can be placed in
     * (only if you have anchors). Damage counts the anchor blowing itself up first, as it does in game.
     */
    private BlockPos bestSpot(LivingEntity target, boolean canPlace) {
        BlockPos best = null;
        float bestDamage = 0;
        double range = placeRange.getValue().doubleValue();
        int r = (int) Math.ceil(range) + 1;
        BlockPos origin = mc.player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(origin.add(-r, -r, -r), origin.add(r, r, r))) {
            Vec3d center = Vec3d.ofCenter(pos);
            if (target.squaredDistanceTo(center) > 6 * 6) continue;
            if (mc.player.getEyePos().squaredDistanceTo(center) > range * range) continue;
            BlockState state = mc.world.getBlockState(pos);
            if (!state.isOf(Blocks.RESPAWN_ANCHOR)) {
                if (!canPlace || CrystalUtil.placeClick(pos, Blocks.RESPAWN_ANCHOR.getDefaultState()) == null) continue;
            }
            float damage = worthIt(target, center, pos.toImmutable());
            if (damage > bestDamage) {
                bestDamage = damage;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private float worthIt(LivingEntity target, Vec3d pos, BlockPos anchor) {
        float self = CrystalUtil.explosionDamage(mc.player, pos, CrystalUtil.ANCHOR_POWER, anchor);
        if (self > maxSelfDamage.getValue().floatValue()) return 0;
        if (antiSuicide.isEnabled() && self >= CrystalUtil.health(mc.player) - 1f) return 0;
        float damage = CrystalUtil.explosionDamage(target, pos, CrystalUtil.ANCHOR_POWER, anchor);
        boolean lethal = damage >= CrystalUtil.health(target);
        return damage >= minDamage.getValue().floatValue() || lethal ? damage : 0;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        renderPos = null;
    }
}
