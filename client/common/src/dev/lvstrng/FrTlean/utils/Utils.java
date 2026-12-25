package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import net.minecraft.class_1297;
import net.minecraft.class_640;

public final class Utils {
   public static Color getAccentBase(int n) {
      int i = 204;
      int j = 108;
      int k = 226;

      try {
         switch ((ClickGUI.AccentColor)ClickGUI.accentColor.getMode()) {
            case Pink:
               i = 255;
               j = 91;
               k = 207;
               break;
            case Red:
               i = 255;
               j = 84;
               k = 84;
               break;
            case Orange:
               i = 255;
               j = 152;
               k = 67;
               break;
            case Yellow:
               i = 255;
               j = 209;
               k = 92;
               break;
            case Green:
               i = 97;
               j = 255;
               k = 129;
               break;
            case Cyan:
               i = 76;
               j = 226;
               k = 255;
               break;
            case Blue:
               i = 91;
               j = 166;
               k = 255;
               break;
            case White:
               i = 255;
               j = 255;
               k = 255;
               break;
            default:
               i = ClickGUI.accentRed.getValueInt();
               j = ClickGUI.accentGreen.getValueInt();
               k = ClickGUI.accentBlue.getValueInt();
         }
      } catch (RuntimeException var5) {
         i = ClickGUI.accentRed.getValueInt();
         j = ClickGUI.accentGreen.getValueInt();
         k = ClickGUI.accentBlue.getValueInt();
      }

      return new Color(Math.min(i, 255), Math.min(j, 255), Math.min(k, 255), n);
   }

   public static Color getMainColor(int n, int n2) {
      if (isFantaWhite()) {
         return fantaWhite(n2, n);
      } else {
         Color color = getAccentBase(n);
         return ClickGUI.breathing.getValue() ? ColorUtils.getMainColor(color, n2, 20) : color;
      }
   }

   public static Color getCategoryColor(Category category, int n, int n2) {
      if (isFantaWhite()) {
         return fantaWhite(n2, n);
      } else {
         Color color = getAccentBase(n);
         return ClickGUI.breathing.getValue() ? ColorUtils.getMainColor(color, n2, 20) : color;
      }
   }

   public static boolean isFantaWhite() {
      try {
         return ClickGUI.theme.getMode() == ClickGUI.Theme.FantaWhite;
      } catch (RuntimeException var1) {
         return false;
      }
   }

   public static Color getTextColor(int n) {
      return isFantaWhite() ? new Color(0, 0, 0, n) : new Color(255, 255, 255, n);
   }

   private static Color fantaWhite(int n, int n2) {
      long i = System.currentTimeMillis() % 3000L;
      float f = (float)Math.sin(i / 3000.0 * Math.PI * 2.0 + n * 0.4);
      float f1 = (f * 0.5F + 0.5F) * 85.0F + 105.0F;
      int j = Math.max(0, Math.min(255, (int)f1));
      return new Color(j, j, j, n2);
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
