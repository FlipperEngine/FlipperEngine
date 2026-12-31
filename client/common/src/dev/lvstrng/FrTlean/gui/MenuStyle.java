package dev.lvstrng.FrTlean.gui;

import java.awt.Color;

/** The colours and letters of the menu. */
final class MenuStyle {
   static final MenuStyle CHROME = new MenuStyle();
   final Color paper = new Color(0x050506);
   final Color ink = new Color(0xF6F6F7);
   final Color quiet = new Color(0xA2A3A8);
   final Color accent = Color.WHITE;
   final UiFont names = UiFont.HOST_BOLD;
   final UiFont display = UiFont.WIDE;
   final UiFont text = UiFont.HOST;

   private MenuStyle() {
   }
}
