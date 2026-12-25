package dev.lvstrng.FrTlean.utils;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.mixin.ClientPlayerInteractionManagerAccessor$B;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1661;
import net.minecraft.class_1743;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1828;
import net.minecraft.class_7923;

public final class InventoryUtils {
   public static void setInvSlot(int var0) {
      if (Mc.slot(FrTlean.mc.field_1724.method_31548()) != var0) {
         Press.hotbar(var0);
      }

      Mc.setSlot(FrTlean.mc.field_1724.method_31548(), var0);
      ClientPlayerInteractionManagerAccessor$B.syncSlot(FrTlean.mc.field_1761);
   }

   public static boolean selectItemFromHotbar(Predicate<class_1792> var0) {
      class_1661 var1 = FrTlean.mc.field_1724.method_31548();

      for (int var2 = 0; var2 < 9; var2++) {
         class_1799 var3 = var1.method_5438(var2);
         if (var0.test(var3.method_7909())) {
            if (Mc.slot(var1) != var2) {
               Press.hotbar(var2);
            }

            Mc.setSlot(var1, var2);
            return true;
         }
      }

      return false;
   }

   public static boolean selectItemFromHotbar(class_1792 var0) {
      return selectItemFromHotbar((Predicate<class_1792>)(var1 -> var1 == var0));
   }

   public static boolean hasItemInHotbar(Predicate<class_1792> var0) {
      class_1661 var1 = FrTlean.mc.field_1724.method_31548();

      for (int var2 = 0; var2 < 9; var2++) {
         class_1799 var3 = var1.method_5438(var2);
         if (var0.test(var3.method_7909())) {
            return true;
         }
      }

      return false;
   }

   public static int countItem(Predicate<class_1792> var0) {
      class_1661 var1 = FrTlean.mc.field_1724.method_31548();
      int var2 = 0;

      for (int var3 = 0; var3 < 36; var3++) {
         class_1799 var4 = var1.method_5438(var3);
         if (var0.test(var4.method_7909())) {
            var2 += var4.method_7947();
         }
      }

      return var2;
   }

   public static int getSwordSlot() {
      class_1661 var0 = FrTlean.mc.field_1724.method_31548();

      for (int var1 = 0; var1 < 9; var1++) {
         if (Mc.isSword(var0.method_5438(var1).method_7909())) {
            return var1;
         }
      }

      return -1;
   }

   public static boolean selectSword() {
      int var0 = getSwordSlot();
      if (var0 != -1) {
         setInvSlot(var0);
         return true;
      } else {
         return false;
      }
   }

   public static int findSplash(class_1291 var0, int var1, int var2) {
      class_1661 var3 = FrTlean.mc.field_1724.method_31548();
      class_1293 var4 = new class_1293(class_7923.field_41174.method_47983(var0), var1, var2);

      for (int var5 = 0; var5 < 9; var5++) {
         class_1799 var6 = var3.method_5438(var5);
         if (var6.method_7909() instanceof class_1828) {
            String var7 = (Mc.potion(var6)).method_57397().toString();
            if (var7.contains(var4.toString())) {
               return var5;
            }
         }
      }

      return -1;
   }

   public static boolean isThatSplash(class_1291 var0, int var1, int var2, class_1799 var3) {
      class_1293 var4 = new class_1293(class_7923.field_41174.method_47983(var0), var1, var2);
      return var3.method_7909() instanceof class_1828
         && (Mc.potion(var3)).method_57397().toString().contains(var4.toString());
   }

   public static boolean selectAxe() {
      int var0 = getAxeSlot();
      if (var0 != -1) {
         if (Mc.slot(FrTlean.mc.field_1724.method_31548()) != var0) {
            Press.hotbar(var0);
         }

         Mc.setSlot(FrTlean.mc.field_1724.method_31548(), var0);
         return true;
      } else {
         return false;
      }
   }

   public static int findRandomPot(String var0) {
      class_1661 var1 = FrTlean.mc.field_1724.method_31548();
      Random var2 = new Random();
      int var3 = var2.nextInt(27) + 9;

      for (int var4 = 0; var4 < 27; var4++) {
         int var5 = (var3 + var4) % 36;
         class_1799 var6 = var1.method_5438(var5);
         if (var6.method_7909() instanceof class_1828 && (var5 != 36 || var5 != 37 || var5 != 38 || var5 != 39)) {
            return !(Mc.potion(var6)).method_57397().toString().contains(var0.toString()) ? -1 : var5;
         }
      }

      return -1;
   }

   public static int findPot(class_1291 var0, int var1, int var2) {
      assert FrTlean.mc.field_1724 != null;

      class_1661 var3 = FrTlean.mc.field_1724.method_31548();
      class_1293 var4 = new class_1293(class_7923.field_41174.method_47983(var0), var1, var2);

      for (int var5 = 9; var5 < 34; var5++) {
         if (var3.method_5438(var5).method_7909() instanceof class_1828
            && (Mc.potion(var3.method_5438(var5))).method_57397().toString().contains(var4.toString())) {
            return var5;
         }
      }

      return -1;
   }

   public static List<Integer> getEmptyHotbarSlots() {
      class_1661 var0 = FrTlean.mc.field_1724.method_31548();
      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 < 9; var2++) {
         if (var0.method_5438(var2).method_7960()) {
            var1.add(var2);
         } else if (var1.contains(var2) && !var0.method_5438(var2).method_7960()) {
            var1.remove(var2);
         }
      }

      return var1;
   }

   public static int getAxeSlot() {
      class_1661 var0 = FrTlean.mc.field_1724.method_31548();

      for (int var1 = 0; var1 < 9; var1++) {
         if (var0.method_5438(var1).method_7909() instanceof class_1743) {
            return var1;
         }
      }

      return -1;
   }

   public static int countItem(class_1792 var0) {
      return countItem((Predicate<class_1792>)(var1 -> var1 == var0));
   }
}
