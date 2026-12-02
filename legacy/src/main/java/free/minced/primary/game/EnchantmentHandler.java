package free.minced.primary.game;

import free.minced.compat.Compat;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;

public final class EnchantmentHandler {
    /** The level of an enchantment on a stack, 0 if absent (or if the enchantment doesn't exist on this version). */
    public static int getLevel(Enchantment enchantment, ItemStack stack) {
        if (enchantment == null || Compat.isEmpty(stack)) return 0;
        //? if >=1.12 {
        return net.minecraft.enchantment.EnchantmentHelper.getLevel(enchantment, stack);
        //?} else
        /*return net.minecraft.enchantment.EnchantmentHelper.getLevel(enchantment.id, stack);*/
    }

    private EnchantmentHandler() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
