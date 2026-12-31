package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.SelfDestruct;
import dev.lvstrng.FrTlean.module.modules.misc.PanicKey;
import flipperv2.rt.Draw;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1043;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_4587;

/** What the owner has to say: a card at the top for a broadcast, and the whole screen for somebody who was blocked. */
public final class Notice {
   // Sizes for a window 720 high
   private static final float WIDEST = 460.0F;
   private static final float TOP = 26.0F;
   private static final float SHADOW = 16.0F;
   private static final double IN = 0.40;
   private static final double OUT = 0.28;
   private static String text;
   private static String from;
   /** Stays although the client is out of the game. */
   private static boolean stays;
   private static long since;
   private static double length;
   private static long blockedAt;
   private static long blockedFor;
   private static class_1043 card;
   private static float cardUnit;
   private static int cardWidth;
   private static int cardHeight;

   private Notice() {
   }

   /** On the game's thread, like everything here. */
   public static void show(String words) {
      begin(words, "Message from the owner", false);
      if (FrTlean.mc.field_1724 != null) {
         FrTlean.mc.field_1705.method_1743().method_1812(class_2561.method_43470("[FlipperEngine] " + words));
      }
   }

   /** Somebody wants to share a config, for the owner. */
   public static void asks(String words) {
      begin(words + ". Open Community in the menu to answer", "Community", false);
      if (FrTlean.mc.field_1724 != null) {
         FrTlean.mc.field_1705.method_1743().method_1812(class_2561.method_43470("[FlipperEngine] " + words + ". Open Community in the menu to answer"));
      }
   }

   public static void ended() {
      begin("Your time is over. Ask the owner for more.", "FlipperEngine is out of the game", true);
   }

   private static void begin(String words, String above, boolean keep) {
      clear();
      text = words;
      from = above;
      stays = keep;
      since = 0L;
      length = 6.0 + Math.min(8.0, words.length() * 0.06);
   }

   public static void blocked(long milliseconds) {
      clear();
      blockedAt = System.nanoTime();
      blockedFor = milliseconds;
   }

   private static void clear() {
      text = null;
      if (card != null) {
         card.close();
         card = null;
      }
   }

   /** Over everything else, for every drawn frame. */
   public static void over(class_332 context) {
      if (blockedAt != 0L) {
         cover(context);
      } else if (text != null) {
         if (!stays && (SelfDestruct.isOut() || PanicKey.hidden)) {
            clear();
         } else {
            card(context);
         }
      }
   }

   private static double easeOut(double t) {
      return 1.0 - Math.pow(1.0 - Math.max(0.0, Math.min(1.0, t)), 4.0);
   }

   private static void card(class_332 context) {
      long now = System.nanoTime();
      float unit = HudBox.windowHeight() / 720.0F;
      if (card == null || Math.abs(cardUnit - unit) > 0.001F) {
         make(unit);
      }

      if (since == 0L) {
         since = now;
      }

      double age = (now - since) / 1.0E9;
      if (age > length + OUT) {
         clear();
         return;
      }

      double in = easeOut(age / IN);
      double out = Math.max(0.0, (age - length) / OUT);
      float alpha = (float)(Math.min(1.0, age / 0.16) * (1.0 - out * out));
      float x = Math.round((HudBox.windowWidth() - cardWidth) / 2.0F);
      float y = TOP * unit - SHADOW * unit - (float)((1.0 - in) * 34.0 + out * out * 16.0) * unit;
      Draw.begin(context);
      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      pose.method_46416(0.0F, 0.0F, 5500.0F);
      float[] quad = {x, y + cardHeight, 0.0F, 1.0F, x + cardWidth, y + cardHeight, 1.0F, 1.0F, x + cardWidth, y, 1.0F, 0.0F, x, y, 0.0F, 0.0F};
      Draw.quads(context, pose.method_23760().method_23761(), card, quad, 1, Math.round(255.0F * alpha) << 24 | 0xFFFFFF);
      pose.method_22909();
      Draw.end(context);
   }

   /** The card as one picture, so that every language comes out with its letters joined and in the right direction. */
   private static void make(float unit) {
      if (card != null) {
         card.close();
      }

      FontRenderContext measure = new FontRenderContext(null, true, true);
      TextLayout small = new TextLayout(from, UiFont.HOST.base().deriveFont(12.0F * unit), measure);
      Font font = UiFont.HOST_BOLD.base().deriveFont(18.0F * unit);
      if (font.canDisplayUpTo(text) != -1) {
         font = new Font(Font.SANS_SERIF, Font.BOLD, 1).deriveFont(17.0F * unit);
      }

      AttributedString words = new AttributedString(text);
      words.addAttribute(TextAttribute.FONT, font);
      LineBreakMeasurer breaks = new LineBreakMeasurer(words.getIterator(), measure);
      List<TextLayout> lines = new ArrayList<>();
      float inner = small.getAdvance();

      while (breaks.getPosition() < text.length()) {
         TextLayout line = breaks.nextLayout((WIDEST - 44.0F) * unit);
         lines.add(line);
         inner = Math.max(inner, line.getAdvance());
      }

      float edge = 22.0F * unit;
      float step = 24.0F * unit;
      float shadow = SHADOW * unit;
      float width = inner + edge * 2.0F;
      float height = 45.0F * unit + step * lines.size();
      cardWidth = (int)Math.ceil(width + shadow * 2.0F);
      cardHeight = (int)Math.ceil(height + shadow * 2.0F);
      BufferedImage image = new BufferedImage(cardWidth, cardHeight, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = SoundCard.pen(image);
      float round = 28.0F * unit;

      for (int i = 8; i > 0; i--) {
         float grow = shadow * i / 8.0F;
         g.setColor(new Color(0, 0, 0, 9));
         g.fill(new RoundRectangle2D.Float(shadow - grow, shadow - grow * 0.8F, width + grow * 2.0F, height + grow * 1.8F, round + grow * 2.0F, round + grow * 2.0F));
      }

      RoundRectangle2D shape = new RoundRectangle2D.Float(shadow, shadow, width, height, round, round);
      g.setColor(new Color(10, 10, 12, 236));
      g.fill(shape);
      g.setColor(new Color(255, 255, 255, 46));
      g.setStroke(new BasicStroke(Math.max(1.0F, unit)));
      g.draw(shape);
      g.setColor(new Color(255, 255, 255, 165));
      small.draw(g, shadow + (width - small.getAdvance()) / 2.0F, shadow + 23.0F * unit);
      g.setColor(Color.WHITE);

      for (int i = 0; i < lines.size(); i++) {
         TextLayout line = lines.get(i);
         line.draw(g, shadow + (width - line.getAdvance()) / 2.0F, shadow + 47.0F * unit + step * i);
      }

      g.dispose();
      card = Draw.texture("notice", SoundCard.image(image, false), true);
      cardUnit = unit;
   }

   private static void cover(class_332 context) {
      double age = (System.nanoTime() - blockedAt) / 1.0E9;
      float width = HudBox.windowWidth();
      float height = HudBox.windowHeight();
      float dark = (float)easeOut(age / 0.5);
      float shown = (float)easeOut((age - 0.25) / 0.6);
      long left = Math.max(1L, (long)Math.ceil(blockedFor / 1000.0 - age));
      Draw.begin(context);
      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      pose.method_46416(0.0F, 0.0F, 5500.0F);
      HudBox.rect(context, 0.0F, 0.0F, width, height, Math.round(250.0F * dark) << 24);
      line(context, UiFont.HOST_BOLD, "Blocked by user", height * 0.485F + (1.0F - shown) * height * 0.02F, height * 0.085F, shown);
      line(context, UiFont.HOST, "The owner closed this account. The game closes in " + left, height * 0.555F, height * 0.027F, shown * 0.72F);
      pose.method_22909();
      Draw.end(context);
   }

   private static void line(class_332 context, UiFont font, String words, float y, float size, float alpha) {
      if (alpha > 0.02F) {
         font.draw(context, words, (HudBox.windowWidth() - font.width(words, size)) / 2.0F, y, size, Math.round(255.0F * alpha) << 24 | 0xFFFFFF);
      }
   }
}
