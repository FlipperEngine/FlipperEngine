package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.cosmetics.Stage;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_332;

/** What the phone and the book share: buttons that open like lids, a pupil that widens over a page, the settings on it, and the iris. */
final class Lids {
   private static final int ROUND = 240;
   private static final int BANDS = 7;
   private static final float[] COS = new float[ROUND + 1];
   private static final float[] SIN = new float[ROUND + 1];
   private static final Color GOLD = new Color(0xD8C7A6);
   private static final Color SILVER = new Color(0xB4C0D2);
   private static final Color HOLE = new Color(0x030304);

   static {
      for (int i = 0; i <= ROUND; i++) {
         COS[i] = (float)Math.cos(2.0 * Math.PI * i / ROUND);
         SIN[i] = (float)Math.sin(2.0 * Math.PI * i / ROUND);
      }
   }

   interface Edge {
      float at(float x);
   }

   /** How bright a place of the iris is, by its angle in steps of the circle and how far out it is. */
   interface Shine {
      float at(float cos, float sin, float down);
   }

   /** A value on its way from one place to another, that can be turned around at any moment. */
   static final class Move {
      private final double millis;
      private float from;
      private float to;
      private long begun;

      Move(double millis) {
         this.millis = millis;
      }

      void to(float goal) {
         if (goal != this.to) {
            this.from = this.now();
            this.to = goal;
            this.begun = System.currentTimeMillis();
         }
      }

      void place(float at) {
         this.from = this.to = at;
      }

      float now() {
         if (this.from == this.to || ClickGui.still()) {
            return this.to;
         }

         return this.from + (this.to - this.from) * smooth((float)((System.currentTimeMillis() - this.begun) / this.millis * ClickGui.pace()));
      }

      boolean open() {
         return this.to > 0.5F;
      }
   }

   private record Wave(long begun, float cos, float sin, boolean on) {
   }

   private final ClickGui gui;
   private float[] xyuv = new float[4096];
   private int[] tint = new int[1024];
   private int n;
   private final Map<Object, Long> pressed = new HashMap<>();
   private final List<Wave> waves = new ArrayList<>();

   Lids(ClickGui gui) {
      this.gui = gui;
   }

   void reset() {
      ClickGui.CARD_ON.prepare();
      IrisView.IRIS.prepare();
      this.pressed.clear();
      this.waves.clear();
   }

   static float smooth(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }

   static float part(double at, double from, double length) {
      return ClickGui.still() ? 1.0F : (float)Math.max(0.0, Math.min(1.0, (at - from) / length));
   }

   // Shapes

   void put(float x, float y, float u, float v, int color) {
      if (this.n == this.tint.length) {
         this.tint = Arrays.copyOf(this.tint, this.n * 2);
         this.xyuv = Arrays.copyOf(this.xyuv, this.n * 8);
      }

      this.xyuv[this.n * 4] = x;
      this.xyuv[this.n * 4 + 1] = y;
      this.xyuv[this.n * 4 + 2] = u;
      this.xyuv[this.n * 4 + 3] = v;
      this.tint[this.n++] = color;
   }

   void flush(class_332 context, Picture picture, boolean light) {
      if (this.n > 0) {
         picture.corners(context, this.xyuv, this.tint, this.n, light);
      }

      this.n = 0;
   }

   /** One upright piece between two edges; left and right may come the wrong way round. */
   void column(float x, float top, float bottom, int color, float x2, float top2, float bottom2, int color2) {
      if (x2 < x) {
         this.column(x2, top2, bottom2, color2, x, top, bottom, color);
         return;
      }

      if (x2 > x && (bottom > top || bottom2 > top2)) {
         this.put(x, Math.max(top, bottom), 0.5F, 0.5F, color);
         this.put(x2, Math.max(top2, bottom2), 0.5F, 0.5F, color2);
         this.put(x2, top2, 0.5F, 0.5F, color2);
         this.put(x, top, 0.5F, 0.5F, color);
      }
   }

   /** A piece of a picture between two upright edges that may lean; it can be seen from both sides. */
   void piece(float x, float top, float xb, float bottom, float x2, float top2, float xb2, float bottom2, float u, float u2, int color, int color2) {
      if ((x2 - x) * (bottom - top) - (top2 - top) * (xb - x) >= 0.0F) {
         this.put(xb, bottom, u, 1.0F, color);
         this.put(xb2, bottom2, u2, 1.0F, color2);
         this.put(x2, top2, u2, 0.0F, color2);
         this.put(x, top, u, 0.0F, color);
      } else {
         this.put(xb2, bottom2, u2, 1.0F, color2);
         this.put(xb, bottom, u, 1.0F, color);
         this.put(x, top, u, 0.0F, color);
         this.put(x2, top2, u2, 0.0F, color2);
      }
   }

   /** Three corners, whichever way round. */
   void corner(float ax, float ay, int a, float bx, float by, int b, float cx, float cy, int c) {
      if ((bx - ax) * (cy - ay) - (by - ay) * (cx - ax) > 0.0F) {
         this.corner(ax, ay, a, cx, cy, c, bx, by, b);
         return;
      }

      this.put(ax, ay, 0.5F, 0.5F, a);
      this.put(bx, by, 0.5F, 0.5F, b);
      this.put(cx, cy, 0.5F, 0.5F, c);
      this.put(cx, cy, 0.5F, 0.5F, c);
   }

   /** Two rings with something between them. */
   void ring(float x, float y, float in, float out, int near, int far) {
      for (int i = 0; i < ROUND; i += 2) {
         this.put(x + COS[i] * in, y + SIN[i] * in, 0.5F, 0.5F, near);
         this.put(x + COS[i + 2] * in, y + SIN[i + 2] * in, 0.5F, 0.5F, near);
         this.put(x + COS[i + 2] * out, y + SIN[i + 2] * out, 0.5F, 0.5F, far);
         this.put(x + COS[i] * out, y + SIN[i] * out, 0.5F, 0.5F, far);
      }
   }

   /** A soft round light, drawn with all others by sparks. */
   void spark(float x, float y, float r, int color) {
      this.put(x - r, y + r, 0.0F, 1.0F, color);
      this.put(x + r, y + r, 1.0F, 1.0F, color);
      this.put(x + r, y - r, 1.0F, 0.0F, color);
      this.put(x - r, y - r, 0.0F, 0.0F, color);
   }

   void sparks(class_332 context) {
      this.flush(context, ClickGui.GLOW, false);
   }

   void columns(class_332 context) {
      this.flush(context, ClickGui.LINE, false);
   }

   /** A soft line through points. */
   void line(class_332 context, float[] xy, int count, float thick, Color color) {
      int argb = color.getRGB();

      for (int i = 0; i + 1 < count; i++) {
         float ax = xy[i * 2];
         float ay = xy[i * 2 + 1];
         float bx = xy[i * 2 + 2];
         float by = xy[i * 2 + 3];
         float dx = bx - ax;
         float dy = by - ay;
         float length = (float)Math.hypot(dx, dy);
         if (length > 1.0E-3F) {
            float ox = -dy / length * thick;
            float oy = dx / length * thick;
            this.put(ax + ox, ay + oy, 0.48F, 1.0F, argb);
            this.put(bx + ox, by + oy, 0.52F, 1.0F, argb);
            this.put(bx - ox, by - oy, 0.52F, 0.0F, argb);
            this.put(ax - ox, ay - oy, 0.48F, 0.0F, argb);
         }
      }

      this.flush(context, ClickGui.LINE, false);
   }

   /** A straight piece with soft edges, drawn together with others by columns. */
   void soft(float[] xy, float half, int argb) {
      float dx = xy[2] - xy[0];
      float dy = xy[3] - xy[1];
      float length = Math.max(1.0E-3F, (float)Math.hypot(dx, dy));
      float ox = -dy / length * half;
      float oy = dx / length * half;
      this.put(xy[0] + ox, xy[1] + oy, 0.48F, 1.0F, argb);
      this.put(xy[2] + ox, xy[3] + oy, 0.52F, 1.0F, argb);
      this.put(xy[2] - ox, xy[3] - oy, 0.52F, 0.0F, argb);
      this.put(xy[0] - ox, xy[1] - oy, 0.48F, 0.0F, argb);
   }

   /** A straight piece with hard edges, drawn together with the columns. */
   void solid(float[] xy, float half, int argb) {
      float dx = xy[2] - xy[0];
      float dy = xy[3] - xy[1];
      float length = Math.max(1.0E-3F, (float)Math.hypot(dx, dy));
      float ox = -dy / length * half;
      float oy = dx / length * half;
      this.put(xy[0] + ox, xy[1] + oy, 0.5F, 0.5F, argb);
      this.put(xy[2] + ox, xy[3] + oy, 0.5F, 0.5F, argb);
      this.put(xy[2] - ox, xy[3] - oy, 0.5F, 0.5F, argb);
      this.put(xy[0] - ox, xy[1] - oy, 0.5F, 0.5F, argb);
   }

   void disc(class_332 context, float x, float y, float radius, Color color) {
      float[] xy = new float[ROUND * 2];

      for (int i = 0; i < ROUND; i++) {
         // The other way round the game would leave it out.
         xy[i * 2] = x + COS[ROUND - i] * radius;
         xy[i * 2 + 1] = y + SIN[ROUND - i] * radius;
      }

      Draw.fan(ClickGui.matrix(context), xy, ROUND, color);
      this.arc(context, x, y, radius, 0.0, 2.0 * Math.PI, 2.6F, color);
   }

   void arc(class_332 context, float x, float y, float radius, double from, double to, float thick, Color color) {
      int count = Math.max(2, (int)Math.ceil(Math.abs(to - from) / 2.0 / Math.PI * 72.0)) + 1;
      float[] xy = new float[count * 2];

      for (int i = 0; i < count; i++) {
         double angle = from + (to - from) * i / (count - 1);
         xy[i * 2] = x + (float)Math.cos(angle) * radius;
         xy[i * 2 + 1] = y + (float)Math.sin(angle) * radius;
      }

      this.line(context, xy, count, thick, color);
   }

   /** Half the height of the gap between two lids, from 0 in the corners to 1 where they are fully open. */
   static float gap(float side, float open) {
      if (open >= 1.0F) {
         return 1.0F;
      }

      float bulge = Math.max(0.0F, 1.0F - side * side);
      return (float)Math.pow(bulge, 1.35F * (1.0F - open)) * open;
   }

   /** Shuts a surface with two lids, but for the gap between them. */
   void shut(class_332 context, float x, float y, float w, float h, float open, Color skin, Color rim, float alpha) {
      if (open >= 1.0F) {
         return;
      }

      int parts = 48;
      float middle = y + h / 2.0F;
      int color = ClickGui.fade(skin, alpha).getRGB();
      float[] over = new float[parts * 2 + 2];
      float[] under = new float[parts * 2 + 2];

      for (int i = 0; i <= parts; i++) {
         float half = gap(2.0F * i / parts - 1.0F, open) * h / 2.0F;
         over[i * 2] = under[i * 2] = x + w * i / parts;
         over[i * 2 + 1] = middle - half;
         under[i * 2 + 1] = middle + half;
      }

      for (int i = 0; i < parts; i++) {
         this.column(over[i * 2], y, over[i * 2 + 1], color, over[i * 2 + 2], y, over[i * 2 + 3], color);
         this.column(under[i * 2], under[i * 2 + 1], y + h, color, under[i * 2 + 2], under[i * 2 + 3], y + h, color);
      }

      this.columns(context);
      Color shine = ClickGui.fade(rim, alpha * Math.min(1.0F, (1.0F - open) * 3.0F));
      this.line(context, over, parts + 1, 2.2F, shine);
      this.line(context, under, parts + 1, 2.2F, shine);
   }

   /** The pupil widens over a page. Around it goes a part of the iris, inside it is black and ready for what comes next. */
   void widen(class_332 context, float x, float y, float radius, float left, float right, Edge top, Edge bottom, float alpha) {
      if (radius < 1.0F) {
         return;
      }

      this.hole(context, x, y, radius, left, right, top, bottom, alpha);
      MenuStyle style = this.gui.style;
      float band = Math.min(56.0F, radius * 0.4F);
      Color main = style.themed ? style.accent : SILVER;

      for (int i = 0; i < ROUND; i++) {
         float outer = radius + band;
         if (this.within(x + COS[i] * outer, y + SIN[i] * outer, left, right, top, bottom) && this.within(x + COS[i + 1] * outer, y + SIN[i + 1] * outer, left, right, top, bottom)) {
            float u = i % (ROUND / 2) / (ROUND / 2.0F);
            float far = u + 2.0F / ROUND;
            int near = ClickGui.fade(main, 0.95F * alpha).getRGB();
            int out = ClickGui.fade(main, 0.0F).getRGB();
            this.put(x + COS[i] * radius, y + SIN[i] * radius, u, 0.12F, near);
            this.put(x + COS[i + 1] * radius, y + SIN[i + 1] * radius, far, 0.12F, near);
            this.put(x + COS[i + 1] * outer, y + SIN[i + 1] * outer, far, 0.9F, out);
            this.put(x + COS[i] * outer, y + SIN[i] * outer, u, 0.9F, out);
         }
      }

      this.flush(context, IrisView.IRIS, false);
   }

   /** The same with a ring of polished chrome around it. */
   void lens(class_332 context, float x, float y, float radius, float left, float right, Edge top, Edge bottom, float alpha) {
      if (radius < 1.0F) {
         return;
      }

      this.hole(context, x, y, radius, left, right, top, bottom, alpha);
      MenuStyle style = this.gui.style;
      Color bright = style.themed ? ClickGui.mix(style.accent, Color.WHITE, 0.45F) : Color.WHITE;
      Color dark = new Color(0x1B1B1F);
      float band = Math.min(22.0F, radius * 0.3F);
      float[] at = {0.0F, 0.18F, 0.5F, 0.8F, 1.0F};
      float[] light = {0.15F, 1.0F, 0.12F, 0.75F, 0.2F};

      for (int i = 0; i < ROUND; i++) {
         float outer = radius + band;
         if (!this.within(x + COS[i] * outer, y + SIN[i] * outer, left, right, top, bottom) || !this.within(x + COS[i + 1] * outer, y + SIN[i + 1] * outer, left, right, top, bottom)) {
            continue;
         }

         for (int j = 0; j < 4; j++) {
            float a = radius + band * at[j];
            float b = radius + band * at[j + 1];
            int[] color = new int[4];

            for (int k = 0; k < 4; k++) {
               int step = k == 1 || k == 2 ? i + 1 : i;
               double angle = 2.0 * Math.PI * step / ROUND;
               float shine = 0.35F + 0.65F * (float)Math.pow(0.5 + 0.5 * Math.sin(angle * 3.0 + radius / 160.0), 2.0);
               color[k] = ClickGui.fade(ClickGui.mix(dark, bright, light[k < 2 ? j : j + 1] * shine), alpha).getRGB();
            }

            this.put(x + COS[i] * a, y + SIN[i] * a, 0.5F, 0.5F, color[0]);
            this.put(x + COS[i + 1] * a, y + SIN[i + 1] * a, 0.5F, 0.5F, color[1]);
            this.put(x + COS[i + 1] * b, y + SIN[i + 1] * b, 0.5F, 0.5F, color[2]);
            this.put(x + COS[i] * b, y + SIN[i] * b, 0.5F, 0.5F, color[3]);
         }
      }

      this.columns(context);
   }

   private void hole(class_332 context, float x, float y, float radius, float left, float right, Edge top, Edge bottom, float alpha) {
      int parts = ROUND / 2;
      int black = ClickGui.fade(HOLE, alpha).getRGB();

      for (int i = 0; i < parts; i++) {
         float a = Math.max(left, Math.min(right, x - COS[i] * radius));
         float b = Math.max(left, Math.min(right, x - COS[i + 1] * radius));
         float up = (float)Math.sqrt(Math.max(0.0F, radius * radius - (a - x) * (a - x)));
         float up2 = (float)Math.sqrt(Math.max(0.0F, radius * radius - (b - x) * (b - x)));
         this.column(a, Math.max(top.at(a), y - up), Math.min(bottom.at(a), y + up), black, b, Math.max(top.at(b), y - up2), Math.min(bottom.at(b), y + up2), black);
      }

      this.columns(context);
   }

   private boolean within(float x, float y, float left, float right, Edge top, Edge bottom) {
      return x >= left && x <= right && y >= top.at(x) && y <= bottom.at(x);
   }

   // The iris

   /** @param on whether it went on; the light runs outwards then, and back in when it went off */
   void wave(float cos, float sin, boolean on) {
      this.waves.removeIf(wave -> System.currentTimeMillis() - wave.begun() > 1200L);
      this.waves.add(new Wave(System.currentTimeMillis(), cos, sin, on));
   }

   private float waves(float cos, float sin, float down) {
      float light = 0.0F;

      for (Wave wave : this.waves) {
         float t = (System.currentTimeMillis() - wave.begun()) / 850.0F * ClickGui.pace();
         if (t < 1.0F && !ClickGui.still()) {
            float front = wave.on() ? -0.1F + 1.3F * t : 1.1F - 1.2F * t;
            float away = (down - front) / 0.20F;
            // Strongest on the side it started at
            float side = wave.cos() == 0.0F && wave.sin() == 0.0F ? 1.0F : 0.25F + 0.75F * smooth((cos * wave.cos() + sin * wave.sin() - 0.3F) / 0.6F);
            light += (wave.on() ? 1.0F : 0.45F) * (1.0F - t) * side * (float)Math.exp(-away * away);
         }
      }

      return light;
   }

   /** The iris between a pupil of any shape and its rim. The pupil is as wide as half across and half down; round it is a circle. */
   void iris(class_332 context, float x, float y, float across, float down, boolean round, float rim, float dim, Shine shine, float alpha) {
      MenuStyle style = this.gui.style;
      Color main = style.themed ? style.accent : SILVER;
      Color heart = style.themed ? ClickGui.mix(Colors.other(), GOLD, 0.25F) : GOLD;
      Color lit = style.themed ? ClickGui.mix(style.accent, Color.WHITE, 0.12F) : Color.WHITE;
      float[] in = new float[ROUND + 1];

      for (int i = 0; i <= ROUND; i++) {
         in[i] = round ? across : (float)Math.pow(Math.pow(Math.abs(COS[i]) / across, 7.0) + Math.pow(Math.abs(SIN[i]) / down, 7.0), -1.0 / 7.0);
      }

      for (int pass = 0; pass < 2; pass++) {
         for (int band = 0; band < BANDS; band++) {
            float v = band / (float)BANDS;
            float v2 = (band + 1.0F) / BANDS;
            Color a = ClickGui.mix(heart, main, Math.min(1.0F, v * 1.7F));
            Color b = ClickGui.mix(heart, main, Math.min(1.0F, v2 * 1.7F));

            for (int i = 0; i < ROUND; i++) {
               int[] color = new int[4];
               boolean any = pass == 0;

               for (int c = 0; c < 4; c++) {
                  int at = i + (c == 0 || c == 3 ? 0 : 1);
                  float far = c < 2 ? v : v2;
                  float light = Math.min(1.0F, shine.at(COS[at], SIN[at], far) + this.waves(COS[at], SIN[at], far));
                  if (pass == 0) {
                     float up = Math.max(0.0F, -SIN[at]);
                     float shade = (0.62F + 0.20F * (-0.77F * COS[at] + 0.64F * SIN[at])) * (1.0F - 0.35F * up * up) * dim;
                     float edge = c >= 2 && band == BANDS - 1 ? 0.0F : 1.0F;
                     color[c] = ClickGui.fade(ClickGui.mix(Color.BLACK, c < 2 ? a : b, Math.min(1.0F, shade)), alpha * edge).getRGB();
                  } else {
                     float strength = light * 0.9F * alpha * (c >= 2 && band == BANDS - 1 ? 0.0F : 1.0F);
                     any |= strength > 0.004F;
                     color[c] = ClickGui.mix(Color.BLACK, lit, Math.max(0.0F, Math.min(1.0F, strength))).getRGB();
                  }
               }

               if (any) {
                  float u = i % (ROUND / 2) / (ROUND / 2.0F);
                  float next = u + 2.0F / ROUND;
                  float r = in[i] + (rim - in[i]) * v;
                  float r2 = in[i + 1] + (rim - in[i + 1]) * v;
                  float o = in[i] + (rim - in[i]) * v2;
                  float o2 = in[i + 1] + (rim - in[i + 1]) * v2;
                  this.put(x + COS[i] * r, y + SIN[i] * r, u, v, color[0]);
                  this.put(x + COS[i + 1] * r2, y + SIN[i + 1] * r2, next, v, color[1]);
                  this.put(x + COS[i + 1] * o2, y + SIN[i + 1] * o2, next, v2, color[2]);
                  this.put(x + COS[i] * o, y + SIN[i] * o, u, v2, color[3]);
               }
            }
         }

         this.flush(context, IrisView.IRIS, pass > 0);
      }
   }

   // Buttons

   /** How deep a button is pushed right now: down at once, and a little past its place on the way back. */
   private float push(Object key) {
      long at = this.pressed.getOrDefault(key, 0L);
      double t = (System.currentTimeMillis() - at) / 380.0 * ClickGui.pace();
      return t >= 1.0 || ClickGui.still() ? 0.0F : (float)((1.0 - t) * (1.0 - t) * Math.cos(t * 7.5));
   }

   void press(Object key) {
      this.pressed.put(key, System.currentTimeMillis());
   }

   private boolean over(float x, float y, float w, float h, float from, float to) {
      return this.gui.mx >= x && this.gui.mx < x + w && this.gui.my >= Math.max(from, y) && this.gui.my < Math.min(to, y + h);
   }

   /** A plate that is shut while it is off. When it goes on, the chrome opens in it like an eye. */
   private void plate(class_332 context, float x, float y, float w, float h, float open, float near, float alpha) {
      MenuStyle style = this.gui.style;
      float radius = Math.min(16.0F, h / 2.0F);

      for (int i = 0; i < 2; i++) {
         ClickGui.rect(context, ClickGui.fade(Color.BLACK, (0.16F + 0.08F * near) * alpha), x - 2.0F + i, y + 1.0F - i, w + 4.0F - 2.0F * i, h + 6.0F - i, radius + 3.0F);
      }

      ClickGui.rect(context, ClickGui.fade(style.ink, (0.13F + 0.30F * near) * (1.0F - 0.7F * open) * alpha), x - 1.0F, y - 1.0F, w + 2.0F, h + 2.0F, radius + 1.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.dark() ? ClickGui.mix(HOLE, style.paper, 0.6F) : style.paper, style.ink, 0.07F + 0.06F * near), alpha), x, y, w, h, radius);
      if (open <= 0.004F) {
         return;
      }

      Color left = style.themed ? ClickGui.mix(style.accent, style.quiet, 0.10F * near) : ClickGui.mix(Color.WHITE, style.quiet, 0.14F * near);
      Color right = style.themed ? ClickGui.mix(Colors.other(), style.quiet, 0.10F * near) : left;
      int parts = open >= 0.996F ? 1 : 32;
      float[] over = new float[parts * 2 + 2];
      float[] under = new float[parts * 2 + 2];

      for (int i = 0; i <= parts; i++) {
         float half = parts == 1 ? 0.5F : gap(2.0F * i / parts - 1.0F, open) / 2.0F;
         over[i * 2] = under[i * 2] = x + w * i / parts;
         over[i * 2 + 1] = y + h * (0.5F - half);
         under[i * 2 + 1] = y + h * (0.5F + half);
      }

      for (int i = 0; i < parts; i++) {
         float u = i / (float)parts;
         float u2 = (i + 1.0F) / parts;
         int a = ClickGui.fade(ClickGui.mix(left, right, u), alpha).getRGB();
         int b = ClickGui.fade(ClickGui.mix(left, right, u2), alpha).getRGB();
         this.put(under[i * 2], under[i * 2 + 1], u, (under[i * 2 + 1] - y) / h, a);
         this.put(under[i * 2 + 2], under[i * 2 + 3], u2, (under[i * 2 + 3] - y) / h, b);
         this.put(over[i * 2 + 2], over[i * 2 + 3], u2, (over[i * 2 + 3] - y) / h, b);
         this.put(over[i * 2], over[i * 2 + 1], u, (over[i * 2 + 1] - y) / h, a);
      }

      this.flush(context, ClickGui.CARD_ON, false);
      if (parts > 1) {
         Color rim = ClickGui.fade(ClickGui.mix(left, Color.WHITE, 0.5F), alpha * Math.min(1.0F, open * 4.0F) * (1.0F - open * 0.7F));
         this.line(context, over, parts + 1, 1.8F, rim);
         this.line(context, under, parts + 1, 1.8F, rim);
      }
   }

   /** A bookmark: the same plate, which the book covers further down. */
   void tab(class_332 context, String key, float x, float y, float w, float h, float on, float lit, float alpha) {
      this.plate(context, x, y, w, h, smooth(on), lit, alpha);
   }

   /** A module as a button. Left click opens or shuts it, right click opens its settings. */
   void row(class_332 context, Module module, float x, float y, float w, float h, float from, float to, boolean live, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      boolean over = live && this.over(x, y, w, h, from, to);
      if (over) {
         gui.hovered = module;
      }

      float open = smooth(gui.steady(List.of("lid", module), module.isEnabled() ? 1.0F : 0.0F, 3.4F));
      float near = gui.glide(List.of("lid near", module), over || module == gui.opened || gui.keyboard && module == gui.selected || module == gui.hovered ? 1.0F : 0.0F, 24.0F);
      float push = this.push(module);
      float in = 4.0F * push - 1.2F * near;
      x += in;
      w -= in * 2.0F;
      y += in * 0.55F;
      h -= in * 1.1F;
      this.plate(context, x, y, w, h, open, near, alpha);
      float middle = y + h / 2.0F;
      float inked = smooth(open * 1.8F - 0.25F);
      Color ink = ClickGui.mix(ClickGui.mix(style.quiet, style.ink, 0.55F + 0.45F * near), style.over(), inked);
      float end = x + w - 14.0F;
      // Under the mouse a shut eye peeks out already.
      gui.eyeSwitch(context, end - 36.0F, middle, 36.0F, Math.max(open, 0.30F * near), ClickGui.mix(style.ink, style.over(), inked), alpha);
      end -= 46.0F;
      int key = module.getKey();
      if (key != -1 && key != 0) {
         String name = ClickGui.fit(style.text, String.valueOf(KeyUtils.getKey(key)), 14.0F, 84.0F);
         float wide = style.text.width(name, 14.0F);
         ClickGui.rect(context, ClickGui.fade(ink, 0.14F * alpha), end - wide - 14.0F, middle - 11.0F, wide + 14.0F, 22.0F, 7.0F);
         ClickGui.text(context, style.text, name, end - wide - 7.0F, middle, 14.0F, ClickGui.fade(ink, alpha));
         end -= wide + 22.0F;
      }

      float at = x + 16.0F + 3.0F * near;
      boolean says = module.getDescription() != null && ClickGUI.showDescription.getValue();
      ClickGui.text(context, style.names, ClickGui.fit(style.names, module.getName(), 19.0F, end - at), at, says ? middle - 9.0F : middle, 19.0F, ClickGui.fade(ink, alpha));
      if (says) {
         ClickGui.text(context, style.text, ClickGui.fit(style.text, module.getDescription(), 14.0F, end - at), at, middle + 12.0F, 14.0F, ClickGui.fade(ClickGui.mix(style.quiet, style.over(), inked * 0.8F), alpha));
      }

      float top = Math.max(from, y);
      float bottom = Math.min(to, y + h);
      if (live && bottom > top) {
         gui.hits.add(new ClickGui.Hit(x, top, w, bottom - top, ClickGui.Kind.MODULE, module, 0));
      }
   }

   /**
    * A list of modules that scrolls between two heights.
    *
    * @param back what lies behind it, or null when that has a pattern: then the rows themselves fade at its ends
    * @return where each one that can be seen is: how high, and how far it is lit */
   List<float[]> rows(class_332 context, List<Module> modules, float x, float w, float h, float from, float to, long since, boolean live, Color back, float alpha) {
      ClickGui gui = this.gui;
      List<float[]> places = new ArrayList<>();
      float step = h + 8.0F;
      double limit = Math.max(0.0, modules.size() * step + 4.0F - (to - from));
      if (live) {
         gui.scrollTarget = Math.max(0.0, Math.min(limit, gui.scrollTarget));
         gui.scroll = Math.max(0.0, Math.min(limit, gui.scroll));
      }

      if (modules.isEmpty()) {
         ClickGui.text(context, gui.style.text, "No module is called that", x + 4.0F, from + 24.0F, 18.0F, ClickGui.fade(back == null && !gui.style.dark() ? Color.WHITE : gui.style.quiet, alpha));
      }

      gui.scissor(x - 8.0F, from, w + 16.0F, to - from);

      for (int i = 0; i < modules.size(); i++) {
         float y = from + 4.0F + i * step - (float)gui.scroll;
         if (y + h > from && y < to) {
            int seen = i - (int)(gui.scroll / step);
            float come = ClickGui.since(since + seen * 34L, 380.0);
            Module module = modules.get(i);
            float edge = Math.max(0.0F, Math.min(1.0F, Math.min(y + h - from, to - y) / h));
            this.row(context, module, x, y + (1.0F - come) * 34.0F, w, h, from, to, live && come > 0.6F, alpha * come * (back == null ? smooth(edge * 1.25F) : 1.0F));
            float on = gui.glide(List.of("beam", module), module.isEnabled() ? 1.0F : 0.0F, 7.0F);
            places.add(new float[]{y + h / 2.0F, Math.max(on, module == gui.hovered ? 0.35F : 0.0F) * edge * come * alpha});
         }
      }

      if (back != null) {
         this.dusk(context, x - 8.0F, w + 16.0F, from, 24.0F * (float)Math.min(1.0, gui.scroll / 24.0), back, alpha);
         this.dusk(context, x - 8.0F, w + 16.0F, to, -30.0F * (float)Math.min(1.0, (limit - gui.scroll) / 30.0), back, alpha);
      }

      Draw.clearScissor();
      if (limit > 0.0) {
         float bar = (to - from) * (to - from) / (modules.size() * step);
         ClickGui.rect(context, ClickGui.fade(gui.style.quiet, 0.6F * alpha), x + w + 5.0F, from + (float)(gui.scroll / limit) * (to - from - bar), 3.0F, bar, 1.5F);
      }

      return places;
   }

   void reveal(int at, float h, float tall) {
      float step = h + 8.0F;
      this.gui.scrollTarget = Math.max((at + 1) * step + 4.0F - tall, Math.min(at * step, this.gui.scrollTarget));
   }

   /** What leaves the sight goes into the dark. */
   void dusk(class_332 context, float x, float w, float y, float tall, Color back, float alpha) {
      if (Math.abs(tall) > 1.0F) {
         int full = ClickGui.fade(back, alpha).getRGB();
         int none = ClickGui.fade(back, 0.0F).getRGB();
         float top = Math.min(y, y + tall);
         float under = Math.max(y, y + tall);
         int a = tall > 0.0F ? full : none;
         int b = tall > 0.0F ? none : full;
         this.put(x, under, 0.5F, 0.5F, b);
         this.put(x + w, under, 0.5F, 0.5F, b);
         this.put(x + w, top, 0.5F, 0.5F, a);
         this.put(x, top, 0.5F, 0.5F, a);
         this.columns(context);
      }
   }

   /** A round button of chrome. It swells under the mouse, sinks when it is pressed, and sends a ring outwards. */
   void orb(class_332 context, String key, int icon, float x, float y, float radius, float on, float share, boolean live, Runnable run, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      boolean over = live && Math.hypot(gui.mx - x, gui.my - y) < radius + 7.0F;
      float lit = Math.max(on, gui.glide(key, over ? 1.0F : 0.0F, 20.0F));
      float push = this.push(key);
      float r = radius * (1.0F + 0.08F * lit - 0.16F * push);
      float glow = r * 4.2F;
      ClickGui.GLOW.draw(context, x - glow / 2.0F, y - glow / 2.0F, glow, glow, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, 0.34F * lit * alpha).getRGB());
      ClickGui.dot(context, ClickGui.fade(HOLE, alpha), x, y, r * 0.97F);
      ClickGui.ORB.draw(context, x - r, y - r, r * 2.0F, r * 2.0F, alpha);
      ClickGui.ORB_ON.draw(context, x - r, y - r, r * 2.0F, r * 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, lit * alpha).getRGB());
      if (share > 0.0F) {
         // How much of a section is on
         this.arc(context, x, y, r + 5.0F, -Math.PI / 2.0, -Math.PI / 2.0 + 2.0 * Math.PI * share, 2.4F, ClickGui.fade(style.accent, 0.9F * alpha));
      }

      if (icon >= 0) {
         ClickGui.icon(context, icon, x, y, r * 1.02F, ClickGui.fade(ClickGui.mix(style.ink, style.over(), lit), alpha));
      } else {
         for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4.0 + i * Math.PI / 2.0 + lit * Math.PI / 2.0;
            float away = r * (0.27F + 0.10F * lit);
            float dx = x + (float)Math.cos(angle) * away;
            float dy = y + (float)Math.sin(angle) * away;
            ClickGui.dot(context, ClickGui.fade(ClickGui.mix(style.ink, style.paper, 0.4F), alpha), dx, dy, r * 0.27F);
            ClickGui.dot(context, ClickGui.fade(new Color(Colors.colors.get(i)), alpha), dx, dy, r * 0.23F);
         }
      }

      double t = (System.currentTimeMillis() - this.pressed.getOrDefault(key, 0L)) / 460.0 * ClickGui.pace();
      if (t < 1.0 && !ClickGui.still()) {
         float out = ClickGui.easeOut(t);
         this.arc(context, x, y, radius * (1.0F + 0.75F * out), 0.0, 2.0 * Math.PI, 3.0F * (1.0F - (float)t), ClickGui.fade(style.accent, (1.0F - (float)t) * alpha));
      }

      if (live) {
         gui.hits.add(new ClickGui.Hit(x - radius - 6.0F, y - radius - 6.0F, radius * 2.0F + 12.0F, radius * 2.0F + 12.0F, ClickGui.Kind.RUN, (Runnable)() -> {
            this.press(key);
            run.run();
         }, 0));
      }
   }

   /** An arrow back in a small ring. */
   void back(class_332 context, float x, float y, boolean live, Runnable run, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      boolean over = live && Math.hypot(gui.mx - x, gui.my - y) < 22.0;
      float lit = gui.glide("lid back", over ? 1.0F : 0.0F, 22.0F);
      float push = this.push("lid back");
      float at = x - 3.0F * lit - 5.0F * push;
      ClickGui.dot(context, ClickGui.fade(style.ink, (0.10F + 0.12F * lit) * alpha), x, y, 19.0F - 2.0F * push);
      ClickGui.stroke(context, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, 0.4F + 0.6F * lit), alpha), new float[]{at + 3.5F, y - 7.0F, at - 3.5F, y, at + 3.5F, y + 7.0F}, 3, 2.4F, 2.4F);
      if (live) {
         gui.hits.add(new ClickGui.Hit(x - 22.0F, y - 22.0F, 44.0F, 44.0F, ClickGui.Kind.RUN, (Runnable)() -> {
            this.press("lid back");
            run.run();
         }, 0));
      }
   }

   // Settings

   /** The settings of a module around a middle line, on the black of the pupil. */
   void settings(class_332 context, Module module, float middle, float from, float bottom, boolean live, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle before = gui.style;
      MenuStyle style = gui.style = before.pupil();
      float px = gui.px;
      int hits = gui.hits.size();
      gui.px = middle - ClickGui.PANE_WIDTH / 2.0F;
      this.back(context, gui.px + 15.0F, from + 18.0F, live, () -> gui.openSettings(module), alpha);
      String title = module.getName().toString();
      ClickGui.text(context, style.display, title, gui.px + 46.0F, from + 18.0F, Math.min(25.0F, 25.0F * 288.0F / style.display.width(title, 25.0F)), ClickGui.fade(style.ink, alpha));
      from += 48.0F;
      if (module.getDescription() != null) {
         for (String line : ClickGui.wrap(style.text, module.getDescription().toString(), 17.0F, ClickGui.PANE_WIDTH)) {
            ClickGui.text(context, style.text, line, gui.px, from + 8.0F, 17.0F, ClickGui.fade(style.quiet, alpha));
            from += 21.0F;
         }
      }

      from += 8.0F;
      this.power(context, module, gui.px, from, live, alpha);
      from += 56.0F;
      if (Stage.fits(module)) {
         gui.stage(context, module, from, alpha);
         from += ClickGui.STAGE + 10.0F;
      }

      float all = 12.0F;

      for (Setting<?> setting : module.getSettings()) {
         all += setting.isShown() ? gui.tall(setting) : 0.0F;
      }

      double limit = Math.max(0.0, all - (bottom - from));
      gui.paneScrollTarget = Math.max(0.0, Math.min(limit, gui.paneScrollTarget));
      gui.paneScroll = Math.max(0.0, Math.min(limit, gui.paneScroll));
      gui.scissor(gui.px - 14.0F, from, ClickGui.PANE_WIDTH + 28.0F, bottom - from);
      float y = from + 4.0F - (float)gui.paneScroll;
      boolean line = false;

      for (Setting<?> setting : module.getSettings()) {
         if (setting.isShown()) {
            float h = gui.tall(setting);
            if (y + h > from && y < bottom) {
               float lit = gui.glide(List.of("lid setting", setting), this.over(gui.px - 14.0F, y, ClickGui.PANE_WIDTH + 28.0F, h, from, bottom) ? 1.0F : 0.0F, 24.0F);
               if (line) {
                  ClickGui.rect(context, ClickGui.fade(style.ink, 0.12F * alpha), gui.px, y - 0.5F, ClickGui.PANE_WIDTH, 1.0F, 0.0F);
               }

               ClickGui.rect(context, ClickGui.fade(style.ink, 0.10F * lit * alpha), gui.px - 12.0F, y + 1.0F, ClickGui.PANE_WIDTH + 24.0F, h - 2.0F, 12.0F);
               gui.setting(context, module, setting, y, h, from, bottom, alpha);
            }

            line = true;
            y += h;
         }
      }

      this.dusk(context, gui.px - 14.0F, ClickGui.PANE_WIDTH + 28.0F, from, 24.0F * (float)Math.min(1.0, gui.paneScroll / 24.0), HOLE, alpha);
      this.dusk(context, gui.px - 14.0F, ClickGui.PANE_WIDTH + 28.0F, bottom, -28.0F * (float)Math.min(1.0, (limit - gui.paneScroll) / 28.0), HOLE, alpha);
      Draw.clearScissor();
      if (limit > 0.0) {
         float bar = (bottom - from) * (bottom - from) / all;
         ClickGui.rect(context, ClickGui.fade(style.quiet, 0.6F * alpha), gui.px + ClickGui.PANE_WIDTH + 13.0F, from + (float)(gui.paneScroll / limit) * (bottom - from - bar), 3.0F, bar, 1.5F);
      }

      if (live) {
         gui.explain(context, middle - 206.0F, middle - 206.0F, alpha);
      } else {
         gui.hits.subList(hits, gui.hits.size()).clear();
      }

      gui.px = px;
      gui.style = before;
   }

   private void power(class_332 context, Module module, float x, float y, boolean live, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      float w = ClickGui.PANE_WIDTH;
      float h = 44.0F;
      float open = smooth(gui.steady(List.of("lid", module), module.isEnabled() ? 1.0F : 0.0F, 3.4F));
      float near = gui.glide("lid power", live && this.over(x, y, w, h, y, y + h) ? 1.0F : 0.0F, 24.0F);
      float in = 4.0F * this.push(module) - near;
      this.plate(context, x + in, y + in * 0.5F, w - in * 2.0F, h - in, open, near, alpha);
      float inked = smooth(open * 1.8F - 0.25F);
      Color ink = ClickGui.mix(style.ink, style.over(), inked);
      gui.eyeSwitch(context, x + w - 52.0F, y + h / 2.0F, 38.0F, Math.max(open, 0.30F * near), ink, alpha);
      ClickGui.text(context, style.names, module.isEnabled() ? "On" : "Off", x + 18.0F, y + h / 2.0F, 20.0F, ClickGui.fade(ink, alpha));
      if (live) {
         gui.hits.add(new ClickGui.Hit(x, y, w, h, ClickGui.Kind.RUN, (Runnable)() -> gui.toggle(module), 0));
      }
   }
}
