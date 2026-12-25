package dev.lvstrng.FrTlean.mixin;

import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_636;

public final class ClientPlayerInteractionManagerAccessor$B {
   private static final MethodHandle mh$b$0$method_2911 = Bridge.mh(
      ClientPlayerInteractionManagerAccessor$B.class, 4, "net/minecraft/class_636", "method_2911", "()V", "(Lnet/minecraft/class_636;)V"
   );

   public static void syncSlot(class_636 var0) {
      b$0$method_2911(var0);
   }

   private static void b$0$method_2911(net.minecraft.class_636 a0) {
      try {
         mh$b$0$method_2911.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }
}
