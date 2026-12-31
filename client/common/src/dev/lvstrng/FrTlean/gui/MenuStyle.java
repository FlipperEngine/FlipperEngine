package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.modules.client.Colors;
import java.awt.Color;

/** The colours and letters of the menu: chrome on black, or the four colours of the Colors module, which are mixed anew for every frame. */
final class MenuStyle {
   private static final MenuStyle MENU = new MenuStyle();
   private static final MenuStyle PUPIL = new MenuStyle();
   Color paper;
   Color ink;
   Color quiet;
   Color accent;
   /** Whether it wears the colours of the Colors module right now. */
   boolean themed;
   final UiFont names = UiFont.HOST_BOLD;
   final UiFont display = UiFont.WIDE;
   final UiFont text = UiFont.HOST;

   private MenuStyle() {
      this.plainly();
   }

   static MenuStyle current() {
      return Colors.active() ? MENU.dressed(new Color(Colors.colors.get(3))) : MENU.plainly();
   }

   /** Inside the pupil of the large eye it is black, so colours on a light background need a dark one there. */
   MenuStyle pupil() {
      return this.dark() ? this : PUPIL.dressed(new Color(0x050506));
   }

   boolean dark() {
      return bright(this.paper) < 0.45F;
   }

   private static float bright(Color color) {
      return (0.299F * color.getRed() + 0.587F * color.getGreen() + 0.114F * color.getBlue()) / 255.0F;
   }

   /** The colour of the iris, or null for the eye as it is painted. */
   Color iris() {
      return this.themed ? Colors.main() : null;
   }

   /** The colour of words that lie on the accent. */
   Color over() {
      return !this.themed ? this.paper : bright(this.accent) > 0.5F ? new Color(0x0B0B0D) : new Color(0xFAFAFC);
   }

   private MenuStyle dressed(Color back) {
      this.themed = true;
      this.accent = Colors.main();
      this.paper = back;
      Color plain = this.dark() ? Color.WHITE : new Color(0x101014);
      this.ink = ClickGui.mix(plain, this.accent, 0.05F);
      this.quiet = ClickGui.mix(this.paper, ClickGui.mix(plain, this.accent, 0.12F), 0.64F);
      return this;
   }

   private MenuStyle plainly() {
      this.themed = false;
      this.paper = new Color(0x050506);
      this.ink = new Color(0xF6F6F7);
      this.quiet = new Color(0xA2A3A8);
      this.accent = Color.WHITE;
      return this;
   }
}
