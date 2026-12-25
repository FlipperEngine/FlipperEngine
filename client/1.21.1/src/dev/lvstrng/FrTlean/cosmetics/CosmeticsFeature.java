package dev.lvstrng.FrTlean.cosmetics;

import net.minecraft.class_3883;
import net.minecraft.class_3887;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_591;
import net.minecraft.class_742;

public final class CosmeticsFeature extends class_3887<class_742, class_591<class_742>> {
   private final CosmeticsDraw drawer = new CosmeticsDraw();

   public CosmeticsFeature(class_3883<class_742, class_591<class_742>> renderer) {
      super(renderer);
   }

   @Override
   public void method_4199(
      class_4587 pose, class_4597 buffers, int light, class_742 player, float limbPos, float limbSpeed, float delta, float age, float yaw, float pitch
   ) {
      this.drawer
         .render(
            pose,
            (at, layer, geometry) -> geometry.accept(at.method_23760(), buffers.getBuffer(layer)),
            light,
            player,
            this.method_17165(),
            limbPos,
            limbSpeed,
            age,
            yaw,
            pitch
         );
   }
}
