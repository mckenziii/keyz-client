package free.minced.modules.impl.combat;

import free.minced.events.Event;
import free.minced.events.impl.input.binds.InputEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.game.CrystalUtil;
import free.minced.primary.game.KeyPresser;
import free.minced.systems.setting.impl.BooleanSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Hit crystal: right-click a block with your sword and it places obsidian there, then an end crystal on it, then
 * switches back to the sword so you can hit the crystal. On obsidian/bedrock it just places the crystal.
 * Works through your own right-click and hotbar keys (crosshair aimed as normal).
 */
@ModuleDescriptor(name = "AutoHitCrystal", category = ModuleCategory.COMBAT)
public class AutoHitCrystal extends Module {

    public final BooleanSetting onlyWithSword = new BooleanSetting("Only With Sword", this, true);
    public final BooleanSetting placeObsidian = new BooleanSetting("Place Obsidian", this, true);
    public final BooleanSetting switchBack = new BooleanSetting("Switch Back", this, true);

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof InputEvent input) || mc.player == null || mc.world == null) return;
        if (!isUseKey(input) || !KeyPresser.canPress() || KeyPresser.isBusy()) return;
        if (onlyWithSword.isEnabled() && !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)) return;
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        int crystalSlot = CrystalUtil.hotbarSlot(stack -> stack.isOf(Items.END_CRYSTAL));
        if (crystalSlot == -1) return;
        int swordSlot = mc.player.getInventory().getSelectedSlot();
        Runnable back = switchBack.isEnabled() ? () -> KeyPresser.selectHotbar(swordSlot) : null;

        BlockState clicked = mc.world.getBlockState(hit.getBlockPos());
        if (clicked.isOf(Blocks.OBSIDIAN) || clicked.isOf(Blocks.BEDROCK)) {
            // your own right-click (counted this tick) places the crystal once the hotbar key has switched to it
            KeyPresser.sequence(() -> KeyPresser.selectHotbar(crystalSlot), back);
            return;
        }
        if (!placeObsidian.isEnabled()) return;
        int obsidianSlot = CrystalUtil.hotbarSlot(stack -> stack.isOf(Items.OBSIDIAN));
        if (obsidianSlot == -1) return;
        // your right-click places the obsidian; next tick the crosshair is on it, so a second right-click places the crystal
        KeyPresser.sequence(
                () -> KeyPresser.selectHotbar(obsidianSlot),
                () -> {
                    KeyPresser.selectHotbar(crystalSlot);
                    KeyPresser.press(mc.options.useKey);
                },
                back);
    }

    /** Is this press the key or mouse button bound to "Use Item/Place Block"? */
    private static boolean isUseKey(InputEvent input) {
        InputUtil.Key bound = InputUtil.fromTranslationKey(mc.options.useKey.getBoundKeyTranslationKey());
        boolean mouse = bound.getCategory() == InputUtil.Type.MOUSE;
        return (input.getType() == 0) == mouse && input.getButtonOrKey() == bound.getCode();
    }
}
