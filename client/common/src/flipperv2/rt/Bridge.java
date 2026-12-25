package flipperv2.rt;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Field;

public final class Bridge {
   private Bridge() {
   }

   public static MethodHandle mh(Class<?> var0, int var1, String var2, String var3, String var4, String var5) {
      ClassLoader var6 = var0.getClassLoader();
      MethodType var7 = MethodType.fromMethodDescriptorString(var5, var6);

      try {
         Class var8 = Class.forName(var2.replace('/', '.'), false, var6);
         ReflectiveOperationException var16 = null;

         for (Class var17 = var8; var17 != null; var17 = var17.getSuperclass()) {
            try {
               Lookup var11 = MethodHandles.privateLookupIn(var17, MethodHandles.lookup());

               MethodHandle var12 = switch (var1) {
                  case 0 -> var11.findGetter(var17, var3, MethodType.fromMethodDescriptorString("()" + var4, var6).returnType());
                  case 1 -> {
                     Field var13 = var17.getDeclaredField(var3);
                     var13.setAccessible(true);
                     yield var11.unreflectSetter(var13);
                  }
                  case 2 -> var11.findStaticGetter(var17, var3, MethodType.fromMethodDescriptorString("()" + var4, var6).returnType());
                  case 3 -> var11.findStaticSetter(var17, var3, MethodType.fromMethodDescriptorString("()" + var4, var6).returnType());
                  case 4 -> var11.findVirtual(var17, var3, MethodType.fromMethodDescriptorString(var4, var6));
                  case 5 -> var11.findStatic(var17, var3, MethodType.fromMethodDescriptorString(var4, var6));
                  default -> var11.findSpecial(var17, var3, MethodType.fromMethodDescriptorString(var4, var6), var17);
               };
               return var12.asType(var7);
            } catch (NoSuchMethodException | IllegalAccessException | NoSuchFieldException var14) {
               var16 = var14;
            }
         }

         throw var16 != null ? var16 : new NoSuchFieldException(var3);
      } catch (Throwable var15) {
         String var9 = var2 + "." + var3 + " " + var4;
         MethodHandle var10 = MethodHandles.throwException(var7.returnType(), UnsupportedOperationException.class)
            .bindTo(new UnsupportedOperationException("missing " + var9));
         return MethodHandles.dropArguments(var10, 0, var7.parameterList());
      }
   }
}
