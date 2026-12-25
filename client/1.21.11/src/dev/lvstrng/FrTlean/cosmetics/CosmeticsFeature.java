package dev.lvstrng.FrTlean.cosmetics;

import net.minecraft.class_10055;
import net.minecraft.class_11659;
import net.minecraft.class_11785;
import net.minecraft.class_3883;
import net.minecraft.class_3887;
import net.minecraft.class_4587;
import net.minecraft.class_591;
import net.minecraft.class_742;

public final class CosmeticsFeature extends class_3887<class_10055, class_591> {
   private final CosmeticsDraw drawer = new CosmeticsDraw();

   public CosmeticsFeature(class_3883<class_10055, class_591> renderer) {
      super(renderer);
   }

   @Override
   public void method_4199(class_4587 pose, class_11659 queue, int light, class_10055 state, float yaw, float pitch) {
      if (CosmeticsRender.entity(state) instanceof class_742 player) {
         // After armor, which would otherwise be painted over the light on it
         class_11785 later = queue.method_73529(10);
         this.drawer
            .render(
               pose,
               (at, layer, geometry) -> later.method_73483(at, layer, geometry::accept),
               light,
               player,
               this.method_17165(),
               state.field_53450,
               state.field_53451,
               state.field_53328,
               yaw,
               pitch
            );
      }
   }
}
