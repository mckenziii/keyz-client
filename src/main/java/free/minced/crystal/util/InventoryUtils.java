// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import free.minced.crystal.CrystalPvP;
import free.minced.mixin.accesors.IInteractionManager;
import net.minecraft.inventory.Inventory;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SplashPotionItem;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.registry.Registries;
import net.minecraft.component.DataComponentTypes;

public final class InventoryUtils {
   public static void setInvSlot(int slot) {
      CrystalPvP.mc.player.getInventory().setSelectedSlot(slot);
      ((IInteractionManager)CrystalPvP.mc.interactionManager).syncSlot();
   }

   public static boolean selectItemFromHotbar(Predicate<Item> item) {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (item.test(itemStack.getItem())) {
            inv.setSelectedSlot(i);
            return true;
         }
      }

      return false;
   }

   public static boolean selectItemFromHotbar(Item item) {
      return selectItemFromHotbar(i -> i == item);
   }

   public static boolean hasItemInHotbar(Predicate<Item> item) {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (item.test(itemStack.getItem())) {
            return true;
         }
      }

      return false;
   }

   public static int countItem(Predicate<Item> item) {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();
      int count = 0;

      for (int i = 0; i < 36; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (item.test(itemStack.getItem())) {
            count += itemStack.getCount();
         }
      }

      return count;
   }

   public static int countItemExceptHotbar(Predicate<Item> item) {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();
      int count = 0;

      for (int i = 9; i < 36; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (item.test(itemStack.getItem())) {
            count += itemStack.getCount();
         }
      }

      return count;
   }

   public static int getSwordSlot() {
      Inventory playerInventory = CrystalPvP.mc.player.getInventory();

      for (int itemIndex = 0; itemIndex < 9; itemIndex++) {
         if (WorldUtils.isSword(playerInventory.getStack(itemIndex))) {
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

   public static int findSplash(StatusEffect type, int duration, int amplifier) {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();
      StatusEffectInstance potion = new StatusEffectInstance(Registries.STATUS_EFFECT.getEntry(type), duration, amplifier);

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (itemStack.getItem() instanceof SplashPotionItem) {
            String s = ((PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS)).getEffects().toString();
            if (s.contains(potion.toString())) {
               return i;
            }
         }
      }

      return -1;
   }

   public static boolean isThatSplash(StatusEffect type, int duration, int amplifier, ItemStack itemStack) {
      StatusEffectInstance potion = new StatusEffectInstance(Registries.STATUS_EFFECT.getEntry(type), duration, amplifier);
      return itemStack.getItem() instanceof SplashPotionItem
         && ((PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS)).getEffects().toString().contains(potion.toString());
   }

   public static int findTotemSlot() {
      assert CrystalPvP.mc.player != null;
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();

      for (int index = 9; index < 36; index++) {
         if (inv.getStack(index).getItem() == Items.TOTEM_OF_UNDYING) {
            return index;
         }
      }

      return -1;
   }

   public static boolean selectAxe() {
      int itemIndex = getAxeSlot();
      if (itemIndex != -1) {
         CrystalPvP.mc.player.getInventory().setSelectedSlot(itemIndex);
         return true;
      } else {
         return false;
      }
   }

   public static int findRandomTotemSlot() {
      PlayerInventory inventory = CrystalPvP.mc.player.getInventory();
      Random random = new Random();
      List<Integer> totemIndexes = new ArrayList<>();

      for (int i = 9; i < 36; i++) {
         if (inventory.getStack(i).getItem() == Items.TOTEM_OF_UNDYING) {
            totemIndexes.add(i);
         }
      }

      return !totemIndexes.isEmpty() ? totemIndexes.get(random.nextInt(totemIndexes.size())) : -1;
   }

   public static int findRandomPot(String potion) {
      PlayerInventory inventory = CrystalPvP.mc.player.getInventory();
      Random random = new Random();
      int slotIndex = random.nextInt(27) + 9;

      for (int i = 0; i < 27; i++) {
         int index = (slotIndex + i) % 36;
         ItemStack itemStack = inventory.getStack(index);
         if (itemStack.getItem() instanceof SplashPotionItem && (index != 36 || index != 37 || index != 38 || index != 39)) {
            return !((PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS)).getEffects().toString().contains(potion.toString()) ? -1 : index;
         }
      }

      return -1;
   }

   public static int findPot(StatusEffect effect, int duration, int amplifier) {
      assert CrystalPvP.mc.player != null;
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();
      StatusEffectInstance instance = new StatusEffectInstance(Registries.STATUS_EFFECT.getEntry(effect), duration, amplifier);

      for (int index = 9; index < 34; index++) {
         if (inv.getStack(index).getItem() instanceof SplashPotionItem
            && ((PotionContentsComponent)inv.getStack(index).get(DataComponentTypes.POTION_CONTENTS)).getEffects().toString().contains(instance.toString())) {
            return index;
         }
      }

      return -1;
   }

   public static List<Integer> getEmptyHotbarSlots() {
      PlayerInventory inventory = CrystalPvP.mc.player.getInventory();
      List<Integer> slots = new ArrayList<>();

      for (int i = 0; i < 9; i++) {
         if (inventory.getStack(i).isEmpty()) {
            slots.add(i);
         } else if (slots.contains(i) && !inventory.getStack(i).isEmpty()) {
            slots.remove(i);
         }
      }

      return slots;
   }

   public static int getAxeSlot() {
      Inventory playerInventory = CrystalPvP.mc.player.getInventory();

      for (int itemIndex = 0; itemIndex < 9; itemIndex++) {
         if (WorldUtils.isAxe(playerInventory.getStack(itemIndex))) {
            return itemIndex;
         }
      }

      return -1;
   }

   public static int countItem(Item item) {
      return countItem(i -> i == item);
   }
}
