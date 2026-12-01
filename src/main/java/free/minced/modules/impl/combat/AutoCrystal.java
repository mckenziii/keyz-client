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
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.awt.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Places end crystals on obsidian/bedrock near the target and breaks them, picking the spot that does the most
 * damage to them while keeping the damage to you under "Max Self Damage" (and never enough to kill you).
 */
@ModuleDescriptor(name = "AutoCrystal", category = ModuleCategory.COMBAT)
public class AutoCrystal extends Module {

    public final ModeSetting input = new ModeSetting("Input", this, "Key Presses", "Key Presses", "Packets");
    public final MultiBoxSetting targets = new MultiBoxSetting("Targets", this, "Players", "Mobs");
    public final BooleanSetting place = new BooleanSetting("Place", this, true);
    public final BooleanSetting breakCrystals = new BooleanSetting("Break", this, true);
    public final NumberSetting targetRange = new NumberSetting("Target Range", this, 10, 4, 16, 0.5);
    public final NumberSetting placeRange = new NumberSetting("Place Range", this, 4.5, 2, 6, 0.1);
    // defaults match vanilla reach: 4.5 for clicking blocks, 3 for hitting entities
    public final NumberSetting breakRange = new NumberSetting("Break Range", this, 3, 2, 6, 0.1);
    public final NumberSetting wallRange = new NumberSetting("Through Walls Range", this, 3, 0, 6, 0.1);
    public final NumberSetting minDamage = new NumberSetting("Min Damage", this, 6, 0, 20, 0.5);
    public final NumberSetting maxSelfDamage = new NumberSetting("Max Self Damage", this, 8, 0, 20, 0.5);
    public final BooleanSetting antiSuicide = new BooleanSetting("Anti Suicide", this, true);
    public final NumberSetting placeDelay = new NumberSetting("Place Delay", this, 0, 0, 10, 1);
    public final NumberSetting breakDelay = new NumberSetting("Break Delay", this, 0, 0, 10, 1);
    public final BooleanSetting autoSwitch = new BooleanSetting("Auto Switch", this, true);
    public final BooleanSetting pauseWhileEating = new BooleanSetting("Pause While Eating", this, true);
    public final BooleanSetting render = new BooleanSetting("Render", this, true);

    /** Crystals already hit, by entity id, with the tick they were hit (the server needs a moment to remove them). */
    private final Map<Integer, Integer> attacked = new HashMap<>();
    private int ticks, lastPlace = -100, lastBreak = -100;
    private BlockPos renderPos;
    private int renderUntil;

    public AutoCrystal() {
        targets.get("Players").setEnabled(true);
    }

    /** Counters the self-test reads. */
    public int placed, broken;

    @Override
    public void onEvent(Event event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        if (event instanceof UpdatePlayerEvent) {
            ticks++;
            attacked.values().removeIf(tick -> ticks - tick > 10);
            tick();
        } else if (event instanceof Render3DEvent && render.isEnabled() && renderPos != null && ticks <= renderUntil) {
            Color color = getTheme().getAccentColor();
            DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(new Box(renderPos), color, 2f));
            DrawHandler.FILLED_QUEUE.add(new DrawHandler.FillAction(new Box(renderPos), new Color(color.getRed(), color.getGreen(), color.getBlue(), 50)));
        }
    }

    private void tick() {
        boolean keys = input.is("Key Presses");
        if (keys && (!KeyPresser.canPress() || KeyPresser.isBusy())) return;
        if (pauseWhileEating.isEnabled() && mc.player.isUsingItem()) return;

        LivingEntity target = CrystalUtil.findTarget(targetRange.getValue().doubleValue(),
                targets.get("Players").isEnabled(), targets.get("Mobs").isEnabled());
        if (target == null) return;

        Set<Integer> justHit = new HashSet<>(attacked.keySet());

        if (breakCrystals.isEnabled() && ticks - lastBreak > breakDelay.getValue().intValue()) {
            EndCrystalEntity crystal = bestCrystal(target);
            if (crystal != null) {
                CrystalUtil.attack(crystal, keys);
                attacked.put(crystal.getId(), ticks);
                justHit.add(crystal.getId());
                lastBreak = ticks;
                broken++;
            }
        }

        if (place.isEnabled() && ticks - lastPlace > placeDelay.getValue().intValue()) {
            Hand hand = crystalHand(keys);
            if (hand == null) return;
            BlockPos spot = bestSpot(target, justHit);
            if (spot != null) {
                CrystalUtil.use(CrystalUtil.topFace(spot), hand, keys);
                lastPlace = ticks;
                placed++;
                renderPos = spot;
                renderUntil = ticks + 10;
            }
        }
    }

    /** The hand to place with, switching to crystals in the hotbar if allowed; null if there are none. */
    private Hand crystalHand(boolean keys) {
        if (isCrystal(mc.player.getMainHandStack())) return Hand.MAIN_HAND;
        int slot = autoSwitch.isEnabled() ? CrystalUtil.hotbarSlot(AutoCrystal::isCrystal) : -1;
        if (slot != -1) {
            CrystalUtil.select(slot, keys);
            return Hand.MAIN_HAND;
        }
        // offhand crystals; a key-press right-click tries the main hand first, which mustn't be a placeable block
        if (isCrystal(mc.player.getOffHandStack())
                && !(keys && mc.player.getMainHandStack().getItem() instanceof net.minecraft.item.BlockItem)) return Hand.OFF_HAND;
        return null;
    }

    private static boolean isCrystal(ItemStack stack) {
        return stack.isOf(Items.END_CRYSTAL);
    }

    /** The crystal in break range worth breaking for the most damage to the target. */
    private EndCrystalEntity bestCrystal(LivingEntity target) {
        EndCrystalEntity best = null;
        float bestDamage = 0;
        double range = breakRange.getValue().doubleValue();
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof EndCrystalEntity crystal) || !crystal.isAlive() || attacked.containsKey(crystal.getId())) continue;
            Vec3d pos = new Vec3d(crystal.getX(), crystal.getY(), crystal.getZ());
            if (mc.player.getEyePos().squaredDistanceTo(pos.add(0, 1, 0)) > range * range) continue;
            float damage = worthIt(target, pos, null);
            if (damage > bestDamage) {
                bestDamage = damage;
                best = crystal;
            }
        }
        return best;
    }

    /** The obsidian/bedrock spot in place range where a crystal does the most damage to the target. */
    private BlockPos bestSpot(LivingEntity target, Set<Integer> ignoredCrystals) {
        BlockPos best = null;
        float bestDamage = 0;
        double range = placeRange.getValue().doubleValue();
        int r = (int) Math.ceil(range) + 1;
        BlockPos origin = mc.player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(origin.add(-r, -r, -r), origin.add(r, r, r))) {
            if (target.squaredDistanceTo(CrystalUtil.crystalPos(pos)) > 12 * 12) continue;
            if (!CrystalUtil.canPlaceCrystal(pos, ignoredCrystals)) continue;
            Vec3d click = CrystalUtil.topFace(pos).getPos();
            if (!CrystalUtil.inReach(click, pos, range, wallRange.getValue().doubleValue())) continue;
            float damage = worthIt(target, CrystalUtil.crystalPos(pos), null);
            if (damage > bestDamage) {
                bestDamage = damage;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    /** Damage to the target if an explosion at {@code pos} is worth it (enough damage, safe for you); 0 if not. */
    private float worthIt(LivingEntity target, Vec3d pos, BlockPos ignore) {
        float self = CrystalUtil.explosionDamage(mc.player, pos, CrystalUtil.CRYSTAL_POWER, ignore);
        if (self > maxSelfDamage.getValue().floatValue()) return 0;
        if (antiSuicide.isEnabled() && self >= CrystalUtil.health(mc.player) - 1f) return 0;
        float damage = CrystalUtil.explosionDamage(target, pos, CrystalUtil.CRYSTAL_POWER, ignore);
        boolean lethal = damage >= CrystalUtil.health(target);
        return damage >= minDamage.getValue().floatValue() || lethal ? damage : 0;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        attacked.clear();
        renderPos = null;
    }
}
