package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.module.modules.client.PlayerShare;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_355;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class TabIconMixin {
   public static void fev2$tabRoom(class_355 var0, class_640 var1, CallbackInfoReturnable var2) {
      if (PlayerShare.marked(var1) && var2.getReturnValue() != null) {
         var2.setReturnValue(((class_2561)var2.getReturnValue()).method_27661().method_27693("   "));
      }
   }

   public static void fev2$tabIcon(class_355 var0, class_332 var1, int var2, int var3, int var4, class_640 var5, CallbackInfo var6) {
      PlayerShare.drawTabIcon(var1, var2, var3, var4, var5);
   }
}
