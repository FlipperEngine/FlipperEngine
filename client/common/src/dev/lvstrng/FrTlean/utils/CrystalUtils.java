package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_2680;

public final class CrystalUtils {
   public static boolean canPlaceCrystalClient(class_2338 block) {
      class_2680 class_2680 = FrTlean.mc.field_1687.method_8320(block);
      return !class_2680.method_27852(class_2246.field_10540) && !class_2680.method_27852(class_2246.field_9987)
         ? false
         : canPlaceCrystalClientAssumeObsidian(block);
   }

   public static boolean canPlaceCrystalClientAssumeObsidian(class_2338 block) {
      class_2338 class_2338 = block.method_10084();
      if (!FrTlean.mc.field_1687.method_22347(class_2338)) {
         return false;
      } else {
         double d0 = class_2338.method_10263();
         double d1 = class_2338.method_10264();
         double d2 = class_2338.method_10260();
         List<class_1297> list = FrTlean.mc.field_1687.method_8335(null, new class_238(d0, d1, d2, d0 + 1.0, d1 + 2.0, d2 + 1.0));
         return list.isEmpty();
      }
   }

   public static boolean canPlaceCrystalServer(class_2338 pos) {
      class_2680 class_2680 = FrTlean.mc.field_1687.method_8320(pos);
      if (class_2680.method_27852(class_2246.field_10540) && class_2680.method_27852(class_2246.field_9987)) {
         class_2338 class_2338 = pos.method_10084();
         if (!FrTlean.mc.field_1687.method_22347(class_2338)) {
            return false;
         } else {
            double d0 = class_2338.method_10263();
            double d1 = class_2338.method_10264();
            double d2 = class_2338.method_10260();
            List<class_1297> list = FrTlean.mc.field_1687.method_8335(null, new class_238(d0, d1, d2, d0 + 1.0, d1 + 2.0, d2 + 1.0));
            return list.isEmpty();
         }
      } else {
         return false;
      }
   }
}
