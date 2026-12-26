package dev.lvstrng.FrTlean.utils;

import net.minecraft.class_1799;
import net.minecraft.class_1887;
import net.minecraft.class_5321;
import net.minecraft.class_6880;

/** What an item can do. */
public final class Gear {
   private Gear() {
   }

   public static int level(class_1799 stack, class_5321<class_1887> enchantment) {
      for (class_6880<class_1887> entry : stack.method_58657().method_57534()) {
         if (entry.method_40225(enchantment)) {
            return stack.method_58657().method_57536(entry);
         }
      }

      return 0;
   }
}
