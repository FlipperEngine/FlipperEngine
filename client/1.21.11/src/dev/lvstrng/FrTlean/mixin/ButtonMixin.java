package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.gui.GlassButton;
import net.minecraft.class_332;
import net.minecraft.class_4264;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class ButtonMixin {
   private static boolean drawn;

   /** The slab of any button. */
   public static void onSlab(class_4264 button, class_332 context, CallbackInfo ci) {
      if (drawn || GlassButton.draw(context, button)) {
         ci.cancel();
      }

      drawn = false;
   }

   /** A plain button, slab and name. */
   public static void onButton(class_4264 button, class_332 context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      drawn = GlassButton.draw(context, button);
      if (drawn && GlassButton.name(context, button)) {
         drawn = false;
         ci.cancel();
      }
   }
}
