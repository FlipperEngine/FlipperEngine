package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.CrosshairHud;
import dev.lvstrng.FrTlean.gui.Notice;
import dev.lvstrng.FrTlean.gui.ServerEye;
import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.HudListener;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class InGameHudMixin {
   public static void onRenderHud(class_329 context, class_332 tickCounter, class_9779 ci, CallbackInfo var3) {
      HudListener.HudEvent var4 = new HudListener.HudEvent(tickCounter, ci.method_60637(true));
      EventManager.fire(var4);
   }

   public static void onCrosshair(class_332 context, class_9779 ticks, CallbackInfo ci) {
      if (CrosshairHud.replaces()) {
         ci.cancel();
      }
   }

   public static void afterHud(class_329 hud, class_332 context, class_9779 ticks, CallbackInfo ci) {
      if (FrTlean.mc != null && FrTlean.mc.field_1755 == null) {
         CrosshairHud.draw(context);
         ServerEye.over(null, context);
         Notice.over(context);
      }
   }
}
