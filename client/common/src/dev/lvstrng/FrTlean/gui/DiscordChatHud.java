package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_332;
import net.minecraft.class_408;

/** Messages under each other like in the chat of a stream: the name in its own color, then the words, the newest at the bottom. */
public final class DiscordChatHud {
   private static final float WIDTH = 300.0F;
   private static final float TALL = 250.0F;
   private static final float EDGE = 10.0F;
   private static final float SIZE = 15.0F;
   private static final float LINE = 19.0F;
   private static final float GAP = 5.0F;
   private static final int KEPT = 30;
   private static final int LINES = 6;
   private static final int LETTERS = 400;
   private static final int[] NAMES = {0xFF6B6B, 0xFFA24D, 0xFFD54D, 0x8CE36B, 0x4DD9A0, 0x4DD2E6, 0x6BA8FF, 0xA58BFF, 0xE57BFF, 0xFF7BB8};
   private final HudBox box = new HudBox(0.87F, 0.42F);
   private final List<Line> lines = new ArrayList<>();
   private final Line hint = new Line("Discord", "Your DMs show up here");
   private float unit;
   private long lastFrame;

   private static final class Line {
      private final String name;
      private final String words;
      private final long at = System.nanoTime();
      private class_1043 texture;
      private float unit;
      private int width;
      private int height;
      private float shown;

      Line(String name, String words) {
         this.name = name;
         this.words = words;
      }

      void close() {
         if (this.texture != null) {
            this.texture.close();
            this.texture = null;
         }
      }
   }

   public synchronized void add(String name, String words) {
      this.lines.add(new Line(name, words));
   }

   /** On the game's thread. */
   public synchronized void clear() {
      this.lines.forEach(Line::close);
      this.lines.clear();
      this.hint.close();
   }

   public void reset() {
      this.box.reset();
   }

   public void press(int button, int action) {
      if (button == 0) {
         if (action == 1 && FrTlean.mc.field_1755 instanceof class_408) {
            this.box.grab();
         } else {
            this.box.release();
         }
      }
   }

   public void edit(class_332 context) {
      Draw.begin(context);
      this.box.edit(context, this.box.isGrabbed());
      Draw.end(context);
   }

   /** @param stays seconds a message is shown for, 0 for as long as there is room
    *  @param problem why nothing can come, or null */
   public synchronized void draw(class_332 context, double stays, boolean ground, String problem) {
      boolean chat = FrTlean.mc.field_1755 instanceof class_408;
      if (FrTlean.mc.field_1755 != null && !chat) {
         return;
      }

      while (this.lines.size() > KEPT) {
         this.lines.remove(0).close();
      }

      long time = System.nanoTime();
      float delta = this.lastFrame == 0L ? 0.016F : Math.min(0.05F, (time - this.lastFrame) / 1.0E9F);
      this.lastFrame = time;
      float u = HudBox.windowHeight() / 810.0F * this.box.scale;
      this.box.place(WIDTH * u, TALL * u);
      // A new picture for every step of pulling it larger would be too many.
      if (this.unit == 0.0F || !this.box.isResizing()) {
         this.unit = u;
      }

      List<Line> all = this.lines;
      if (chat && (all.isEmpty() || problem != null)) {
         Line told = problem == null ? this.hint : new Line("Discord Chat", problem);
         if (problem != null && this.trouble != null && this.trouble.words.equals(problem)) {
            told = this.trouble;
         } else if (problem != null) {
            if (this.trouble != null) {
               this.trouble.close();
            }

            this.trouble = told;
         }

         told.shown = 1.0F;
         all = new ArrayList<>(all);
         all.add(told);
      }

      float x = this.box.left;
      float bottom = this.box.top + this.box.height - EDGE * u;
      float top = this.box.top + EDGE * u;
      float y = bottom;
      float strongest = 0.0F;
      List<Line> seen = new ArrayList<>();
      List<Float> places = new ArrayList<>();

      for (int i = all.size() - 1; i >= 0; i--) {
         Line line = all.get(i);
         double age = (time - line.at) / 1.0E9;
         boolean old = !chat && stays > 0.0 && age > stays;
         line.shown += ((old ? 0.0F : 1.0F) - line.shown) * (1.0F - (float)Math.exp(-(old ? 5.0F : 11.0F) * delta));
         if (old && line.shown < 0.02F) {
            break;
         }

         if (line.texture == null || line.unit != this.unit) {
            this.make(line);
         }

         float scale = u / line.unit;
         float tall = line.height * scale;
         // A new one pushes the others up.
         y -= tall * (old ? 1.0F : Math.min(1.0F, line.shown * 1.05F));
         if (y < top - 1.0F) {
            y += tall * (old ? 1.0F : Math.min(1.0F, line.shown * 1.05F));
            break;
         }

         seen.add(line);
         places.add(y);
         strongest = Math.max(strongest, line.shown);
         y -= GAP * u;
      }

      if (seen.isEmpty()) {
         return;
      }

      Draw.begin(context);
      float from = places.get(places.size() - 1) - EDGE * u;
      if (ground) {
         ClickGui.rect(context, new Color(10, 10, 12, Math.round(150.0F * strongest)), x, from, this.box.width, this.box.top + this.box.height - from, 10.0F * u);
      }

      for (int i = 0; i < seen.size(); i++) {
         Line line = seen.get(i);
         float scale = u / line.unit;
         int tint = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, line.shown))) << 24 | 0xFFFFFF;
         SoundCard.quad(context, line.texture, Math.round(x + EDGE * u), Math.round(places.get(i)), line.width * scale, line.height * scale, 0.0F, 1.0F, tint, tint);
      }

      Draw.end(context);
   }

   private Line trouble;

   // Pictures of words: only so Arabic, Japanese and the like come out right, joined and in their direction

   private void make(Line line) {
      line.close();
      line.unit = this.unit;
      BufferedImage image = picture(line.name, line.words, this.unit);
      line.width = image.getWidth();
      line.height = image.getHeight();
      class_1011 pixels = SoundCard.image(image, false);
      line.texture = Draw.texture("discord chat", pixels, true);
   }

   private static String known(String text, Font own, Font wide) {
      StringBuilder known = new StringBuilder();
      text.replaceAll("\\p{Cntrl}+", " ").codePoints().filter(c -> own.canDisplay(c) || wide.canDisplay(c) || Character.isWhitespace(c)).forEach(known::appendCodePoint);
      return known.toString().replaceAll("\\s+", " ").strip();
   }

   static BufferedImage picture(String name, String words, float unit) {
      float size = SIZE * unit;
      Font bold = UiFont.HOST_BOLD.base().deriveFont(size);
      Font plain = UiFont.HOST.base().deriveFont(size);
      // Whatever font the system has for the letters the menu's own lack
      Font wideBold = new Font(Font.SANS_SERIF, Font.BOLD, 1).deriveFont(size * 0.95F);
      Font wide = new Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont(size * 0.95F);
      String who = known(name, bold, wideBold);
      String says = known(words, plain, wide);
      who = who.isEmpty() ? "Someone" : who;
      if (says.isEmpty()) {
         says = words.isBlank() ? "sent something" : "sent an emoji";
      } else if (says.codePointCount(0, says.length()) > LETTERS) {
         says = says.substring(0, says.offsetByCodePoints(0, LETTERS)).strip() + "…";
      }

      String all = who + ": " + says;
      int start = who.length() + 2;
      AttributedString text = new AttributedString(all);
      int color = Colors.active() && name.equals("Discord") ? Colors.main().getRGB() & 0xFFFFFF : NAMES[Math.floorMod(who.hashCode(), NAMES.length)];
      fonts(text, all, 0, start, bold, wideBold);
      fonts(text, all, start, all.length(), plain, wide);
      text.addAttribute(TextAttribute.FOREGROUND, Color.WHITE);
      text.addAttribute(TextAttribute.FOREGROUND, new Color(color), 0, who.length());
      text.addAttribute(TextAttribute.RUN_DIRECTION, TextAttribute.RUN_DIRECTION_LTR);
      if (rightToLeft(says)) {
         text.addAttribute(TextAttribute.BIDI_EMBEDDING, 1, start, all.length());
      }

      FontRenderContext measure = new FontRenderContext(null, true, true);
      LineBreakMeasurer breaks = new LineBreakMeasurer(text.getIterator(), measure);
      float room = (WIDTH - EDGE * 2.0F) * unit - 2.0F;
      List<TextLayout> rows = new ArrayList<>();

      while (breaks.getPosition() < all.length() && rows.size() < LINES) {
         rows.add(breaks.nextLayout(room));
      }

      BufferedImage image = new BufferedImage(Math.round((WIDTH - EDGE * 2.0F) * unit), Math.max(1, Math.round(LINE * unit * rows.size())), BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = SoundCard.pen(image);

      for (int i = 0; i < rows.size(); i++) {
         rows.get(i).draw(g, 1.0F, LINE * unit * (i + 0.5F) + size * 0.35F);
      }

      g.dispose();
      return image;
   }

   private static void fonts(AttributedString text, String all, int from, int to, Font own, Font wide) {
      for (int i = from; i < to; ) {
         boolean mine = own.canDisplay(all.codePointAt(i));
         int end = i;

         while (end < to && own.canDisplay(all.codePointAt(end)) == mine) {
            end += Character.charCount(all.codePointAt(end));
         }

         text.addAttribute(TextAttribute.FONT, mine ? own : wide, i, end);
         i = end;
      }
   }

   private static boolean rightToLeft(String text) {
      for (int c : text.codePoints().toArray()) {
         byte way = Character.getDirectionality(c);
         if (way == Character.DIRECTIONALITY_RIGHT_TO_LEFT || way == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC) {
            return true;
         } else if (way == Character.DIRECTIONALITY_LEFT_TO_RIGHT) {
            return false;
         }
      }

      return false;
   }
}
