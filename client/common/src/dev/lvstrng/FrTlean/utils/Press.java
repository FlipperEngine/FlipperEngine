package dev.lvstrng.FrTlean.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Mc;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import net.minecraft.class_304;
import net.minecraft.class_310;
import org.lwjgl.glfw.GLFW;

public final class Press {
   private static MethodHandle boundKey;
   private static boolean ready;
   public static boolean synthetic;

   private Press() {
   }

   private static boolean init() {
      if (ready) {
         return boundKey != null;
      } else {
         ready = true;

         try {
            Lookup var1 = MethodHandles.privateLookupIn(class_304.class, MethodHandles.lookup());
            boundKey = var1.findGetter(
               class_304.class, "field_1655", Class.forName("net.minecraft.class_3675$class_306", false, class_304.class.getClassLoader())
            );
         } catch (Throwable var2) {
         }

         return boundKey != null;
      }
   }

   private static void onGameThread(Runnable var0) {
      if (RenderSystem.isOnRenderThread()) {
         var0.run();
      } else {
         class_310.method_1551().execute(var0);
      }
   }

   private static long window() {
      return FrTlean.mc.method_22683().method_4490();
   }

   public static boolean mouseHeld(int var0) {
      return GLFW.glfwGetMouseButton(window(), var0) == 1;
   }

   public static void mouse(int var0, int var1) {
      onGameThread(() -> {
         if (init()) {
            try {
               synthetic = true;
               Mc.mouseButton(window(), var0, var1);
            } catch (Throwable var6) {
            } finally {
               synthetic = false;
            }
         }
      });
   }

   public static void click(int var0) {
      onGameThread(() -> {
         mouse(var0, 1);
         if (!mouseHeld(var0)) {
            mouse(var0, 0);
         }
      });
   }

   public static int keyCode(class_304 var0) {
      if (!init()) {
         return -1;
      } else {
         try {
            Object var1 = (Object)boundKey.invoke((class_304)var0);
            return (Integer)var1.getClass().getMethod("method_1444").invoke(var1);
         } catch (Throwable var2) {
            return -1;
         }
      }
   }

   public static void key(class_304 var0) {
      onGameThread(() -> {
         if (init() && var0 != null) {
            int var1 = keyCode(var0);
            if (var1 >= 0) {
               try {
                  if (var1 <= 7) {
                     mouse(var1, 1);
                     if (!mouseHeld(var1)) {
                        mouse(var1, 0);
                     }
                  } else {
                     synthetic = true;
                     Mc.key(window(), var1, 1);
                     if (GLFW.glfwGetKey(window(), var1) != 1) {
                        Mc.key(window(), var1, 0);
                     }
                  }
               } catch (Throwable var6) {
               } finally {
                  synthetic = false;
               }
            }
         }
      });
   }

   private static void releaseKey(int code) {
      onGameThread(() -> {
         if (GLFW.glfwGetKey(window(), code) != 1) {
            try {
               synthetic = true;
               Mc.key(window(), code, 0);
            } catch (Throwable e) {
            } finally {
               synthetic = false;
            }
         }
      });
   }

   /** Drops the hotbar and use presses the game has not handled yet, for a module that has done all of it itself in the middle of a tick. */
   public static void forget() {
      for (class_304 key : FrTlean.mc.field_1690.field_1852) {
         while (key.method_1436()) {
         }
      }

      while (FrTlean.mc.field_1690.field_1904.method_1436()) {
      }

      MouseSimulation.mouseButtons.remove(1);
   }

   /** Presses the key of a hotbar slot and holds it as long as a click, so everything that shows key presses sees it. */
   public static void hotbar(int var0) {
      if (var0 >= 0 && var0 <= 8) {
         onGameThread(() -> {
            if (init() && FrTlean.mc.field_1690 != null && FrTlean.mc.field_1755 == null) {
               class_304[] var1 = FrTlean.mc.field_1690.field_1852;

               for (class_304 var5 : var1) {
                  while (var5.method_1436()) {
                  }
               }

               int var11 = keyCode(var1[var0]);
               if (var11 >= 0) {
                  try {
                     if (var11 <= 7) {
                        mouse(var11, 1);
                        if (!mouseHeld(var11)) {
                           mouse(var11, 0);
                        }
                     } else {
                        synthetic = true;
                        Mc.key(window(), var11, 1);
                        MouseSimulation.later(() -> releaseKey(var11));
                     }
                  } catch (Throwable var9) {
                  } finally {
                     synthetic = false;
                  }
               }
            }
         });
      }
   }
}
