package dev.lvstrng.FrTlean.mixin;

import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_310;
import net.minecraft.class_312;

public final class MinecraftClientAccessor$B {
   private static final MethodHandle mh$b$0$field_1729 = Bridge.mh(
      MinecraftClientAccessor$B.class,
      0,
      "net/minecraft/class_310",
      "field_1729",
      "Lnet/minecraft/class_312;",
      "(Lnet/minecraft/class_310;)Lnet/minecraft/class_312;"
   );
   private static final MethodHandle mh$b$1$method_1583 = Bridge.mh(
      MinecraftClientAccessor$B.class, 4, "net/minecraft/class_310", "method_1583", "()V", "(Lnet/minecraft/class_310;)V"
   );
   private static final MethodHandle mh$b$2$method_1536 = Bridge.mh(
      MinecraftClientAccessor$B.class, 4, "net/minecraft/class_310", "method_1536", "()Z", "(Lnet/minecraft/class_310;)Z"
   );
   private static final MethodHandle mh$b$3$field_1752 = Bridge.mh(
      MinecraftClientAccessor$B.class, 1, "net/minecraft/class_310", "field_1752", "I", "(Lnet/minecraft/class_310;I)V"
   );

   public static class_312 getMouse(class_310 var0) {
      return b$0$field_1729(var0);
   }

   public static void invokeDoItemUse(class_310 var0) {
      b$1$method_1583(var0);
   }

   public static boolean invokeDoAttack(class_310 var0) {
      return b$2$method_1536(var0);
   }

   public static void setItemUseCooldown(class_310 var0, int var1) {
      b$3$field_1752(var0, var1);
   }

   private static net.minecraft.class_312 b$0$field_1729(net.minecraft.class_310 a0) {
      try {
         return (net.minecraft.class_312)mh$b$0$field_1729.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }

   private static void b$1$method_1583(net.minecraft.class_310 a0) {
      try {
         mh$b$1$method_1583.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }

   private static boolean b$2$method_1536(net.minecraft.class_310 a0) {
      try {
         return (boolean)mh$b$2$method_1536.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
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
