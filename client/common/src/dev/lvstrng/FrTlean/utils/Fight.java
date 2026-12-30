package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_3966;

/**
 * Whom the player fights: the one he hit last with his own mouse. A hit of a module never counts. The trigger bots only go on with somebody he began with
 * himself, and rest again once he hits while he sneaks.
 */
public final class Fight {
   private static class_1309 last;
   private static boolean going;

   private Fight() {
   }

   /** A key or mouse button the player really pressed, before the game does anything with it. */
   public static void onPress(int button) {
      if (FrTlean.mc.field_1724 == null
         || FrTlean.mc.field_1755 != null
         || button != Press.keyCode(FrTlean.mc.field_1690.field_1886)
         || !(FrTlean.mc.field_1765 instanceof class_3966 hit)
         || !(hit.method_17782() instanceof class_1309 living)
         || living.method_29504()
         || living instanceof class_1657 player && FrTlean.INSTANCE.getFriendManager().isFriend(player)) {
         return;
      }

      last = living;
      going = !FrTlean.mc.field_1724.method_5715();
   }

   /** The trigger bots wait for the next hit of his own. */
   public static void rest() {
      going = false;
   }

   private static class_1309 last() {
      if (last == null || FrTlean.mc.field_1687 == null) {
         return null;
      }

      if (last.method_29504()) {
         last = null;
         going = false;
      } else if (last.method_31481()) {
         // He was out of sight for a while and is another object now.
         for (class_1657 player : FrTlean.mc.field_1687.method_18456()) {
            if (player.method_5667().equals(last.method_5667())) {
               last = player;
               return last;
            }
         }

         return null;
      }

      return last;
   }

   /** Whether a trigger bot may hit this one. */
   public static boolean goesOn(class_1297 target) {
      return target != null && target == last() && going;
   }

   /** The player he hit last, null if there is none or he is dead or away. */
   public static class_1657 rival() {
      return last() instanceof class_1657 player ? player : null;
   }
}
