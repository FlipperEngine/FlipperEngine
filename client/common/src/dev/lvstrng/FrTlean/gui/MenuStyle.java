package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.modules.client.MenuPreview;
import dev.lvstrng.FrTlean.module.modules.client.Theme;
import java.awt.Color;

/** What sets the menu's looks apart: colours, letters and the picture behind it. */
enum MenuStyle {
   CHROME_EYE("chrome-", new Color(0x050506), new Color(0xF6F6F7), new Color(0xA2A3A8), new Color(0xFFFFFF), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST),
   WHITE_EYE("", new Color(0xFFFFFF), new Color(0x0A0A0A), new Color(0x606060), new Color(0x0A0A0A), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST),
   ANGRY_EYE("angry-", new Color(0x000000), new Color(0xF4F4F4), new Color(0x9A9A9A), new Color(0xFFFFFF), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST),
   ANIME_FLOWERS("", new Color(0xFFFCFD), new Color(0x4B1C36), new Color(0x8A5872), new Color(0xC93A74), UiFont.MARU, UiFont.MARU, UiFont.MARU),
   WHITE_LILY("", new Color(0xFFFFFF), new Color(0x101012), new Color(0x4A4B50), new Color(0x101012), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST),
   BEHIND_GLASS("", new Color(0xFFFFFF), new Color(0x0D0D0F), new Color(0x4C4C52), new Color(0x0D0D0F), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST),
   LATE_NIGHT("chrome-", new Color(0x090B13), new Color(0xF3F5FF), new Color(0xA9AFCB), new Color(0xD6DEFF), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST),
   /** The chrome look in the colours of the Theme module, which are mixed anew for every frame. */
   THEMED("chrome-", new Color(0x050506), new Color(0xF6F6F7), new Color(0xA2A3A8), new Color(0xFFFFFF), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST);

   /** The set of pictures of this look's eye. */
   final String eye;
   Color paper;
   Color ink;
   Color quiet;
   Color accent;
   final UiFont names;
   final UiFont display;
   final UiFont text;

   MenuStyle(String eye, Color paper, Color ink, Color quiet, Color accent, UiFont names, UiFont display, UiFont text) {
      this.eye = eye;
      this.paper = paper;
      this.ink = ink;
      this.quiet = quiet;
      this.accent = accent;
      this.names = names;
      this.display = display;
      this.text = text;
   }

   boolean dark() {
      return this == CHROME_EYE || this == ANGRY_EYE || this == LATE_NIGHT || this == THEMED && bright(this.paper) < 0.45F;
   }

   private static float bright(Color color) {
      return (0.299F * color.getRed() + 0.587F * color.getGreen() + 0.114F * color.getBlue()) / 255.0F;
   }

   /** The colour of the iris: that of the theme, or null for the eye as it is painted. */
   Color iris() {
      return this == THEMED ? this.accent : null;
   }

   /** The colour of words that lie on the accent. */
   Color over() {
      return this != THEMED ? this.paper : bright(this.accent) > 0.5F ? new Color(0x0B0B0D) : new Color(0xFAFAFC);
   }

   private MenuStyle dressed() {
      this.accent = Theme.main();
      this.paper = new Color(Theme.colors.get(3));
      Color plain = this.dark() ? Color.WHITE : new Color(0x101014);
      this.ink = ClickGui.mix(plain, this.accent, 0.05F);
      this.quiet = ClickGui.mix(this.paper, ClickGui.mix(plain, this.accent, 0.12F), 0.64F);
      return this;
   }

   /** A picture with flowers falling through it takes the place of the eye. */
   boolean flowers() {
      return this == ANIME_FLOWERS || this == WHITE_LILY;
   }

   /** Only a picture behind the menu, with ordinary switches. */
   boolean plain() {
      return this == BEHIND_GLASS || this == LATE_NIGHT;
   }

   /** Whether a picture takes the place of the eye. */
   boolean picture() {
      return this.flowers() || this.plain();
   }

   /** Whether words need light behind them, because they lie on a picture with dark and bright places. */
   boolean busy() {
      return this == WHITE_LILY || this.plain();
   }

   static MenuStyle current() {
      if (Theme.active()) {
         return THEMED.dressed();
      }

      if (!MenuPreview.active()) {
         return CHROME_EYE;
      }

      return of(MenuPreview.style.getMode());
   }

   static MenuStyle of(MenuPreview.Style style) {
      return switch (style) {
         case Angry_Eye -> ANGRY_EYE;
         case Anime_Flowers -> ANIME_FLOWERS;
         case White_Eye -> WHITE_EYE;
         case White_Lily -> WHITE_LILY;
         case Behind_Glass -> BEHIND_GLASS;
         case Late_Night -> LATE_NIGHT;
      };
   }
}
