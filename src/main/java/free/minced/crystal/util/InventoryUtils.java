// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import free.minced.compat.Compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import free.minced.crystal.CrystalPvP;
import free.minced.mixin.accesors.IInteractionManager;

public final class InventoryUtils {
   public static void setInvSlot(int slot) {
      Compat.setSelectedSlot(CrystalPvP.mc.player.getInventory(), slot);
      ((IInteractionManager)CrystalPvP.mc.gameMode).syncSlot();
   }

   public static boolean selectItemFromHotbar(Predicate<Item> item) {
      Inventory inv = CrystalPvP.mc.player.getInventory();

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getItem(i);
         if (item.test(itemStack.getItem())) {
            Compat.setSelectedSlot(inv, i);
            return true;
         }
      }

      return false;
   }

   public static boolean selectItemFromHotbar(Item item) {
      return selectItemFromHotbar(i -> i == item);
   }

   public static boolean hasItemInHotbar(Predicate<Item> item) {
      Inventory inv = CrystalPvP.mc.player.getInventory();

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getItem(i);
         if (item.test(itemStack.getItem())) {
            return true;
         }
      }

      return false;
   }

   public static int countItem(Predicate<Item> item) {
      Inventory inv = CrystalPvP.mc.player.getInventory();
      int count = 0;

      for (int i = 0; i < 36; i++) {
         ItemStack itemStack = inv.getItem(i);
         if (item.test(itemStack.getItem())) {
            count += itemStack.getCount();
         }
      }

      return count;
   }

   public static int countItemExceptHotbar(Predicate<Item> item) {
      Inventory inv = CrystalPvP.mc.player.getInventory();
      int count = 0;

      for (int i = 9; i < 36; i++) {
         ItemStack itemStack = inv.getItem(i);
         if (item.test(itemStack.getItem())) {
            count += itemStack.getCount();
         }
      }

      return count;
   }

   public static int getSwordSlot() {
      Container playerInventory = CrystalPvP.mc.player.getInventory();

      for (int itemIndex = 0; itemIndex < 9; itemIndex++) {
         if (WorldUtils.isSword(playerInventory.getItem(itemIndex))) {
            return itemIndex;
         }
      }

      return -1;
   }

   public static boolean selectSword() {
      int itemIndex = getSwordSlot();
      if (itemIndex != -1) {
         setInvSlot(itemIndex);
         return true;
      } else {
         return false;
      }
   }

   public static int findSplash(MobEffect type, int duration, int amplifier) {
      Inventory inv = CrystalPvP.mc.player.getInventory();
      MobEffectInstance potion = new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(type), duration, amplifier);

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getItem(i);
         if (itemStack.getItem() instanceof SplashPotionItem) {
            String s = ((PotionContents)itemStack.get(DataComponents.POTION_CONTENTS)).getAllEffects().toString();
            if (s.contains(potion.toString())) {
               return i;
            }
         }
      }

      return -1;
   }

   public static boolean isThatSplash(MobEffect type, int duration, int amplifier, ItemStack itemStack) {
      MobEffectInstance potion = new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(type), duration, amplifier);
      return itemStack.getItem() instanceof SplashPotionItem
         && ((PotionContents)itemStack.get(DataComponents.POTION_CONTENTS)).getAllEffects().toString().contains(potion.toString());
   }

   public static int findTotemSlot() {
      assert CrystalPvP.mc.player != null;
      Inventory inv = CrystalPvP.mc.player.getInventory();

      for (int index = 9; index < 36; index++) {
         if (inv.getItem(index).getItem() == Items.TOTEM_OF_UNDYING) {
            return index;
         }
      }

      return -1;
   }

   public static boolean selectAxe() {
      int itemIndex = getAxeSlot();
      if (itemIndex != -1) {
         Compat.setSelectedSlot(CrystalPvP.mc.player.getInventory(), itemIndex);
         return true;
      } else {
         return false;
      }
   }

   public static int findRandomTotemSlot() {
      Inventory inventory = CrystalPvP.mc.player.getInventory();
      Random random = new Random();
      List<Integer> totemIndexes = new ArrayList<>();

      for (int i = 9; i < 36; i++) {
         if (inventory.getItem(i).getItem() == Items.TOTEM_OF_UNDYING) {
            totemIndexes.add(i);
         }
      }

      return !totemIndexes.isEmpty() ? totemIndexes.get(random.nextInt(totemIndexes.size())) : -1;
   }

   public static int findRandomPot(String potion) {
      Inventory inventory = CrystalPvP.mc.player.getInventory();
      Random random = new Random();
      int slotIndex = random.nextInt(27) + 9;

      for (int i = 0; i < 27; i++) {
         int index = (slotIndex + i) % 36;
         ItemStack itemStack = inventory.getItem(index);
         if (itemStack.getItem() instanceof SplashPotionItem && (index != 36 || index != 37 || index != 38 || index != 39)) {
            return !((PotionContents)itemStack.get(DataComponents.POTION_CONTENTS)).getAllEffects().toString().contains(potion.toString()) ? -1 : index;
         }
      }

      return -1;
   }

   public static int findPot(MobEffect effect, int duration, int amplifier) {
      assert CrystalPvP.mc.player != null;
      Inventory inv = CrystalPvP.mc.player.getInventory();
      MobEffectInstance instance = new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), duration, amplifier);

      for (int index = 9; index < 34; index++) {
         if (inv.getItem(index).getItem() instanceof SplashPotionItem
            && ((PotionContents)inv.getItem(index).get(DataComponents.POTION_CONTENTS)).getAllEffects().toString().contains(instance.toString())) {
            return index;
         }
      }

      return -1;
   }

   public static List<Integer> getEmptyHotbarSlots() {
      Inventory inventory = CrystalPvP.mc.player.getInventory();
      List<Integer> slots = new ArrayList<>();

      for (int i = 0; i < 9; i++) {
         if (inventory.getItem(i).isEmpty()) {
            slots.add(i);
         } else if (slots.contains(i) && !inventory.getItem(i).isEmpty()) {
            slots.remove(i);
         }
      }

      return slots;
   }

   public static int getAxeSlot() {
      Container playerInventory = CrystalPvP.mc.player.getInventory();

      for (int itemIndex = 0; itemIndex < 9; itemIndex++) {
         if (WorldUtils.isAxe(playerInventory.getItem(itemIndex))) {
            return itemIndex;
         }
      }

      return -1;
   }

   public static int countItem(Item item) {
      return countItem(i -> i == item);
   }
}
