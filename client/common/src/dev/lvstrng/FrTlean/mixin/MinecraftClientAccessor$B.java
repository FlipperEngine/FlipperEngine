package dev.lvstrng.FrTlean.mixin;

import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_310;

public final class MinecraftClientAccessor$B {
   private static final MethodHandle mh$b$3$field_1752 = Bridge.mh(
      MinecraftClientAccessor$B.class, 1, "net/minecraft/class_310", "field_1752", "I", "(Lnet/minecraft/class_310;I)V"
   );

   public static void setItemUseCooldown(class_310 var0, int var1) {
      b$3$field_1752(var0, var1);
   }

   private static void b$3$field_1752(net.minecraft.class_310 a0, int a1) {
      try {
         mh$b$3$field_1752.invokeExact(a0, a1);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }
}
