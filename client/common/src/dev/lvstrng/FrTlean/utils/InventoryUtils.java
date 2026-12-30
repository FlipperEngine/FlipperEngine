package dev.lvstrng.FrTlean.utils;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.mixin.ClientPlayerInteractionManagerAccessor$B;
import java.util.function.Predicate;
import net.minecraft.class_1661;
import net.minecraft.class_1743;
import net.minecraft.class_1792;
import net.minecraft.class_1799;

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
