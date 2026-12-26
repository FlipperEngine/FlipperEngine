package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.misc.AutoXP;
import dev.lvstrng.FrTlean.module.modules.misc.KeyPearl;
import dev.lvstrng.FrTlean.module.modules.misc.Prevent;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import org.lwjgl.glfw.GLFW;

/** Holding one key stops every combat module. They all show the same key. */
public final class CtrlHold {
   public static final KeybindSetting KEY = new KeybindSetting(EncryptedString.of("Stop Key"), -1, false)
      .setDescription(EncryptedString.of("While you hold this key no combat module does anything. Choosing it here chooses it in all of them"));
   private static volatile boolean held;

   private CtrlHold() {
   }

   public static boolean covers(Object listener) {
      return listener instanceof Module module
         && (module.getCategory() == Category.COMBAT || module.getCategory() == Category.SWORD || module.getCategory() == Category.SPEAR_MACE || module instanceof AutoXP || module instanceof KeyPearl || module instanceof Prevent);
   }

   public static boolean held() {
      return held;
   }

   /** From the game thread, every frame and every tick. */
   public static void update() {
      if (FrTlean.INSTANCE == null || FrTlean.mc == null) {
         return;
      }

      boolean now = isDown(KEY.getKey());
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

   private static boolean isDown(int key) {
      if (key < 0) {
         return false;
      }

      return key <= GLFW.GLFW_MOUSE_BUTTON_LAST ? Press.mouseHeld(key) : GLFW.glfwGetKey(FrTlean.mc.method_22683().method_4490(), key) == 1;
   }
}
