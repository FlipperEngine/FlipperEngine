package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import net.minecraft.class_11908;
import net.minecraft.class_309;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class KeyboardMixin {
   public static void onPress(class_309 keyboard, long window, int action, class_11908 input, CallbackInfo ci) {
      EventManager.fire(new ButtonListener.ButtonEvent(input.comp_4795(), window, action));
   }
}
