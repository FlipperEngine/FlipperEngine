package dev.lvstrng.FrTlean.mixin;

import flipperv2.rt.Mc;
import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_304;
import net.minecraft.class_3675;

public class KeyBindingMixin {
   private static final MethodHandle mh$b$0$field_1655 = Bridge.mh(
      KeyBindingMixin.class,
      0,
      "net/minecraft/class_304",
      "field_1655",
      "Lnet/minecraft/class_3675$class_306;",
      "(Lnet/minecraft/class_304;)Lnet/minecraft/class_3675$class_306;"
   );
   private static final MethodHandle mh$b$1$method_23481 = Bridge.mh(
      KeyBindingMixin.class, 4, "net/minecraft/class_304", "method_23481", "(Z)V", "(Lnet/minecraft/class_304;Z)V"
   );

   public static boolean isActuallyPressed(class_304 var0) {
      int var3 = b$0$field_1655(var0).method_1444();
      return Mc.keyDown(var3);
   }

   public static void resetPressed(class_304 var0) {
      b$1$method_23481(var0, isActuallyPressed(var0));
   }

   private static net.minecraft.class_3675.class_306 b$0$field_1655(net.minecraft.class_304 a0) {
      try {
         return (net.minecraft.class_3675.class_306)mh$b$0$field_1655.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }

   private static void b$1$method_23481(net.minecraft.class_304 a0, boolean a1) {
      try {
         mh$b$1$method_23481.invokeExact(a0, a1);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }
}
