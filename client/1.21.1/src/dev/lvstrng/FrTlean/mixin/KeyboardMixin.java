package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import net.minecraft.class_309;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class KeyboardMixin {
   public static void onPress(class_309 window, long key, int scancode, int action, int modifiers, int ci, CallbackInfo var7) {
      EventManager.fire(new ButtonListener.ButtonEvent(scancode, key, modifiers));
   }
}
