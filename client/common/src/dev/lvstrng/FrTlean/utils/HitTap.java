package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import net.minecraft.class_304;
import org.lwjgl.glfw.GLFW;

public final class HitTap {
   private HitTap() {
   }

   /** Whether the player really holds the key right now. */
   public static boolean physical(class_304 key) {
      int code = Press.keyCode(key);
      if (code < 0) {
         return false;
      }

      long window = FrTlean.mc.method_22683().method_4490();
      return code <= 7 ? GLFW.glfwGetMouseButton(window, code) == 1 : GLFW.glfwGetKey(window, code) == 1;
   }
}
