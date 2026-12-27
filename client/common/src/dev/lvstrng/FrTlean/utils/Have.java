package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.function.Predicate;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_746;

/** What the player carries, anywhere on him. A module whose item is missing rests, and its key stays free for other things. */
public final class Have {
   private static long lookedAt;
   private static boolean crystals;

   private Have() {
   }

   public static boolean any(Predicate<class_1799> wanted) {
      class_746 me = FrTlean.mc.field_1724;
      if (me == null) {
         return false;
      }

      class_1661 inventory = me.method_31548();

      for (int slot = 0; slot < inventory.method_5439(); slot++) {
         if (wanted.test(inventory.method_5438(slot))) {
            return true;
         }
      }

      return false;
   }

   public static boolean item(class_1792 item) {
      return any(stack -> stack.method_31574(item));
   }

   /** Asked in every frame, so it looks only as often as something can change. */
   public static boolean crystals() {
      long now = System.nanoTime();
      if (now - lookedAt > 50_000_000L) {
         lookedAt = now;
         crystals = item(class_1802.field_8301);
      }

      return crystals;
   }
}
