package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.class_312;
import org.lwjgl.glfw.GLFW;

/** Reads and moves the mouse cursor, in window coordinates. */
public final class HumanCursor {
   private static final MethodHandle MOVED = find();

   private HumanCursor() {
   }

   private static MethodHandle find() {
      try {
         return MethodHandles.privateLookupIn(class_312.class, MethodHandles.lookup())
            .findVirtual(class_312.class, "method_1600", MethodType.methodType(void.class, long.class, double.class, double.class));
      } catch (ReflectiveOperationException e) {
         return null;
      }
   }

   private static long window() {
      return FrTlean.mc.method_22683().method_4490();
   }

   public static double mouseX() {
      return FrTlean.mc.field_1729.method_1603();
   }

   public static double mouseY() {
      return FrTlean.mc.field_1729.method_1604();
   }

   public static double guiToWindowX() {
      return (double)FrTlean.mc.method_22683().method_4480() / Math.max(1, FrTlean.mc.method_22683().method_4486());
   }

   public static double guiToWindowY() {
      return (double)FrTlean.mc.method_22683().method_4507() / Math.max(1, FrTlean.mc.method_22683().method_4502());
   }

   /** Where the desktop says the cursor is. */
   public static double[] real() {
      double[] x = new double[1];
      double[] y = new double[1];
      GLFW.glfwGetCursorPos(window(), x, y);
      return new double[]{x[0], y[0]};
   }

   public static void set(double x, double y) {
      if (MOVED != null) {
         GLFW.glfwSetCursorPos(window(), x, y);
         Press.synthetic = true;

         try {
            MOVED.invoke((class_312)FrTlean.mc.field_1729, (long)window(), (double)x, (double)y);
         } catch (Throwable e) {
            // The game keeps the old position for this frame.
         } finally {
            Press.synthetic = false;
         }
      }
   }
}
