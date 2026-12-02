package free.minced.compat.inject;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;

/** Modern Minecraft's ItemStack methods on old Minecraft (see {@link IEntity}). */
public interface IItemStack {
    default ItemStack keyz$stack() {
        return (ItemStack) (Object) this;
    }

    default boolean isOf(Item item) { return keyz$stack().getItem() == item; }

    /** The stack's shown name. */
    default Text getName() { return new LiteralText(keyz$stack().getCustomName()); }

    //? if <1.12 {
    /*default boolean isEmpty() { return keyz$stack().count <= 0 || keyz$stack().getItem() == null; }
    default int getCount() { return keyz$stack().count; }
    default void setCount(int count) { keyz$stack().count = count; }
    *///?}

    default ItemStack copyWithCount(int count) {
        ItemStack copy = keyz$stack().copy();
        //? if >=1.12 {
        copy.setCount(count);
        //?} else
        /*copy.count = count;*/
        return copy;
    }
}
