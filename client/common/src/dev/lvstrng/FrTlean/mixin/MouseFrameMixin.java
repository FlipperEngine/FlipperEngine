package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.utils.CtrlHold;
import dev.lvstrng.FrTlean.utils.FrameHook;
import net.minecraft.class_312;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class MouseFrameMixin {
   public static void fev2$frame(class_312 var0, CallbackInfo var1) {
      CtrlHold.update();
      FrameHook.run();
   }
}
