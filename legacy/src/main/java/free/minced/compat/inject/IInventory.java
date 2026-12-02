package free.minced.compat.inject;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

/** Modern Minecraft's PlayerInventory methods on old Minecraft (see {@link IEntity}). */
public interface IInventory {
    default PlayerInventory keyz$inventory() {
        return (PlayerInventory) (Object) this;
    }

    default ItemStack getStack(int slot) { return keyz$inventory().getInvStack(slot); }
    default void setStack(int slot, ItemStack stack) { keyz$inventory().setInvStack(slot, stack); }
    default int getSelectedSlot() { return keyz$inventory().selectedSlot; }
    default void setSelectedSlot(int slot) { keyz$inventory().selectedSlot = slot; }
}
