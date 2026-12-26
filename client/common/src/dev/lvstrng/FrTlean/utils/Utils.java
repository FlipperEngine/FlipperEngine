package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Theme;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import net.minecraft.class_1297;
import net.minecraft.class_640;

public final class Utils {
   /** What the client marks things with: white, or the main colour of the Theme module. */
   public static Color getMainColor(int alpha, int unused) {
      Color color = Theme.active() ? Theme.main() : Color.WHITE;
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
   }

   public static int getPing(class_1297 class_12972) {
      if (FrTlean.mc.method_1562().method_48296() == null) {
         return 0;
      } else {
         class_640 class_640 = FrTlean.mc.method_1562().method_2871(class_12972.method_5667());
         return class_640 == null ? 0 : class_640.method_2959();
      }
   }
}
