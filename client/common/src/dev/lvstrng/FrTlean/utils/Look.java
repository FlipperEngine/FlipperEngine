package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.mixin.MinecraftClientAccessor$B;
import flipperv2.rt.Mc;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_2338;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_746;

/** What lies exactly where the player looks. Nothing in here ever turns his head. */
public final class Look {
   private Look() {
   }

   public static class_243 end(double reach) {
      class_746 me = FrTlean.mc.field_1724;
      return me.method_33571().method_1019(me.method_5828(1.0F).method_1021(reach));
   }

   /** The block a bucket finds, by the same rules as the game itself. Null when nothing is in reach. */
   public static class_3965 block(class_3959.class_242 fluids) {
      class_746 me = FrTlean.mc.field_1724;
      class_3965 hit = between(me.method_33571(), end(me.method_55754()), fluids);
      return hit.method_17783() == class_239.class_240.field_1332 ? hit : null;
   }

   public static class_3965 between(class_243 from, class_243 to, class_3959.class_242 fluids) {
      return FrTlean.mc.field_1687.method_17742(new class_3959(from, to, class_3959.class_3960.field_17559, fluids, FrTlean.mc.field_1724));
   }

   /** Uses the item in his hand, once. The click is shown like any other, and the game does not answer it a second time. */
   public static void useItem() {
      click();
      class_1269 result = FrTlean.mc.field_1761.method_2919(FrTlean.mc.field_1724, class_1268.field_5808);
      if (result.method_23665() && Mc.shouldSwing(result)) {
         FrTlean.mc.field_1724.method_6104(class_1268.field_5808);
      }
   }

   public static void useOn(class_3965 hit) {
      click();
      WorldUtils.placeBlock(hit, true);
   }

   private static void click() {
      MouseSimulation.mouseClick(1);
      // A click can last into the next tick, and the game would use the item again there.
      MinecraftClientAccessor$B.setItemUseCooldown(FrTlean.mc, 4);
   }

   /** Squared distance from a point to the nearest point of a block, which is how the server measures reach. */
   public static double squaredTo(class_243 eyes, class_2338 block) {
      double x = gap(eyes.field_1352, block.method_10263());
      double y = gap(eyes.field_1351, block.method_10264());
      double z = gap(eyes.field_1350, block.method_10260());
      return x * x + y * y + z * z;
   }

   private static double gap(double eye, int block) {
      return Math.max(0.0, Math.max(block - eye, eye - block - 1.0));
   }

   public static void say(CharSequence who, String what) {
      FrTlean.mc.field_1724.method_7353(class_2561.method_43470(who + ": " + what), true);
   }
}
