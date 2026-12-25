package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.utils.rotation.Rotation;
import java.util.List;
import java.util.stream.Stream;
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

   public static void rotateToBlock(class_2338 pos) {
      assert FrTlean.mc.field_1724 != null;

      Rotation rotation = RotationUtils.getDirection(FrTlean.mc.field_1724, pos.method_46558());
      FrTlean.mc.field_1724.method_36457((float)rotation.pitch());
      FrTlean.mc.field_1724.method_36456((float)rotation.yaw());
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

   public static Stream<class_2338> getAllInBoxStream(class_2338 from, class_2338 to) {
      class_2338 class_2338 = new class_2338(
         Math.min(from.method_10263(), to.method_10263()), Math.min(from.method_10264(), to.method_10264()), Math.min(from.method_10260(), to.method_10260())
      );
      class_2338 class_2338x = new class_2338(
         Math.max(from.method_10263(), to.method_10263()), Math.max(from.method_10264(), to.method_10264()), Math.max(from.method_10260(), to.method_10260())
      );
      Stream<class_2338> stream = Stream.iterate(class_2338, pos -> {
         int j = pos.method_10263();
         int k = pos.method_10264();
         int l = pos.method_10260();
         if (++j > class_2338.method_10263()) {
            j = class_2338x.method_10263();
            k++;
         }

         if (k > class_2338.method_10264()) {
            k = class_2338x.method_10264();
            l++;
         }

         if (l > class_2338.method_10260()) {
            throw new IllegalStateException("Stream limit didn't work.");
         } else {
            return new class_2338(j, k, l);
         }
      });
      int i = (class_2338x.method_10263() - class_2338.method_10263() + 1)
         * (class_2338x.method_10264() - class_2338.method_10264() + 1)
         * (class_2338x.method_10260() - class_2338.method_10260() + 1);
      return stream.limit(i);
   }
}
