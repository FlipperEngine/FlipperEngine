package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.cosmetics.CosmeticsRender;
import dev.lvstrng.FrTlean.cosmetics.Doll;
import net.minecraft.class_742;
import net.minecraft.class_1007;
import net.minecraft.class_10042;
import net.minecraft.class_10055;
import net.minecraft.class_11659;
import net.minecraft.class_12075;
import net.minecraft.class_1306;
import net.minecraft.class_2960;
import net.minecraft.class_4587;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_922;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class CosmeticsMixin {
   public static void onSubmit(class_922 renderer, class_10042 state, class_4587 pose, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      if (renderer instanceof class_1007<?> players && state instanceof class_10055 player) {
         CosmeticsRender.addTo(players);
         if (CosmeticsRender.hidden(player)) {
            ci.cancel();
         }
      }
   }

   /** What the doll holds goes to her hand. */
   public static void onHold(class_591 model, class_10055 state, class_1306 side, class_4587 pose, CallbackInfo ci) {
      class_742 doll = CosmeticsRender.doll(state);
      if (doll != null) {
         Doll.hold(doll, model, side, pose);
         ci.cancel();
      }
   }

   public static void onArm(class_1007<?> renderer, class_4587 pose, class_11659 queue, int light, class_2960 skin, class_630 arm, boolean sleeve, CallbackInfo ci) {
      if (Doll.is(FrTlean.mc.field_1724)) {
         Doll.arm(pose, (at, layer, geometry) -> queue.method_73483(at, layer, geometry::accept), light, arm == ((class_591)renderer.method_4038()).field_3401);
         ci.cancel();
      }
   }

   public static void onPosed(class_591 model, class_10055 state, CallbackInfo ci) {
      CosmeticsRender.posed(model, state);
   }
}
