package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.function.BiConsumer;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_591;
import net.minecraft.class_742;
import net.minecraft.class_4587.class_4665;

public final class CosmeticsDraw {
   static final class_2960 WHITE = class_2960.method_60655("flipperv2", "textures/cosmetics/white.png");
   private static final int FULL_BRIGHT = 15728880;

   /** Hands geometry to the game, which may draw it now or later in the frame. */
   public interface Out {
      void draw(class_4587 pose, class_1921 layer, BiConsumer<class_4665, class_4588> geometry);
   }

   public void render(class_4587 var1, Out var2, int var3, class_742 var4, class_591 var11) {
      if (var4.method_5767()) {
         return;
      }

      Vfx.onPlayer(var1, var2, var4, var11);

      if (Doll.is(var4)) {
         Doll.draw(var1, var2, var3, var4, var11);
      }
   }
}
