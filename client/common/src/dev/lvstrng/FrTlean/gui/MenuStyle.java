package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.modules.client.MenuPreview;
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
   CHRISTMAS("chrome-", new Color(0x06141A), new Color(0xF3FAF8), new Color(0xA8C0BF), new Color(0xFFD893), UiFont.HOST_BOLD, UiFont.WIDE, UiFont.HOST);

   /** The set of pictures of this look's eye. */
   final String eye;
   final Color paper;
   final Color ink;
   final Color quiet;
   final Color accent;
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
      return this == CHROME_EYE || this == ANGRY_EYE || this == LATE_NIGHT || this == CHRISTMAS;
   }

   /** A picture with flowers falling through it takes the place of the eye. */
   boolean flowers() {
      return this == ANIME_FLOWERS || this == WHITE_LILY;
   }

   /** Only a picture behind the menu, with ordinary switches. */
   boolean plain() {
      return this == BEHIND_GLASS || this == LATE_NIGHT;
   }

   /** Whether a picture fills the room. */
   boolean picture() {
      return this.flowers() || this.plain() || this == CHRISTMAS;
   }

   /** Whether the eye itself is there, and nothing takes its place. */
   boolean watches() {
      return !this.picture() || this == CHRISTMAS;
   }

   /** Whether words need light behind them, because they lie on a picture with dark and bright places. */
   boolean busy() {
      return this == WHITE_LILY || this == CHRISTMAS || this.plain();
   }

   static MenuStyle current() {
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
         case Christmas -> CHRISTMAS;
      };
   }
}
