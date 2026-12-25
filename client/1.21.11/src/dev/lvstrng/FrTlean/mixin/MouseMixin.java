package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.MouseMoveListener;
import dev.lvstrng.FrTlean.event.events.MouseUpdateListener;
import dev.lvstrng.FrTlean.module.modules.vfx.SoundHud;
import net.minecraft.class_11910;
import net.minecraft.class_312;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class MouseMixin {
   public static void onMouseUpdate(class_312 ci, CallbackInfo var1) {
      EventManager.fire(new MouseUpdateListener.MouseUpdateEvent());
   }

   public static void onMouseMove(class_312 window, long x, double y, double ci, CallbackInfo var7) {
      MouseMoveListener.MouseMoveEvent var8 = new MouseMoveListener.MouseMoveEvent(x, y, ci);
      EventManager.fire(var8);
      if (var8.isCancelled()) {
         var7.cancel();
      }
   }

   public static void onMousePress(class_312 mouse, long window, class_11910 input, int action, CallbackInfo ci) {
      if (SoundHud.takes(input.comp_4801(), action)) {
         ci.cancel();
         return;
      }

      EventManager.fire(new ButtonListener.ButtonEvent(input.comp_4801(), window, action));
   }
}
