package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.gui.UiFont;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import net.minecraft.class_332;

public final class TextRenderer {
   private TextRenderer() {
   }

   /** Call between Draw.begin and Draw.end; coordinates are window pixels. */
   public static void drawCenteredString(CharSequence text, class_332 context, int x, int y, int color) {
      UiFont font = ClickGUI.customFont.getValue() ? UiFont.HOST_BOLD : UiFont.MEDIUM;
      font.draw(context, text, x - font.width(text, 25.0F) / 2.0F, y, 25.0F, color);
   }
}
