package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.GlassButton;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_4264;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class ButtonMixin {
   private static final Map<Class<?>, Boolean> PLAIN = new HashMap<>();

   public static void onButton(class_4264 button, class_332 context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (GlassButton.draw(context, button)) {
         ci.cancel();
         if (!PLAIN.computeIfAbsent(button.getClass(), ButtonMixin::isPlain) || !GlassButton.name(context, button)) {
            button.method_48589(context, FrTlean.mc.field_1772, button.field_22763 ? 0xFFFFFFFF : 0xFF7A7A7A);
         }
      }
   }

   /** Buttons with a picture, and some of other mods, write their name in a way of their own. */
   private static boolean isPlain(Class<?> type) {
      try {
         return type.getMethod("method_48589", class_332.class, class_327.class, int.class).getDeclaringClass() == class_4264.class;
      } catch (ReflectiveOperationException e) {
         return false;
      }
   }
}
