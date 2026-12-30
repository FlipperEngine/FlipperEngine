package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_2338;
import net.minecraft.class_238;

public final class CrystalUtils {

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
}
