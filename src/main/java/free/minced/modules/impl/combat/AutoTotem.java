package free.minced.modules.impl.combat;

import free.minced.compat.FallDistance;

import free.minced.compat.Compat;

import com.mojang.blaze3d.systems.RenderSystem;
import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.framework.font.Fonts;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.display.hud.impl.TargetHUD;
import free.minced.primary.IHolder;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.game.PlayerHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.AirItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static free.minced.modules.impl.combat.AutoSwap.findNearestCurrentItem;

@ModuleDescriptor(name = "AutoTotem", category = ModuleCategory.COMBAT)
public class AutoTotem extends Module {
    private final ModeSetting swapMode = new ModeSetting("Swap Mode", this, "Keys", "Keys", "Window", "ViaVersion 1.17+");

    private final NumberSetting health = new NumberSetting("Health", this, 4F, 1F, 20F, 1F);
    private final BooleanSetting drawCounter = new BooleanSetting("Display quantity", this, true);
    private final BooleanSetting swapBack = new BooleanSetting("Back Item", this, true);

    private final BooleanSetting noBallSwitch = new BooleanSetting("Dont take with ball", this, false);
    private final MultiBoxSetting mode = new MultiBoxSetting("Condition", this, "Absort", "Obsidian", "Crystal", "Anchor", "Fall");

    private final NumberSetting obsidianRadius = new NumberSetting("Radius Obsidian", this, 6, 1, 8, 1, () -> !mode.get("Obsidian").isEnabled());
    private final NumberSetting crystalRadius = new NumberSetting("Radius Crystal", this, 6, 1, 8, 1, () -> !mode.get("Crystal").isEnabled());
    private final NumberSetting anchorRadius = new NumberSetting("Radius Anchor", this, 6, 1, 8, 1, () -> !mode.get("Anchor").isEnabled());

    @Override
    public void onEvent(Event event) {
        if (event instanceof UpdatePlayerEvent) {
            // a key swap only shows up once the server answers; don't swap again before that
            if (keySwapWait > 0) {
                if (mc.player.getOffhandItem().getItem() != keySwapOffhand) keySwapWait = 0;
                else {
                    keySwapWait--;
                    return;
                }
            }
            int slot = PlayerHandler.findItemSlot(Items.TOTEM_OF_UNDYING);
            boolean totemInHand = mc.player.getOffhandItem().getItem().equals(Items.TOTEM_OF_UNDYING);
            boolean handNotNull = !(mc.player.getOffhandItem().getItem() instanceof AirItem);

            if (condition()) {
                if (slot >= 0) {
                    if (!totemInHand) {
                        swapItem(slot);
                        if (handNotNull && swapBack.isEnabled()) {
                            if (swapBackSlot == -1) swapBackSlot = slot;
                        }
                    }
                }
            } else if (swapBackSlot >= 0) {
                if (handNotNull && swapBack.isEnabled()) {
                    swapItem(swapBackSlot);
                }
                swapBackSlot = -1;
            }
        }
        if (event instanceof Render2DEvent event1) {
            if (!drawCounter.isEnabled())
                return;

            if (getTotemCount() > 0) {
                Fonts.SEMI_12.drawString(((Render2DEvent) event).getStack(), getTotemCount() + "x", mc.getWindow().getGuiScaledWidth() / 2f + 10F,
                        mc.getWindow().getGuiScaledHeight() / 2f + 24, Color.WHITE);

                event1.getStack().pushMatrix();

                free.minced.framework.render.RenderSystemCompat.disableBlend();

                TargetHUD.drawItemStack(event1.getContext(), Items.TOTEM_OF_UNDYING.getDefaultInstance(), (int) (mc.getWindow().getGuiScaledWidth() / 2F - 8), (int) (mc.getWindow().getGuiScaledHeight() / 2F + 17.5f), 0.7f);

                event1.getStack().popMatrix();
            }
        }

    }
    private int swapBackSlot = -1;
    private final ItemStack stack = new ItemStack(Items.TOTEM_OF_UNDYING);

    private boolean condition() {
        float health = mc.player.getHealth();
        if (mode.get("Absort").isEnabled()) {
            health += mc.player.getAbsorptionAmount();
        }

        if (this.health.getValue().floatValue() >= health) {
            return true;
        }

        // each enabled condition is checked (an early return used to skip the rest), each with its own radius
        // (Anchor and Obsidian had each other's), in blocks (the crystal radius was compared to a squared distance)
        if (!isBall()) {
            if (mode.get("Crystal").isEnabled()) {
                float r = crystalRadius.getValue().floatValue();
                for (Entity entity : mc.level.entitiesForRendering()) {
                    if (entity instanceof EndCrystal && mc.player.distanceToSqr(entity) <= r * r) {
                        return true;
                    }
                }
            }

            if (mode.get("Anchor").isEnabled()
                    && getSphere(mc.player.blockPosition(), anchorRadius.getValue().floatValue(), 6, false, true, 0).stream().anyMatch(this::IsValidBlockPosAnchor)) {
                return true;
            }

            if (mode.get("Obsidian").isEnabled()
                    && getSphere(mc.player.blockPosition(), obsidianRadius.getValue().floatValue(), 6, false, true, 0).stream().anyMatch(this::IsValidBlockPosObisdian)) {
                return true;
            }

            if (mode.get("Fall").isEnabled() && FallDistance.of(mc.player) >= 30) {
                return true;
            }
        }

        return false;
    }

    /**
     * Swaps an inventory slot with the offhand by window clicks: pick up the whole stack (left click; a right click
     * took half), drop it on the offhand, and put whatever was in the offhand back where the stack came from
     * (it used to stay on the invisible cursor).
     */
    public static void windowSwapToOffhand(int slot) {
        mc.gameMode.handleInventoryMouseClick(0, slot, 0, ClickType.PICKUP, mc.player);
        mc.gameMode.handleInventoryMouseClick(0, 45, 0, ClickType.PICKUP, mc.player);
        if (!mc.player.inventoryMenu.getCarried().isEmpty()) {
            mc.gameMode.handleInventoryMouseClick(0, slot, 0, ClickType.PICKUP, mc.player);
        }
    }

    public boolean isBall() {
        if (!noBallSwitch.isEnabled()) {
            return false;
        }
        ItemStack stack = mc.player.getOffhandItem();
        return stack.getHoverName().getString().toLowerCase().contains("шар") || stack.getHoverName().getString().toLowerCase().contains("голова") || stack.getHoverName().getString().toLowerCase().contains("head");
    }

    private int keySwapWait;
    private net.minecraft.world.item.Item keySwapOffhand;

    public void swapItem(int slot) {
        if (swapMode.is("Keys")) {
            if (KeyPresser.canPress()) {
                swapWithKeys(slot);
                return;
            }
            // a screen is open, so keys won't be handled: use inventory clicks instead
            windowSwapToOffhand(slot);
            return;
        }
        if (swapMode.is("Window")) {
            windowSwapToOffhand(slot);
        }
        if (swapMode.is("ViaVersion 1.17+")) {
            mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, 40, ClickType.SWAP, mc.player);
            IHolder.sendPacket(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
        }
    }

    /** Hotbar item: its hotbar key + the swap-hands key. Main-inventory item: the swap click F sends over a slot. */
    private void swapWithKeys(int slot) {
        if (KeyPresser.isBusy()) return;
        keySwapOffhand = mc.player.getOffhandItem().getItem();
        keySwapWait = 10;
        if (slot >= 36 && slot <= 44) {
            int hotbarSlot = slot - 36;
            int prevSlot = Compat.selectedSlot(mc.player.getInventory());
            // F one tick after the hotbar key, once the server knows the new slot (see AutoSwap)
            KeyPresser.sequence(
                    () -> KeyPresser.selectHotbar(hotbarSlot),
                    () -> KeyPresser.press(mc.options.keySwapOffhand),
                    () -> KeyPresser.selectHotbar(prevSlot));
        } else {
            mc.gameMode.handleInventoryMouseClick(0, slot, 40, ClickType.SWAP, mc.player);
        }
    }
   private int getTotemCount() {
       int count = 0;
       for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
           ItemStack stack = mc.player.getInventory().getItem(i);
           if (stack.getItem().equals(Items.TOTEM_OF_UNDYING)) {
               count++;
           }
       }
       return count;
   }

    private boolean IsValidBlockPosObisdian(BlockPos pos) {
        BlockState state = mc.level.getBlockState(pos);
        return state.getBlock().equals(Blocks.OBSIDIAN);
    }

    private boolean IsValidBlockPosAnchor(BlockPos pos) {
        BlockState state = mc.level.getBlockState(pos);
        return state.getBlock().equals(Blocks.RESPAWN_ANCHOR);
    }

    private List<BlockPos> getSphere(final BlockPos blockPos, final float radius, final int height, final boolean hollow, final boolean semiHollow, final int yOffset) {
        final ArrayList<BlockPos> spherePositions = new ArrayList<>();
        final int x = blockPos.getX();
        final int y = blockPos.getY();
        final int z = blockPos.getZ();
        final int minX = x - (int) radius;
        final int maxX = x + (int) radius;
        final int minZ = z - (int) radius;
        final int maxZ = z + (int) radius;

        for (int xPos = minX; xPos <= maxX; ++xPos) {
            for (int zPos = minZ; zPos <= maxZ; ++zPos) {
                final int minY = semiHollow ? (y - (int) radius) : y;
                final int maxY = semiHollow ? (y + (int) radius) : (y + height);
                for (int yPos = minY; yPos < maxY; ++yPos) {
                    final double distance = (x - xPos) * (x - xPos) + (z - zPos) * (z - zPos) + (semiHollow ? ((y - yPos) * (y - yPos)) : 0);
                    if (distance < radius * radius && (!hollow || distance >= (radius - 1.0f) * (radius - 1.0f))) {
                        spherePositions.add(new BlockPos(xPos, yPos + yOffset, zPos));
                    }
                }
            }
        }
        return spherePositions;
    }

    private double getDistanceToBlock(Entity entity, final BlockPos blockPos) {
        return getDistance(entity.getX(), entity.getY(), entity.getZ(), blockPos.getX(), blockPos.getY(), blockPos.getZ());
    }

    private double getDistance(final double x1, final double y1, final double z1, final double x2, final double y2, final double z2) {
        final double x = x1 - x2;
        final double y = y1 - y2;
        final double z = z1 - z2;
        return Mth.sqrt((float) (x * x + y * y + z * z));
    }
    
}
