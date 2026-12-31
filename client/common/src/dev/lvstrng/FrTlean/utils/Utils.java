package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import java.awt.Color;

public final class Utils {
   /** What the client marks things with: white, or the main colour of the Colors module. */
   public static Color getMainColor(int alpha, int unused) {
      Color color = Colors.active() ? Colors.main() : Color.WHITE;
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
   }
}
