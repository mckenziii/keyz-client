// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.crystal.util;

import free.minced.compat.Compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import free.minced.crystal.CrystalPvP;
import free.minced.mixin.accesors.IInteractionManager;
//? if >=1.12 {
import free.minced.compat.SlotActionType;
import net.minecraft.item.Items;
import net.minecraft.item.SplashPotionItem;
//?} else
/*import net.minecraft.item.PotionItem;*/

public final class InventoryUtils {
   public static void setInvSlot(int slot) {
      Compat.setSelectedSlot(CrystalPvP.mc.player.getInventory(), slot);
      ((IInteractionManager)CrystalPvP.mc.interactionManager).syncSlot();
   }

   public static boolean selectItemFromHotbar(Predicate<Item> item) {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (item.test(itemOf(itemStack))) {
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
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (item.test(itemOf(itemStack))) {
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
         if (item.test(itemOf(itemStack))) {
            count += Compat.count(itemStack);
         }
      }

      return count;
   }

   public static int countItemExceptHotbar(Predicate<Item> item) {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();
      int count = 0;

      for (int i = 9; i < 36; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (item.test(itemOf(itemStack))) {
            count += Compat.count(itemStack);
         }
      }

      return count;
   }

   public static int getSwordSlot() {
      PlayerInventory playerInventory = CrystalPvP.mc.player.getInventory();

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
      StatusEffectInstance potion = free.minced.compat.Compat.effectInstance(type, duration, amplifier);

      for (int i = 0; i < 9; i++) {
         ItemStack itemStack = inv.getStack(i);
         if (isSplash(itemStack)) {
            String s = free.minced.compat.Compat.potionEffects(itemStack).toString();
            if (s.contains(potion.toString())) {
               return i;
            }
         }
      }

      return -1;
   }

   public static boolean isThatSplash(StatusEffect type, int duration, int amplifier, ItemStack itemStack) {
      StatusEffectInstance potion = free.minced.compat.Compat.effectInstance(type, duration, amplifier);
      return isSplash(itemStack)
         && free.minced.compat.Compat.potionEffects(itemStack).toString().contains(potion.toString());
   }

   /** First totem in the main inventory (9-35), or -1. There are no totems before 1.11 (always -1 there). */
   public static int findTotemSlot() {
      assert CrystalPvP.mc.player != null;
      //? if >=1.12 {
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();

      for (int index = 9; index < 36; index++) {
         if (inv.getStack(index).getItem() == Items.TOTEM_OF_UNDYING) {
            return index;
         }
      }
      //?}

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
      PlayerInventory inventory = CrystalPvP.mc.player.getInventory();
      Random random = new Random();
      List<Integer> totemIndexes = new ArrayList<>();

      //? if >=1.12 {
      for (int i = 9; i < 36; i++) {
         if (inventory.getStack(i).getItem() == Items.TOTEM_OF_UNDYING) {
            totemIndexes.add(i);
         }
      }
      //?}

      return !totemIndexes.isEmpty() ? totemIndexes.get(random.nextInt(totemIndexes.size())) : -1;
   }

   public static int findRandomPot(String potion) {
      PlayerInventory inventory = CrystalPvP.mc.player.getInventory();
      Random random = new Random();
      int slotIndex = random.nextInt(27) + 9;

      for (int i = 0; i < 27; i++) {
         int index = (slotIndex + i) % 36;
         ItemStack itemStack = inventory.getStack(index);
         if (isSplash(itemStack) && (index != 36 || index != 37 || index != 38 || index != 39)) {
            return !free.minced.compat.Compat.potionEffects(itemStack).toString().contains(potion.toString()) ? -1 : index;
         }
      }

      return -1;
   }

   public static int findPot(StatusEffect effect, int duration, int amplifier) {
      assert CrystalPvP.mc.player != null;
      PlayerInventory inv = CrystalPvP.mc.player.getInventory();
      StatusEffectInstance instance = free.minced.compat.Compat.effectInstance(effect, duration, amplifier);

      for (int index = 9; index < 34; index++) {
         if (isSplash(inv.getStack(index))
            && free.minced.compat.Compat.potionEffects(inv.getStack(index)).toString().contains(instance.toString())) {
            return index;
         }
      }

      return -1;
   }

   public static List<Integer> getEmptyHotbarSlots() {
      PlayerInventory inventory = CrystalPvP.mc.player.getInventory();
      List<Integer> slots = new ArrayList<>();

      for (int i = 0; i < 9; i++) {
         if (Compat.isEmpty(inventory.getStack(i))) {
            slots.add(i);
         } else if (slots.contains(i) && !Compat.isEmpty(inventory.getStack(i))) {
            slots.remove(i);
         }
      }

      return slots;
   }

   public static int getAxeSlot() {
      PlayerInventory playerInventory = CrystalPvP.mc.player.getInventory();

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

   /** The stack's item; null for no item (1.8 keeps empty slots as null). */
   private static Item itemOf(ItemStack stack) {
      return stack == null ? null : stack.getItem();
   }

   /** A splash (thrown) potion: its own item since 1.9, a potion with the splash bit before. */
   public static boolean isSplash(ItemStack stack) {
      if (Compat.isEmpty(stack)) return false;
      //? if >=1.12 {
      return stack.getItem() instanceof SplashPotionItem;
      //?} else
      /*return stack.getItem() instanceof PotionItem && PotionItem.isThrowable(stack.getData());*/
   }

   //? if >=1.12 {
   /** The offhand's slot in the player's inventory screen. */
   public static final int OFFHAND_SCREEN_SLOT = 45;

   /**
    * Moves the stack in a screen slot into the offhand, swapping out what was there (modern Minecraft does this with
    * one SWAP click on button 40; 1.12 has no such click, so it's picked up, put down and the old item put back).
    */
   public static void moveToOffhand(int syncId, int slotId) {
      if (slotId == OFFHAND_SCREEN_SLOT) return;
      CrystalPvP.mc.interactionManager.clickSlot(syncId, slotId, 0, SlotActionType.PICKUP, CrystalPvP.mc.player);
      CrystalPvP.mc.interactionManager.clickSlot(syncId, OFFHAND_SCREEN_SLOT, 0, SlotActionType.PICKUP, CrystalPvP.mc.player);
      if (!Compat.isEmpty(CrystalPvP.mc.player.getInventory().getCursorStack())) {
         CrystalPvP.mc.interactionManager.clickSlot(syncId, slotId, 0, SlotActionType.PICKUP, CrystalPvP.mc.player);
      }
   }
   //?}
}
