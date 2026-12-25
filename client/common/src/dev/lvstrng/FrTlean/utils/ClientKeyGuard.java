package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.modules.client.SelfDestruct;
import dev.lvstrng.FrTlean.module.modules.misc.KeyPearl;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1074;
import net.minecraft.class_2561;
import net.minecraft.class_304;
import org.lwjgl.glfw.GLFW;

/** Right Shift belongs to the client. While any control of the game uses it, the client does nothing at all. */
public final class ClientKeyGuard {
   private static final List<Module> WAS_ON = new ArrayList<>();
   private static volatile boolean disabled;
   private static int ticks;

   private ClientKeyGuard() {
   }

   public static boolean isDisabled() {
      return disabled;
   }

   /** From the game thread, every tick, on the title screen too. */
   public static void tick() {
      if (ticks++ % 10 != 0 || FrTlean.INSTANCE == null || FrTlean.mc == null || FrTlean.mc.field_1690 == null) {
         return;
      }

      class_304 user = null;

      for (class_304 key : FrTlean.mc.field_1690.field_1839) {
         if (Press.keyCode(key) == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            user = key;
            break;
         }
      }

      if (user != null && !disabled) {
         stop(class_1074.method_4662(user.method_1431()));
      } else if (user == null && disabled) {
         disabled = false;
         if (!SelfDestruct.destruct) {
            WAS_ON.forEach(module -> module.setEnabled(true));
         }

         WAS_ON.clear();
      }
   }

   private static void stop(String control) {
      WAS_ON.clear();

      for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
         if (module.isEnabled()) {
            module.setEnabled(false);
            if (!(module instanceof ClickGUI || module instanceof SelfDestruct || module instanceof KeyPearl)) {
               WAS_ON.add(module);
            }
         }
      }

      disabled = true;
      if (FrTlean.mc.field_1724 != null) {
         FrTlean.mc.field_1705.method_1743().method_1812(class_2561.method_43470("FlipperEngine stopped: \"" + control + "\" uses Right Shift in Controls"));
      }
   }
}
