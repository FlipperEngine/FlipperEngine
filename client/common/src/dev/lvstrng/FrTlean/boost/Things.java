package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Mc;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_1531;
import net.minecraft.class_1533;
import net.minecraft.class_1534;
import net.minecraft.class_1542;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2580;
import net.minecraft.class_2586;
import net.minecraft.class_2640;

/**
 * Chests, signs, item frames, armor stands and dropped items are each drawn on their own, which makes a full base slower than the whole land around it.
 * Far away they are left out. Players, mobs, crystals and everything that flies are never asked here.
 */
public final class Things {
   /** Blocks from the camera, 0 while the game decides alone. */
   public static double range;
   private static double x;
   private static double y;
   private static double z;

   private Things() {
   }

   static void frame() {
      if (range > 0.0) {
         class_243 eye = Mc.camPos(FrTlean.mc.field_1773.method_19418());
         x = eye.field_1352;
         y = eye.field_1351;
         z = eye.field_1350;
      }
   }

   static boolean hides(class_1297 entity, double cameraX, double cameraY, double cameraZ) {
      return range > 0.0
         && (entity instanceof class_1542 || entity instanceof class_1533 || entity instanceof class_1531 || entity instanceof class_1534 || entity instanceof class_1303)
         && entity.method_5649(cameraX, cameraY, cameraZ) > range * range
         && !entity.method_5851();
   }

   /** Asked for every block with a model of its own. A beacon's light and a portal are seen from far on purpose. */
   public static boolean hides(class_2586 block) {
      if (range <= 0.0 || block instanceof class_2580 || block instanceof class_2640) {
         return false;
      }

      class_2338 at = block.method_11016();
      double dx = at.method_10263() + 0.5 - x;
      double dy = at.method_10264() + 0.5 - y;
      double dz = at.method_10260() + 0.5 - z;
      return dx * dx + dy * dy + dz * dz > range * range;
   }
}
