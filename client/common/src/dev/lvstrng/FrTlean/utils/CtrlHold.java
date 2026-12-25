package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.misc.AutoXP;
import dev.lvstrng.FrTlean.module.modules.misc.KeyPearl;
import dev.lvstrng.FrTlean.module.modules.misc.Prevent;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import org.lwjgl.glfw.GLFW;

/** Holding Left Ctrl stops every crystal module. They all show the same switch. */
public final class CtrlHold {
   public static final BooleanSetting SETTING = new BooleanSetting(EncryptedString.of("Ctrl Stops All"), false)
      .setDescription(EncryptedString.of("While you hold Left Ctrl no crystal module does anything. One switch: turning it on here turns it on in all of them"));
   private static volatile boolean held;

   private CtrlHold() {
   }

   public static boolean covers(Object listener) {
      return listener instanceof Module module
         && (module.getCategory() == Category.COMBAT || module instanceof AutoXP || module instanceof KeyPearl || module instanceof Prevent);
   }

   public static boolean held() {
      return held;
   }

   /** From the game thread, every frame and every tick. */
   public static void update() {
      if (FrTlean.INSTANCE == null || FrTlean.mc == null) {
         return;
      }

      boolean now = SETTING.getValue() && GLFW.glfwGetKey(FrTlean.mc.method_22683().method_4490(), GLFW.GLFW_KEY_LEFT_CONTROL) == 1;
      if (now && !held) {
         held = true;

         for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
            if (covers(module) && module.isEnabled()) {
               module.onHold();
            }
         }
      }

      held = now;
   }
}
