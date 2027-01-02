package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.media.Cover;
import dev.lvstrng.FrTlean.media.Media;
import dev.lvstrng.FrTlean.media.Track;
import dev.lvstrng.FrTlean.module.modules.vfx.SoundHud;
import flipperv2.rt.Draw;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_332;
import net.minecraft.class_408;
import net.minecraft.class_433;
import net.minecraft.class_4587;

/** What plays on this computer: its picture, its name, how far it is, and the buttons for it. */
public final class SoundCard {
   // Sizes for a window 720 high
   private static final float HEIGHT = 100.0F;
   private static final float EDGE = 10.0F;
   private static final float ART = HEIGHT - EDGE * 2.0F;
   private static final float WORDS = 214.0F;
   private static final float ROUND = 13.0F;
   private static final float SHADOW = 14.0F;
   private static final float TITLE = 15.0F;
   private static final float ARTIST = 12.0F;
   private static final int CELLS = 7;
   private static final Track NOTHING = new Track("", "", "Nothing is playing", "Play a song or a video", false, 0L, 0L, 0L, null, null, false, false);

   private enum Part {
      NONE,
      CARD,
      PREVIOUS,
      TOGGLE,
      NEXT,
      BAR
   }

   /** Words as a picture: any language, with the letters joined the way they should be. */
   private record Words(BufferedImage image, float width, boolean rightToLeft) {
   }

   /** Everything about one song that does not change from frame to frame, drawn once at the size it is shown at. */
   private static final class Face {
      String key;
      String song;
      float unit;
      float width;
      Color accent;
      Color dark;
      BufferedImage[] images;
      class_1011[] ready;
      float titleWidth;
      float artistWidth;
      boolean titleRight;
      boolean artistRight;
      class_1043 card;
      class_1043 title;
      class_1043 artist;
      class_1043 marks;
      long since;

      void close() {
         for (class_1043 texture : new class_1043[]{this.card, this.title, this.artist, this.marks}) {
            if (texture != null) {
               texture.close();
            }
         }
      }
   }

   private final HudBox box = new HudBox(0.858F, 0.845F);
   private final List<Face> gone = new ArrayList<>();
   private Face face;
   private Face before;
   private CompletableFuture<Face> coming;
   private String comingKey = "";
   private String pictureKey;
   private BufferedImage picture;
   private Track shown = NOTHING;
   private Track live = NOTHING;
   /** Only on the menu's stage */
   private Track sample;
   private float alpha;
   private long lastFrame;
   private Part pressed = Part.NONE;
   private long pressedAt;
   private float dragged = -1.0F;
   private final float[] warm = new float[Part.values().length];

   public void reset() {
      this.box.reset();
   }

   /** Lets go of the pictures; they are made again when needed. */
   public void clear() {
      FrTlean.mc.execute(() -> {
         for (Face old : new Face[]{this.face, this.before}) {
            if (old != null) {
               this.gone.add(old);
            }
         }

         this.gone.forEach(Face::close);
         this.gone.clear();
         this.face = this.before = null;
         this.coming = null;
         this.comingKey = "";
         this.alpha = 0.0F;
         this.picture = null;
         this.pictureKey = null;
      });
   }

   private static boolean usable() {
      return FrTlean.mc.field_1755 instanceof class_408 || FrTlean.mc.field_1755 instanceof class_433;
   }

   private static boolean placing() {
      return FrTlean.mc.field_1755 instanceof class_408;
   }

   // Drawing ------------------------------------------------------------------------------------------------------------------------------------

   public void draw(class_332 context) {
      this.gone.forEach(Face::close);
      this.gone.clear();
      long time = System.nanoTime();
      float delta = this.lastFrame == 0L ? 0.016F : Math.min(0.05F, (time - this.lastFrame) / 1.0E9F);
      this.lastFrame = time;
      Track track = Media.now();
      boolean wanted = track != null && (track.playing() || !SoundHud.hides.getValue() || usable()) || placing();
      if (track != null) {
         this.shown = track;
      } else if (placing()) {
         this.shown = NOTHING;
      }

      this.alpha += ((wanted ? 1.0F : 0.0F) - this.alpha) * (1.0F - (float)Math.exp(-14.0F * delta));
      if (!wanted && this.alpha < 0.02F) {
         this.alpha = 0.0F;
         return;
      }

      float unit = HudBox.windowHeight() / 720.0F * this.box.scale;
      this.prepare(this.shown, unit, time);
      if (this.face == null) {
         return;
      }

      if (this.face.song.equals(this.shown.key())) {
         this.live = this.shown;
      }

      Face now = this.face;
      float grown = unit / now.unit;
      this.box.place(now.width * unit, HEIGHT * unit);
      if (FrTlean.mc.field_1755 instanceof class_433 && this.coversMenu()) {
         this.box.placeHome();
      }

      Draw.begin(context);
      boolean menu = FrTlean.mc.field_1755 instanceof class_433;
      if (menu) {
         Draw.above(true);
      }

      this.paint(context, now, Math.round(this.box.left), Math.round(this.box.top), grown, delta, time);
      if (menu) {
         Draw.above(false);
      }

      Draw.end(context);
   }

   /** On the menu's stage: what plays right now, or a song of its own. The place is in units that have so many pixels. Call between Draw.begin and Draw.end. */
   public void stage(class_332 context, float x, float y, float width, float height, float scale, float delta, float shown) {
      this.gone.forEach(Face::close);
      this.gone.clear();
      long time = System.nanoTime();
      Track track = Media.now();
      if (track == null) {
         if (this.sample == null || this.sample.now() >= this.sample.length()) {
            this.sample = sample();
         }

         track = this.sample;
      }

      float unit = width * scale / (EDGE + ART * 1.34F + 12.0F + WORDS + EDGE + 4.0F + SHADOW * 2.0F);
      this.shown = track;
      this.alpha = shown;
      this.prepare(track, unit, time);
      if (this.face == null) {
         return;
      }

      if (this.face.song.equals(track.key())) {
         this.live = track;
      }

      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      pose.method_46416(x + (width - this.face.width * unit / scale) / 2.0F, y + (height - HEIGHT * unit / scale) / 2.0F, 0.0F);
      pose.method_22905(1.0F / scale, 1.0F / scale, 1.0F);
      this.paint(context, this.face, 0.0F, 0.0F, unit / this.face.unit, delta, time);
      pose.method_22909();
   }

   private static Track sample() {
      byte[] picture = null;

      try (InputStream in = SoundCard.class.getResourceAsStream("/assets/flipperv2/textures/rooms/late-night-thumb.jpg")) {
         picture = in.readAllBytes();
      } catch (IOException e) {
         // Then it has none, like a song without a cover
      }

      return new Track("", "", "Late Night", "Your music shows up here", true, 71_000L, System.nanoTime(), 214_000L, null, picture, true, true);
   }

   private void paint(class_332 context, Face now, float x, float y, float grown, float delta, long time) {
      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      pose.method_46416(x, y, 0.0F);
      pose.method_22905(grown, grown, 1.0F);
      float fresh = this.before == null ? 1.0F : Math.min(1.0F, (time - now.since) / 2.6E8F);
      float eased = 1.0F - (1.0F - fresh) * (1.0F - fresh) * (1.0F - fresh);
      if (fresh >= 1.0F && this.before != null) {
         this.gone.add(this.before);
         this.before = null;
      }

      if (this.before != null && Math.abs(this.before.width - now.width) < 0.5F) {
         float same = now.unit / this.before.unit;
         pose.method_22903();
         pose.method_22905(same, same, 1.0F);
         ground(context, this.before, this.alpha);
         pose.method_22909();
      }

      ground(context, now, this.alpha * (this.before == null ? 1.0F : eased));
      float u = now.unit;
      float left = (now.width - EDGE - 4.0F - WORDS) * u;
      float slide = (1.0F - eased) * 7.0F * u;
      words(context, now.title, now.titleWidth, now.titleRight, left, 11.0F * u, WORDS * u, u, slide, this.alpha * eased, 0xFFFFFF, time - now.since);
      words(context, now.artist, now.artistWidth, now.artistRight, left, 31.0F * u, WORDS * u, u, slide, this.alpha * eased * 0.72F, 0xFFFFFF, time - now.since);
      if (this.live != NOTHING) {
         this.controls(context, now, left, u, delta, time);
      }

      pose.method_22909();
   }

   public void edit(class_332 context) {
      if (this.face != null) {
         Draw.begin(context);
         this.box.edit(context, this.over() != Part.CARD && this.over() != Part.NONE);
         Draw.end(context);
      }
   }

   /** Whether the card would lie on the buttons of the pause menu. */
   private boolean coversMenu() {
      float gui = (float)FrTlean.mc.method_22683().method_4495();
      float middle = HudBox.windowWidth() / 2.0F;
      float top = HudBox.windowHeight() / 4.0F;
      return this.box.left < middle + 110.0F * gui && this.box.left + this.box.width > middle - 110.0F * gui && this.box.top < top + 150.0F * gui && this.box.top + this.box.height > top;
   }

   /** Asks for new pictures when the song or the size changes, and takes them when they are ready. */
   private void prepare(Track track, float unit, long time) {
      boolean colors = SoundHud.colors.getValue();
      String key = track.key() + "\n" + colors;
      if (this.coming != null && this.coming.isDone()) {
         Face ready = this.coming.isCompletedExceptionally() ? null : this.coming.join();
         this.coming = null;
         if (ready != null) {
            ready.card = Draw.texture("sound card", ready.ready[0], true);
            ready.title = Draw.texture("sound title", ready.ready[1], true);
            ready.artist = Draw.texture("sound artist", ready.ready[2], true);
            ready.marks = Draw.texture("sound marks", ready.ready[3], true);
            ready.ready = null;
            boolean other = this.face != null && !this.face.key.equals(ready.key);
            ready.since = other || this.face == null ? time : this.face.since;
            if (this.before != null) {
               this.gone.add(this.before);
               this.before = null;
            }

            if (other) {
               this.before = this.face;
            } else if (this.face != null) {
               this.gone.add(this.face);
            }

            this.face = ready;
         }
      }

      boolean fits = this.face != null && this.face.key.equals(key) && (Math.abs(this.face.unit - unit) < 0.001F || this.box.isResizing());
      String asked = key + "\n" + unit;
      if (!fits && this.coming == null && !(asked.equals(this.comingKey) && this.face == null)) {
         this.comingKey = asked;
         this.coming = CompletableFuture.supplyAsync(() -> this.make(track, key, unit, colors));
      }
   }

   private static void ground(class_332 context, Face face, float alpha) {
      float m = SHADOW * face.unit;
      quad(context, face.card, -m, -m, face.width * face.unit + m * 2.0F, HEIGHT * face.unit + m * 2.0F, 0.0F, 1.0F, tint(0xFFFFFF, alpha), tint(0xFFFFFF, alpha));
   }

   private static int tint(int rgb, float alpha) {
      return Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))) << 24 | rgb & 0xFFFFFF;
   }

   /** A part of a picture, from u to u2, that may fade to one side. */
   private static void quad(class_332 context, class_1043 texture, float x, float y, float width, float height, float u, float u2, int left, int right) {
      float[] places = {x, y + height, u, 1.0F, x + width, y + height, u2, 1.0F, x + width, y, u2, 0.0F, x, y, u, 0.0F};
      if (left == right) {
         Draw.quads(context, Draw.pose(context).method_23760().method_23761(), texture, places, 1, left);
      } else {
         Draw.corners(context, Draw.pose(context).method_23760().method_23761(), texture, places, new int[]{left, right, right, left}, 4, false);
      }
   }

   /** One line. If it is too long it wanders to its end and back, and fades where it is cut. */
   private static void words(class_332 context, class_1043 texture, float width, boolean rightToLeft, float x, float y, float room, float unit, float slide, float alpha, int rgb, long age) {
      float height = Math.round(20.0F * unit);
      float extra = width - room;
      if (extra <= 0.5F) {
         float at = rightToLeft ? x + room - width : x + slide;
         quad(context, texture, Math.round(at), Math.round(y), width, height, 0.0F, 1.0F, tint(rgb, alpha), tint(rgb, alpha));
         return;
      }

      double travel = extra / (26.0 * unit);
      double round = (age / 1.0E9) % (travel * 2.0 + 5.0);
      double part = round < 2.5 ? 0.0 : round < 2.5 + travel ? (round - 2.5) / travel : round < 5.0 + travel ? 1.0 : 1.0 - (round - 5.0 - travel) / travel;
      float from = extra * (float)(rightToLeft ? 1.0 - part : part);
      float soft = 14.0F * unit;
      float fadeLeft = Math.min(1.0F, from / soft);
      float fadeRight = Math.min(1.0F, (extra - from) / soft);
      int full = tint(rgb, alpha);
      y = Math.round(y);
      quad(context, texture, x, y, soft, height, from / width, (from + soft) / width, tint(rgb, alpha * (1.0F - fadeLeft)), full);
      quad(context, texture, x + soft, y, room - soft * 2.0F, height, (from + soft) / width, (from + room - soft) / width, full, full);
      quad(context, texture, x + room - soft, y, soft, height, (from + room - soft) / width, (from + room) / width, full, tint(rgb, alpha * (1.0F - fadeRight)));
   }

   private void controls(class_332 context, Face face, float left, float u, float delta, long time) {
      Part over = usable() ? this.over() : Part.NONE;

      for (Part part : Part.values()) {
         float goal = part == over || part == Part.BAR && this.dragged >= 0.0F ? 1.0F : 0.0F;
         this.warm[part.ordinal()] += (goal - this.warm[part.ordinal()]) * (1.0F - (float)Math.exp(-22.0F * delta));
      }

      boolean timed = this.live.length() > 0L;
      float middle = left + WORDS * u / 2.0F;
      float y = this.row() * u;
      int accent = face.accent.getRGB();
      this.mark(context, face, Part.PREVIOUS, 0, middle - 44.0F * u, y, 21.0F * u, 0xFFFFFF, 0.80F, time);
      this.mark(context, face, Part.NEXT, 3, middle + 44.0F * u, y, 21.0F * u, 0xFFFFFF, this.live.skips() ? 0.80F : 0.28F, time);
      this.mark(context, face, Part.TOGGLE, 4, middle, y, 29.0F * u, accent, 0.94F, time);
      this.mark(context, face, Part.TOGGLE, this.live.playing() ? 2 : 1, middle, y, 19.0F * u, face.dark.getRGB(), 1.0F, time);
      if (!timed) {
         return;
      }

      float share = this.dragged >= 0.0F ? this.dragged : this.live.now() / (float)this.live.length();
      float size = 12.0F * u;
      String at = clock(this.dragged >= 0.0F ? (long)(this.dragged * this.live.length()) : this.live.now());
      String end = clock(this.live.length());
      float line = 85.0F * u;
      int grey = tint(0xFFFFFF, this.alpha * 0.66F);
      UiFont.HOST.draw(context, at, left, line, size, grey);
      UiFont.HOST.draw(context, end, left + WORDS * u - UiFont.HOST.width(end, size), line, size, grey);
      float x = left + this.barInset() * u;
      float width = (WORDS - this.barInset() * 2.0F) * u;
      float thick = (3.4F + 1.6F * this.warm[Part.BAR.ordinal()]) * u;
      pill(context, face, x, line, width, thick, tint(0xFFFFFF, this.alpha * 0.22F));
      pill(context, face, x, line, Math.max(thick, width * share), thick, tint(accent, this.alpha));
      float knob = 11.0F * u * this.warm[Part.BAR.ordinal()];
      if (knob > 1.0F) {
         cell(context, face, 5, x + width * share - knob / 2.0F, line - knob / 2.0F, knob, knob, 0.0F, 1.0F, tint(0xFFFFFF, this.alpha));
      }
   }

   private float row() {
      return this.live.length() > 0L ? 64.0F : 71.0F;
   }

   private float barInset() {
      return this.live.length() >= 3_600_000L ? 48.0F : 35.0F;
   }

   private static String clock(long milliseconds) {
      long s = milliseconds / 1000L;
      return s >= 3600L ? String.format("%d:%02d:%02d", s / 3600L, s / 60L % 60L, s % 60L) : String.format("%d:%02d", s / 60L, s % 60L);
   }

   /** A button; it gives way a little under the mouse. */
   private void mark(class_332 context, Face face, Part part, int cell, float x, float y, float size, int rgb, float strength, long time) {
      float since = (time - this.pressedAt) / 1.0E9F;
      float push = part == this.pressed ? 1.0F : 0.0F;
      if (part != this.pressed && part == this.last && since < 0.16F) {
         push = 1.0F - since / 0.16F;
      }

      float warmth = this.warm[part.ordinal()];
      size *= 1.0F - 0.08F * push + 0.05F * warmth;
      cell(context, face, cell, x - size / 2.0F, y - size / 2.0F, size, size, 0.0F, 1.0F, tint(rgb, this.alpha * (strength + (1.0F - strength) * warmth * (strength > 0.5F ? 1.0F : 0.0F))));
   }

   private Part last = Part.NONE;

   private static void cell(class_332 context, Face face, int cell, float x, float y, float width, float height, float from, float to, int color) {
      quad(context, face.marks, x, y, width, height, (cell + from) / CELLS, (cell + to) / CELLS, color, color);
   }

   private static void pill(class_332 context, Face face, float x, float y, float width, float thick, int color) {
      float r = thick / 2.0F;
      cell(context, face, 5, x, y - r, r, thick, 0.0F, 0.5F, color);
      cell(context, face, 5, x + width - r, y - r, r, thick, 0.5F, 1.0F, color);
      if (width > thick) {
         cell(context, face, 5, x + r, y - r, width - thick, thick, 0.499F, 0.501F, color);
      }
   }

   // The mouse ----------------------------------------------------------------------------------------------------------------------------------

   private Part over() {
      if (this.face == null || this.alpha < 0.5F) {
         return Part.NONE;
      }

      float u = this.box.width / this.face.width;
      double x = (HudBox.mouseX() - this.box.left) / u;
      double y = (HudBox.mouseY() - this.box.top) / u;
      if (x < 0.0 || y < 0.0 || x >= this.face.width || y >= HEIGHT) {
         return Part.NONE;
      }

      if (this.live == NOTHING) {
         return Part.CARD;
      }

      float left = this.face.width - EDGE - 4.0F - WORDS;
      double fromMiddle = x - left - WORDS / 2.0F;
      if (Math.abs(y - this.row()) < 15.0) {
         if (Math.abs(fromMiddle) < 18.0) {
            return Part.TOGGLE;
         } else if (Math.abs(fromMiddle) < 62.0) {
            return fromMiddle < 0.0 ? Part.PREVIOUS : Part.NEXT;
         }
      }

      return this.live.seeks() && this.live.length() > 0L && Math.abs(y - 85.0) < 6.0 && x > left + this.barInset() - 4.0F && x < left + WORDS - this.barInset() + 4.0F ? Part.BAR : Part.CARD;
   }

   private float along() {
      float u = this.box.width / this.face.width;
      float left = this.face.width - EDGE - 4.0F - WORDS + this.barInset();
      return (float)Math.max(0.0, Math.min(1.0, ((HudBox.mouseX() - this.box.left) / u - left) / (WORDS - this.barInset() * 2.0F)));
   }

   /** Whether the click was meant for the card; the game must not hear of it then. */
   public boolean click(int button, boolean down) {
      if (button != 0) {
         return false;
      }

      if (!down) {
         boolean mine = this.pressed != Part.NONE;
         if (this.pressed == Part.BAR && this.dragged >= 0.0F) {
            Media.order(Media.Order.SEEK, (long)(this.dragged * this.live.length()));
         }

         this.dragged = -1.0F;
         this.last = this.pressed;
         this.pressedAt = System.nanoTime();
         this.pressed = Part.NONE;
         this.box.release();
         return mine;
      }

      if (!usable()) {
         return false;
      }

      Part part = this.over();
      switch (part) {
         case PREVIOUS -> Media.order(Media.Order.PREVIOUS, 0L);
         case NEXT -> Media.order(Media.Order.NEXT, 0L);
         case TOGGLE -> Media.order(Media.Order.TOGGLE, 0L);
         case BAR -> this.dragged = this.along();
         default -> {
            if (!placing() || !this.box.grab()) {
               return part == Part.CARD;
            }

            part = Part.CARD;
         }
      }

      this.pressed = part;
      return true;
   }

   public void follow() {
      if (this.dragged >= 0.0F) {
         if (usable() && this.face != null) {
            this.dragged = this.along();
         } else {
            this.dragged = -1.0F;
            this.pressed = Part.NONE;
         }
      }

      if (!placing()) {
         this.box.release();
      }
   }

   // Making the pictures, away from the game's own thread -----------------------------------------------------------------------------------------

   private synchronized Face make(Track track, String key, float unit, boolean colors) {
      if (!track.key().equals(this.pictureKey)) {
         this.picture = track == NOTHING ? null : Cover.load(track);
         this.pictureKey = track.key();
      }

      BufferedImage art = this.picture;
      Face face = new Face();
      face.key = key;
      face.song = track.key();
      face.unit = unit;
      float wide = art == null ? 1.0F : Math.max(1.0F, Math.min(1.34F, (float)art.getWidth() / art.getHeight()));
      face.width = Math.round((EDGE + ART * wide + 12.0F + WORDS + EDGE + 4.0F) * unit) / unit;
      face.accent = art == null || !colors ? new Color(0xF4F4F6) : Cover.accent(art);
      float[] hsb = Color.RGBtoHSB(face.accent.getRed(), face.accent.getGreen(), face.accent.getBlue(), null);
      face.dark = Color.getHSBColor(hsb[0], Math.min(0.6F, hsb[1] * 1.4F), 0.13F);
      Words title = words(track.title(), true, TITLE * unit, unit);
      Words artist = words(track.artist(), false, ARTIST * unit, unit);
      face.titleWidth = title.width();
      face.titleRight = title.rightToLeft();
      face.artistWidth = artist.width();
      face.artistRight = title.rightToLeft();
      face.ready = new class_1011[]{image(card(art, face, colors, wide), false), image(title.image(), true), image(artist.image(), true), image(marks(unit), true)};
      return face;
   }

   static Graphics2D pen(BufferedImage image) {
      Graphics2D g = image.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      return g;
   }

   private static BufferedImage card(BufferedImage art, Face face, boolean colors, float wide) {
      float u = face.unit;
      int width = Math.round((face.width + SHADOW * 2.0F) * u);
      int height = Math.round((HEIGHT + SHADOW * 2.0F) * u);
      float m = SHADOW * u;
      BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = pen(out);
      int soft = Math.max(4, Math.round(m));

      for (int i = 0; i < soft; i++) {
         float t = (float)i / soft;
         float spread = m * (1.0F - t) * 0.92F;
         g.setComposite(AlphaComposite.Src);
         g.setColor(new Color(0.0F, 0.0F, 0.0F, 0.34F * t * t));
         g.fill(new RoundRectangle2D.Float(m - spread, m - spread + 2.0F * u, width - 2.0F * (m - spread), height - 2.0F * (m - spread), (ROUND * u + spread) * 2.0F, (ROUND * u + spread) * 2.0F));
      }

      int w = Math.round(face.width * u);
      int h = Math.round(HEIGHT * u);
      BufferedImage back;
      if (art != null && colors) {
         back = Cover.ground(art, face.accent, w, h);
      } else {
         back = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
         Graphics2D b = back.createGraphics();
         b.setPaint(new java.awt.GradientPaint(0.0F, 0.0F, new Color(0x232327), w, h, new Color(0x121214)));
         b.fillRect(0, 0, w, h);
         b.dispose();
      }

      RoundRectangle2D shape = new RoundRectangle2D.Float(m, m, w, h, ROUND * u * 2.0F, ROUND * u * 2.0F);
      stamp(g, back, shape, m, m);
      g.setComposite(AlphaComposite.SrcOver);
      g.setStroke(new BasicStroke(Math.max(1.0F, u)));
      g.setColor(new Color(1.0F, 1.0F, 1.0F, 0.11F));
      float half = Math.max(1.0F, u) / 2.0F;
      g.draw(new RoundRectangle2D.Float(m + half, m + half, w - half * 2.0F, h - half * 2.0F, (ROUND * u - half) * 2.0F, (ROUND * u - half) * 2.0F));
      float x = m + EDGE * u;
      float aw = ART * wide * u;
      float ah = ART * u;
      RoundRectangle2D frame = new RoundRectangle2D.Float(x, x, aw, ah, 15.0F * u, 15.0F * u);
      if (art != null) {
         stamp(g, Cover.fit(art, Math.round(aw), Math.round(ah)), frame, x, x);
      } else {
         g.setColor(new Color(1.0F, 1.0F, 1.0F, 0.08F));
         g.fill(frame);
         g.setColor(new Color(1.0F, 1.0F, 1.0F, 0.80F));
         note(g, x + aw / 2.0F, x + ah / 2.0F, ah * 0.46F);
      }

      g.setColor(new Color(1.0F, 1.0F, 1.0F, 0.10F));
      g.draw(frame);
      g.dispose();
      return out;
   }

   private static void stamp(Graphics2D g, BufferedImage image, RoundRectangle2D shape, float x, float y) {
      g.setComposite(AlphaComposite.SrcOver);
      g.setPaint(new java.awt.TexturePaint(image, new java.awt.geom.Rectangle2D.Float(x, y, image.getWidth(), image.getHeight())));
      g.fill(shape);
   }

   /** Two notes under one beam. */
   private static void note(Graphics2D g, float x, float y, float size) {
      Path2D beam = new Path2D.Float();
      float l = x - size * 0.24F;
      float r = x + size * 0.40F;
      beam.moveTo(l, y - size * 0.36F);
      beam.lineTo(r, y - size * 0.50F);
      beam.lineTo(r, y - size * 0.28F);
      beam.lineTo(l, y - size * 0.14F);
      beam.closePath();
      Area all = new Area(beam);
      float stem = size * 0.085F;
      all.add(new Area(new java.awt.geom.Rectangle2D.Float(l, y - size * 0.30F, stem, size * 0.62F)));
      all.add(new Area(new java.awt.geom.Rectangle2D.Float(r - stem, y - size * 0.42F, stem, size * 0.60F)));
      all.add(new Area(new Ellipse2D.Float(l + stem - size * 0.32F, y + size * 0.19F, size * 0.32F, size * 0.26F)));
      all.add(new Area(new Ellipse2D.Float(r - size * 0.32F, y + size * 0.05F, size * 0.32F, size * 0.26F)));
      g.fill(all);
   }

   /** Previous, play, pause, next, the round ground of the middle button, a disc for the bar, and room, since pictures go on at their other end. */
   private static BufferedImage marks(float unit) {
      int s = Math.max(24, Math.round(34.0F * unit));
      BufferedImage out = new BufferedImage(s * CELLS, s, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = pen(out);
      g.setColor(Color.WHITE);
      float line = s * 0.09F;
      g.setStroke(new BasicStroke(line, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

      for (int side = 0; side < 2; side++) {
         float x = side == 0 ? 0.0F : s * 3.0F;
         float d = side == 0 ? 1.0F : -1.0F;
         float c = x + s / 2.0F;
         Path2D p = new Path2D.Float();
         p.moveTo(c + d * s * 0.24F, s * 0.27F);
         p.lineTo(c - d * s * 0.12F, s * 0.50F);
         p.lineTo(c + d * s * 0.24F, s * 0.73F);
         p.closePath();
         g.fill(p);
         g.draw(p);
         g.draw(new java.awt.geom.Line2D.Float(c - d * s * 0.25F, s * 0.27F, c - d * s * 0.25F, s * 0.73F));
      }

      Path2D play = new Path2D.Float();
      play.moveTo(s * 1.37F, s * 0.24F);
      play.lineTo(s * 1.76F, s * 0.50F);
      play.lineTo(s * 1.37F, s * 0.76F);
      play.closePath();
      g.fill(play);
      g.draw(play);
      g.fill(new RoundRectangle2D.Float(s * 2.26F, s * 0.21F, s * 0.17F, s * 0.58F, s * 0.09F, s * 0.09F));
      g.fill(new RoundRectangle2D.Float(s * 2.57F, s * 0.21F, s * 0.17F, s * 0.58F, s * 0.09F, s * 0.09F));
      g.fill(new Ellipse2D.Float(s * 4.0F + 1.0F, 1.0F, s - 2.0F, s - 2.0F));
      g.fill(new Ellipse2D.Float(s * 5.0F + 0.5F, 0.5F, s - 1.0F, s - 1.0F));
      g.dispose();
      return out;
   }

   private static Words words(String text, boolean bold, float size, float unit) {
      FontRenderContext measure = new FontRenderContext(null, true, true);
      Font font = (bold ? UiFont.HOST_BOLD : UiFont.HOST).base().deriveFont(size);
      text = text.replaceAll("\\p{Cntrl}+", " ").strip();
      if (text.length() > 160) {
         text = text.substring(0, 160).strip() + "…";
      }

      if (font.canDisplayUpTo(text) != -1) {
         // Arabic, Japanese and so on: whatever font the system has for it
         font = new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, 1).deriveFont(size * 0.95F);
         StringBuilder known = new StringBuilder();
         Font wide = font;
         text.codePoints().filter(c -> wide.canDisplay(c) || Character.isWhitespace(c)).forEach(known::appendCodePoint);
         text = known.toString().strip();
      }

      int height = Math.round(20.0F * unit);
      if (text.isEmpty()) {
         return new Words(new BufferedImage(1, height, BufferedImage.TYPE_INT_ARGB), 1.0F, false);
      }

      TextLayout layout = new TextLayout(text, font, measure);
      int width = (int)Math.ceil(layout.getAdvance()) + 2;
      BufferedImage image = new BufferedImage(Math.min(8192, width), height, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = pen(image);
      g.setColor(Color.WHITE);
      layout.draw(g, 1.0F, height * 0.5F + size * 0.35F);
      g.dispose();
      return new Words(image, image.getWidth(), !layout.isLeftToRight());
   }

   /** @param light whether the picture is only a shape: then even its empty places are white, or they would darken its edges */
   public static class_1011 image(BufferedImage source, boolean light) {
      int width = source.getWidth();
      int height = source.getHeight();
      int[] argb = source.getRGB(0, 0, width, height, null, 0, width);
      class_1011 result = new class_1011(width, height, false);

      for (int i = 0; i < argb.length; i++) {
         int c = light ? argb[i] | 0xFFFFFF : argb[i];
         result.method_4305(i % width, i / width, c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16);
      }

      return result;
   }
}
