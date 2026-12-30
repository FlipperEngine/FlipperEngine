package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_1542;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_4969;

public final class BlockUtils {
   public static boolean isBlock(class_2338 pos, class_2248 block) {
      return FrTlean.mc.field_1687.method_8320(pos).method_26204() == block;
   }

   public static boolean isAnchorCharged(class_2338 pos) {
      return isBlock(pos, class_2246.field_23152) ? (Integer)FrTlean.mc.field_1687.method_8320(pos).method_11654(class_4969.field_23153) != 0 : false;
   }

   public static boolean isAnchorNotCharged(class_2338 pos) {
      return isBlock(pos, class_2246.field_23152) ? (Integer)FrTlean.mc.field_1687.method_8320(pos).method_11654(class_4969.field_23153) == 0 : false;
   }

   public static boolean canPlaceBlockClient(class_2338 block) {
      class_2338 class_2338 = block.method_10084();
      if (!FrTlean.mc.field_1687.method_22347(class_2338)) {
         return false;
      } else {
         double d0 = class_2338.method_10263();
         double d1 = class_2338.method_10264();
         double d2 = class_2338.method_10260();
         List<class_1297> list = FrTlean.mc.field_1687.method_8335(null, new class_238(d0, d1, d2, d0 + 1.0, d1 + 1.0, d2 + 1.0));
         list.removeIf(entity -> entity instanceof class_1542);
         return list.isEmpty();
      }
   }
}
