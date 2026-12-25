package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.cosmetics.CosmeticsDraw;
import dev.lvstrng.FrTlean.cosmetics.Vfx;
import dev.lvstrng.FrTlean.module.modules.vfx.Effect;
import net.minecraft.class_630;
import net.minecraft.class_811;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_2960;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_11659;
import net.minecraft.class_12074;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class VfxMixin {
   private static CosmeticsDraw.Out out(class_11659 buffers) {
      return (at, layer, geometry) -> buffers.method_73483(at, layer, geometry::accept);
   }

   public static void onArm(class_4587 pose, class_11659 buffers, int light, class_2960 skin, class_630 arm, boolean sleeve, CallbackInfo ci) {
      Vfx.onArm(pose, out(buffers), arm);
   }

   /** The game's own outline makes way for the white one. */
   public static void onOutline(class_4587 pose, class_4588 lines, double x, double y, double z, class_12074 outline, int color, float width, CallbackInfo ci) {
      if (Effect.on(Effect.Kind.OUTLINE) != null) {
         ci.cancel();
      }
   }

   public static void onBlockLight(class_1297 entity, class_2338 pos, CallbackInfoReturnable<Integer> cir) {
      if (Vfx.isLit(entity)) {
         cir.setReturnValue(15);
      }
   }
}
