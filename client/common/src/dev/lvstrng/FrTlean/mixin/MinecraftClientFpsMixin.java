package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.module.modules.misc.Lost;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class MinecraftClientFpsMixin {
   public static void onGetCurrentFps(class_310 cir, CallbackInfoReturnable var1) {
      Lost var2 = Lost.get();
      if (var2 != null && var2.isEnabled() && var2.isHidingFps()) {
         var1.setReturnValue(0);
      }
   }
}
