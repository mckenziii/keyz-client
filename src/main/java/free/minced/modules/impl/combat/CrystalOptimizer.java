package free.minced.modules.impl.combat;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Crystal PvP helper:
 * - Removes an end crystal on your screen the moment you hit it, so you can place the next one sooner.
 * - Auto Sort keeps your crystal PvP items in fixed hotbar slots (1-9, 0 = leave alone), pulling them from your
 *   inventory or other hotbar slots, the same swap as pressing a number key over an item in your inventory.
 */
@ModuleDescriptor(name = "CrystalOptimizer", category = ModuleCategory.COMBAT)
public class CrystalOptimizer extends Module {

    public final BooleanSetting removeHitCrystals = new BooleanSetting("Remove Hit Crystals", this, true);

    public final BooleanSetting autoSort = new BooleanSetting("Auto Sort", this, true);
    public final BooleanSetting onlyInInventory = new BooleanSetting("Only With Inventory Open", this, false, () -> !autoSort.isEnabled());
    public final NumberSetting sortDelay = new NumberSetting("Sort Delay", this, 1, 0, 10, 1, () -> !autoSort.isEnabled());
    public final NumberSetting swordSlot = slot("Sword Slot", 1);
    public final NumberSetting obsidianSlot = slot("Obsidian Slot", 2);
    public final NumberSetting crystalSlot = slot("Crystal Slot", 3);
    public final NumberSetting anchorSlot = slot("Anchor Slot", 4);
    public final NumberSetting glowstoneSlot = slot("Glowstone Slot", 5);
    public final NumberSetting gappleSlot = slot("Gapple Slot", 6);
    public final NumberSetting pearlSlot = slot("Pearl Slot", 7);
    public final NumberSetting xpSlot = slot("XP Bottle Slot", 0);
    public final NumberSetting totemSlot = slot("Totem Slot", 9);

    /** Each sorted item: its slot setting and what counts as that item. Earlier rules win a shared slot. */
    private final List<Rule> rules = List.of(
            new Rule(swordSlot, stack -> stack.isIn(ItemTags.SWORDS)),
            new Rule(obsidianSlot, stack -> stack.isOf(Items.OBSIDIAN)),
            new Rule(crystalSlot, stack -> stack.isOf(Items.END_CRYSTAL)),
            new Rule(anchorSlot, stack -> stack.isOf(Items.RESPAWN_ANCHOR)),
            new Rule(glowstoneSlot, stack -> stack.isOf(Items.GLOWSTONE)),
            new Rule(gappleSlot, stack -> stack.isOf(Items.ENCHANTED_GOLDEN_APPLE) || stack.isOf(Items.GOLDEN_APPLE)),
            new Rule(pearlSlot, stack -> stack.isOf(Items.ENDER_PEARL)),
            new Rule(xpSlot, stack -> stack.isOf(Items.EXPERIENCE_BOTTLE)),
            new Rule(totemSlot, stack -> stack.isOf(Items.TOTEM_OF_UNDYING)));

    private record Rule(NumberSetting slot, Predicate<ItemStack> matches) {
    }

    private static CrystalOptimizer instance;
    private int ticks, lastSort = -100;

    /** Swaps made by Auto Sort (read by the self-test). */
    public int sorted;

    private NumberSetting slot(String name, int defaultSlot) {
        return new NumberSetting(name, this, defaultSlot, 0, 9, 1, () -> !autoSort.isEnabled());
    }

    // ---------------------------------------------------------------- remove hit crystals

    /** Called by the attackEntity hook after the attack packet has gone out. */
    public static void onAttack(Entity target) {
        if (!(target instanceof EndCrystalEntity crystal) || mc.world == null || mc.player == null) return;
        if (instance == null) instance = Minced.getInstance().getModuleHandler().get(CrystalOptimizer.class);
        if (!instance.isEnabled() || !instance.removeHitCrystals.isEnabled() || !crystal.isAlive()) return;
        // only crystals you can actually reach, so a hit the server ignores doesn't leave a hidden crystal behind
        if (mc.player.getEyePos().distanceTo(crystal.getBoundingBox().getCenter()) > mc.player.getEntityInteractionRange() + 1.0) return;
        mc.world.removeEntity(crystal.getId(), Entity.RemovalReason.KILLED);
    }

    // ---------------------------------------------------------------- auto sort

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof UpdatePlayerEvent) || mc.player == null || mc.interactionManager == null) return;
        ticks++;
        if (!autoSort.isEnabled() || ticks - lastSort <= sortDelay.getValue().intValue()) return;
        if (onlyInInventory.isEnabled() && !(mc.currentScreen instanceof InventoryScreen)) return;
        // only your own inventory can be clicked (not with a chest open), and never mid-drag or mid-eat
        if (mc.player.currentScreenHandler != mc.player.playerScreenHandler) return;
        if (!mc.player.currentScreenHandler.getCursorStack().isEmpty() || mc.player.isUsingItem()) return;
        if (sortOne()) lastSort = ticks;
    }

    /** Makes the first swap that's needed (one per tick keeps it smooth). Returns whether it swapped anything. */
    private boolean sortOne() {
        var inventory = mc.player.getInventory();
        Set<Integer> claimed = new HashSet<>();
        for (Rule rule : rules) {
            int target = rule.slot.getValue().intValue() - 1; // hotbar index 0-8
            if (target < 0 || !claimed.add(target)) continue;
            if (rule.matches.test(inventory.getStack(target))) continue;

            int source = -1;
            for (int i = 9; i < 36 && source == -1; i++) { // main inventory first
                if (rule.matches.test(inventory.getStack(i))) source = i;
            }
            for (int i = 0; i < 9 && source == -1; i++) { // then another hotbar slot
                if (i != target && rule.matches.test(inventory.getStack(i))) source = i;
            }
            if (source == -1) continue;

            // SWAP = the number-key swap: the clicked slot trades places with hotbar slot "target"
            int screenSlot = source < 9 ? 36 + source : source;
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, screenSlot, target, SlotActionType.SWAP, mc.player);
            sorted++;
            return true;
        }
        return false;
    }
}
