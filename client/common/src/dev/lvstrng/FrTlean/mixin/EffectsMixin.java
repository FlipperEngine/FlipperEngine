package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.module.modules.client.FpsBoost;
import net.minecraft.class_1799;
import net.minecraft.class_2394;
import net.minecraft.class_702;
import net.minecraft.class_703;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class EffectsMixin {
   public static void onMake(
      class_702 engine, class_2394 effect, double x, double y, double z, double dx, double dy, double dz, CallbackInfoReturnable cir
   ) {
      if (!FpsBoost.allowParticle(effect)) {
         cir.setReturnValue(null);
      }
   }

   public static void onAdd(class_702 engine, class_703 particle, CallbackInfo ci) {
      if (!FpsBoost.allowDust(particle)) {
         ci.cancel();
      }
   }

   public static void onItemOnScreen(class_757 renderer, class_1799 item, CallbackInfo ci) {
      if (FpsBoost.hidesTotem(item)) {
         ci.cancel();
      }
   }
}
