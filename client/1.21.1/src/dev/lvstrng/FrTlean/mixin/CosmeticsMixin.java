package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.cosmetics.CosmeticsRender;
import dev.lvstrng.FrTlean.cosmetics.Doll;
import dev.lvstrng.FrTlean.cosmetics.KillEffects;
import net.minecraft.class_1007;
import net.minecraft.class_1306;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_742;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class CosmeticsMixin {
   public static void fev2$cosmeticsBefore(
      class_1007 var0, class_742 var1, float var2, float var3, class_4587 var4, class_4597 var5, int var6, CallbackInfo var7
   ) {
      CosmeticsRender.before(var0, var1);
   }

   public static void onShown(class_1007 renderer, class_742 player, CallbackInfo ci) {
      CosmeticsRender.shown((class_591<?>)renderer.method_4038());
   }

   /** What the doll holds goes to her hand. */
   public static void onHold(class_591 model, class_1306 side, class_4587 pose, CallbackInfo ci) {
      class_742 doll = CosmeticsRender.dollNow();
      if (doll != null) {
         Doll.hold(doll, model, side, pose);
         ci.cancel();
      }
   }

   public static void onArm(class_1007 renderer, class_4587 pose, class_4597 buffers, int light, class_742 player, class_630 arm, class_630 sleeve, CallbackInfo ci) {
      if (Doll.is(player)) {
         Doll.arm(pose, (at, layer, geometry) -> geometry.accept(at.method_23760(), buffers.getBuffer(layer)), light, arm == ((class_591)renderer.method_4038()).field_3401);
         ci.cancel();
      }
   }

   public static void fev2$hideKilled(class_1007 var0, class_742 var1, float var2, float var3, class_4587 var4, class_4597 var5, int var6, CallbackInfo var7) {
      if (KillEffects.hide(var1)) {
         var7.cancel();
      }
   }

   public static void fev2$cosmeticsAfter(
      class_1007 var0, class_742 var1, float var2, float var3, class_4587 var4, class_4597 var5, int var6, CallbackInfo var7
   ) {
      CosmeticsRender.after(var0);
   }
}
