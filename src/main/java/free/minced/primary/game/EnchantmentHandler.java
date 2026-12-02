package free.minced.primary.game;

import lombok.experimental.UtilityClass;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

@UtilityClass
public class EnchantmentHandler {
    // enchantments are registry entries (looked up by key) from 1.21, plain objects before
    //? if >=1.21 {
    public static int getLevel(ResourceKey<Enchantment> enchantment, ItemStack stack) {
        return stack.getEnchantments().entrySet().stream()
                .filter(entry -> entry.getKey().is(enchantment))
                .mapToInt(entry -> entry.getIntValue())
                .findFirst()
                .orElse(0);
    }
    //?} else {
    /*public static int getLevel(Enchantment enchantment, ItemStack stack) {
        return net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
    }
    *///?}
}
