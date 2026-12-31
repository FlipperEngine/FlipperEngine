package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.awt.Color;

public final class Utils {
   /** What the client marks things with: white. */
   public static Color getMainColor(int alpha, int unused) {
      return new Color(255, 255, 255, alpha);
   }
}
