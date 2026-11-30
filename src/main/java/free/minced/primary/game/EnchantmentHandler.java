package free.minced.primary.game;

import lombok.experimental.UtilityClass;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;

@UtilityClass
public class EnchantmentHandler {
    public static int getLevel(RegistryKey<Enchantment> enchantment, ItemStack stack) {
        return stack.getEnchantments().getEnchantmentEntries().stream()
                .filter(entry -> entry.getKey().matchesKey(enchantment))
                .mapToInt(entry -> entry.getIntValue())
                .findFirst()
                .orElse(0);
    }
}
