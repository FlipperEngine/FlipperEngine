package dev.lvstrng.FrTlean.utils;

import java.awt.Color;

public final class ColorUtils {
   public static Color getMainColor(Color var0, int var1, int var2) {
      float f = Math.abs(((float)(System.currentTimeMillis() % 2000L) / 1000.0F + (float)var1 / var2 * 2.0F) % 2.0F - 1.0F);
      float[] afloat = Color.RGBtoHSB(var0.getRed(), var0.getGreen(), var0.getBlue(), null);
      float f1 = Math.max(0.1F, Math.min(1.0F, afloat[2] + (f - 0.5F) * 0.7F));
      int i = Color.HSBtoRGB(afloat[0], afloat[1], f1);
      return new Color(i >> 16 & 0xFF, i >> 8 & 0xFF, i & 0xFF, var0.getAlpha());
   }

   public static Color smoothColorTransition(float var0, Color var1, Color var2) {
      return new Color(
         (int)MathUtils.goodLerp(var0, var2.getRed(), var1.getRed()),
         (int)MathUtils.goodLerp(var0, var2.getGreen(), var1.getGreen()),
         (int)MathUtils.goodLerp(var0, var2.getBlue(), var1.getBlue())
      );
   }

   public static Color smoothAlphaTransition(float var0, int var1, Color var2) {
      return new Color(var2.getRed(), var2.getGreen(), var2.getBlue(), (int)MathUtils.goodLerp(var0, var2.getAlpha(), var1));
   }
}
