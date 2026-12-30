package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Theme;
import java.awt.Color;

public final class Utils {
   /** What the client marks things with: white, or the main colour of the Theme module. */
   public static Color getMainColor(int alpha, int unused) {
      Color color = Theme.active() ? Theme.main() : Color.WHITE;
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
   }
}
