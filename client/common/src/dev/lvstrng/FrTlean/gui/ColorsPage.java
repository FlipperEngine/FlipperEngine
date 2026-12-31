package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.ClickGui.Hit;
import dev.lvstrng.FrTlean.gui.ClickGui.Kind;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ColorSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import flipperv2.rt.Draw;
import flipperv2.rt.Warp;
import java.awt.Color;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.class_332;

/** The page of the Colors module: finished sets and all of its settings on the left, the four colours and the picker on the right. */
final class ColorsPage {
   private record Look(String name, int... colors) {
   }

   /** Main, second, glow and background of each */
   private static final Look[] LOOKS = {
      new Look("Ember", 0xFF7A1A, 0xFFB347, 0x7A2E12, 0x0B0807),
      new Look("Deep Sea", 0x2FD4FF, 0x2B7BFF, 0x0B3A78, 0x050B14),
      new Look("Violet Hour", 0xA66BFF, 0xFF6BD6, 0x46208A, 0x0B0714),
      new Look("Matcha", 0xA8D86A, 0x5FA85A, 0x2C5230, 0x080D08),
      new Look("Rosewood", 0xFF5C7A, 0xC22B52, 0x5C1228, 0x0E0609),
      new Look("Ice Cave", 0xBDEBFF, 0x74B8E8, 0x2A5C80, 0x070B0F),
      new Look("Black Gold", 0xFFD36B, 0xC9942E, 0x5A3E10, 0x090805),
      new Look("Reactor", 0xC6FF2E, 0x3DFF8B, 0x1F6B2E, 0x050905),
      new Look("Lagoon", 0x35F0C2, 0x1BA6B5, 0x0C5560, 0x050D0E),
      new Look("Cherry Cola", 0xFF3B3B, 0xFF9A5C, 0x6B0F1A, 0x0C0505),
      new Look("Copper", 0xF0986A, 0xB45A3C, 0x54301F, 0x0C0908),
      new Look("Night Train", 0x7C9BFF, 0x4A58D6, 0x222B78, 0x070914),
      new Look("Neon Alley", 0xFF3DB5, 0x35E0FF, 0x6A1B8F, 0x08060F),
      new Look("Moss Stone", 0x9FB8A0, 0x6F8A78, 0x33443A, 0x0A0C0B),
      new Look("Cotton Sky", 0x3B82F6, 0xF472B6, 0x9CC9FF, 0xF7FAFF),
      new Look("Peach Paper", 0xE8613C, 0xF2A65A, 0xFFC9A8, 0xFFF9F4),
      new Look("Blood Ink", 0xC4161F, 0xFF5240, 0x5E0A10, 0x080405),
      new Look("Crypt", 0x7FBF5A, 0xD6E26A, 0x24401F, 0x050705),
      new Look("Bone Ash", 0xE6DCC3, 0x9C8F78, 0x4A4234, 0x0A0908),
      new Look("Nightshade", 0x8E3BFF, 0xE23B6F, 0x34105E, 0x07040B)
   };
   private static final String[] TABS = {"All", "Presets", "Look", "Light", "Motion"};
   private static final String[] NAMES = {"Main", "Second", "Glow", "Back"};
   private static final Setting<?>[][] GROUPS = {
      {Colors.toggle, Colors.seeThrough, ClickGUI.background, ClickGUI.stars, Colors.cardGlow, Colors.breathing},
      {Colors.ambient, Colors.source, Colors.first, Colors.second, Colors.intensity, Colors.radius},
      {Colors.opening, ClickGUI.animationMode, Colors.drift, Colors.speed}
   };
   static final Picture WHITE = new Picture("cosmetics/white.png");
   private static final float LEFT = 772.0F;
   private static final float PANEL = 380.0F;
   private static final float SQUARE = 176.0F;
   private final ClickGui gui;
   private final Random random = new Random();
   private int tab;
   private long tabbedAt;
   /** The colour that is being picked. */
   private ColorSetting picked = Colors.colors;
   private int index;
   private float hue;
   private float pure;
   private float bright;
   private int shown = -1;
   /** What is being typed as a number, or null */
   private String hex;

   ColorsPage(ClickGui gui) {
      this.gui = gui;
   }

   void open() {
      this.tab = 0;
      this.hex = null;
      this.pick(Colors.colors, 0);
   }

   void leave() {
      this.hex = null;
   }

   private void pick(ColorSetting setting, int index) {
      this.picked = setting;
      this.index = index;
      this.shown = -1;
      this.hex = null;
   }

   /** Every change by hand puts the colours on. */
   private void give(int rgb) {
      this.picked.set(this.index, rgb);
      this.shown = rgb & 0xFFFFFF;
      this.wear();
   }

   private void wear() {
      if (!Colors.active()) {
         Colors.wear(new int[0]);
      }
   }

   boolean typed(char letter) {
      if (this.hex == null) {
         return false;
      }

      if (Character.digit(letter, 16) >= 0 && this.hex.length() < 6) {
         this.hex += Character.toUpperCase(letter);
         if (this.hex.length() == 6) {
            int rgb = Integer.parseInt(this.hex, 16);
            this.give(rgb);
            this.shown = -1;
            this.hex = null;
         }
      }

      return true;
   }

   boolean key(int key, int modifiers) {
      if (key == 86 && (modifiers & 2) != 0) {
         String text = FrTlean.mc.field_1774.method_1460().trim().replace("#", "");
         if (text.matches("[0-9a-fA-F]{6}")) {
            this.give(Integer.parseInt(text, 16));
            this.shown = -1;
            this.hex = null;
         }

         return true;
      }

      if (this.hex == null) {
         return false;
      }

      if (key == 259) {
         this.hex = this.hex.isEmpty() ? "" : this.hex.substring(0, this.hex.length() - 1);
      } else if (key == 256 || key == 257 || key == 335) {
         this.hex = null;
      }

      return true;
   }

   // Drawing

   void draw(class_332 context, float alpha, float slide) {
      this.tabs(context, alpha);
      MenuStyle style = this.gui.style;
      float top = ClickGui.INDEX_TOP + 4.0F;
      float bottom = ClickGui.INDEX_BOTTOM;
      float turned = ClickGui.since(this.tabbedAt, 260.0);
      float shift = slide + (1.0F - turned) * 22.0F;
      float inner = alpha * turned;
      this.gui.scissor(-6.0F, top - 4.0F, LEFT + 12.0F, bottom - top + 4.0F);
      float y = top - (float)this.gui.scroll;
      if (this.tab <= 1) {
         y = this.looks(context, y, shift, top, bottom, inner);
      }

      if (this.tab == 0) {
         float left = this.panel(context, 0, 0.0F, y, shift, top, bottom, inner);
         float right = this.panel(context, 1, PANEL + 12.0F, y, shift, top, bottom, inner);
         // The third goes where there is more room.
         boolean under = left <= right;
         float last = this.panel(context, 2, under ? 0.0F : PANEL + 12.0F, Math.min(left, right), shift, top, bottom, inner);
         y = Math.max(Math.max(left, right), last);
      } else if (this.tab > 1) {
         y = this.panel(context, this.tab - 2, 0.0F, y, shift, top, bottom, inner);
      }

      Draw.clearScissor();
      float all = y - top + (float)this.gui.scroll - 12.0F;
      double limit = Math.max(0.0, all - (bottom - top));
      this.gui.scrollTarget = Math.max(0.0, Math.min(limit, this.gui.scrollTarget));
      if (limit > 0.0) {
         float bar = (bottom - top) * (bottom - top) / all;
         ClickGui.rect(context, ClickGui.fade(style.quiet, 0.6F * alpha), LEFT + 7.0F, top + (float)(this.gui.scroll / limit) * (bottom - top - bar), 3.0F, bar, 1.5F);
      }

      ClickGui.text(context, style.text, "Only " + ClickGUI.guiStyle.getMode().name().replace('_', ' ') + " wears these colors. The other menus have their own      Esc: back", 2.0F, ClickGui.HEIGHT - 18.0F, 16.0F, ClickGui.fade(style.quiet, alpha));
      this.picker(context, alpha, slide);
   }

   private void tabs(class_332 context, float alpha) {
      MenuStyle style = this.gui.style;
      float x = 190.0F;
      float[] at = new float[TABS.length + 1];

      for (int i = 0; i < TABS.length; i++) {
         at[i] = x;
         x += style.text.width(TABS[i], 19.0F) + 34.0F;
      }

      at[TABS.length] = x;
      ClickGui.rect(context, ClickGui.fade(style.ink, 0.07F * alpha), 184.0F, 114.0F, x - 178.0F, 40.0F, 20.0F);
      // The marked one slides from tab to tab.
      float from = this.gui.glide("tab from", at[this.tab], 16.0F);
      float to = this.gui.glide("tab to", at[this.tab + 1], 16.0F);
      ClickGui.rect(context, ClickGui.fade(style.accent, alpha), from, 118.0F, to - from, 32.0F, 16.0F);

      for (int i = 0; i < TABS.length; i++) {
         int wanted = i;
         float on = this.gui.glide(List.of("tab", i), i == this.tab ? 1.0F : 0.0F, 16.0F);
         boolean over = this.gui.mx >= at[i] && this.gui.mx < at[i + 1] && this.gui.my >= 114.0F && this.gui.my < 154.0F;
         ClickGui.text(context, style.text, TABS[i], at[i] + 17.0F, 134.0F, 19.0F, ClickGui.fade(ClickGui.mix(over ? style.ink : style.quiet, style.over(), on), alpha));
         this.gui.hits.add(new Hit(at[i], 114.0F, at[i + 1] - at[i], 40.0F, Kind.RUN, (Runnable)() -> {
            if (this.tab != wanted) {
               this.tab = wanted;
               this.tabbedAt = System.currentTimeMillis();
               this.gui.scroll = 0.0;
               this.gui.scrollTarget = 0.0;
            }
         }, 0));
      }
   }

   /** What leans cannot be cut straight, so it fades at the edges. */
   private static float edge(float y, float h, float top, float bottom) {
      return Warp.on ? Math.max(0.0F, Math.min(1.0F, Math.min(y + h - top, bottom - y) / 26.0F)) : 1.0F;
   }

   private float looks(class_332 context, float y, float slide, float top, float bottom, float alpha) {
      MenuStyle style = this.gui.style;
      float w = (LEFT - 3 * 10.0F) / 4.0F;
      float h = 74.0F;

      for (int i = 0; i < LOOKS.length; i++) {
         Look look = LOOKS[i];
         float x = i % 4 * (w + 10.0F);
         float at = y + i / 4 * (h + 10.0F);
         if (at + h > top && at < bottom) {
            boolean here = Colors.active() && Colors.colors.same(look.colors());
            boolean over = this.gui.mx >= x && this.gui.mx < x + w && this.gui.my >= Math.max(at, top) && this.gui.my < Math.min(at + h, bottom);
            float near = this.gui.glide(List.of(look, "near"), over ? 1.0F : 0.0F, 22.0F);
            float on = this.gui.glide(look, here ? 1.0F : 0.0F, 18.0F);
            float seen = alpha * edge(at, h, top, bottom);
            float lift = at + slide * (1.0F + i / 4 * 0.5F) - near * 3.0F;
            Color main = new Color(look.colors()[0]);
            ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.ink, main, Math.max(on, near)), (0.14F + 0.30F * near + 0.86F * on) * seen), x - 1.0F - on, lift - 1.0F - on, w + 2.0F + on * 2.0F, h + 2.0F + on * 2.0F, 14.0F + on);
            ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.paper, style.ink, 0.05F + 0.03F * near), seen), x, lift, w, h, 13.0F);
            float bar = (w - 24.0F) / 4.0F;

            for (int c = 0; c < 4; c++) {
               // The one under the mouse breathes out: its colours grow one after the other.
               float grow = near * 3.0F * (ClickGui.still() ? 1.0F : 0.6F + 0.4F * (float)Math.sin(System.nanoTime() / 1.7E8 - c * 0.9));
               float bx = x + 12.0F + c * bar;
               ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.ink, style.paper, 0.72F), seen), bx + 1.0F, lift + 11.0F - grow, bar - 3.0F, 26.0F + grow, 6.0F);
               ClickGui.rect(context, ClickGui.fade(new Color(look.colors()[c]), seen), bx + 2.0F, lift + 12.0F - grow, bar - 5.0F, 24.0F + grow, 5.0F);
            }

            ClickGui.text(context, style.text, look.name(), x + 13.0F, lift + 55.0F, 17.0F, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, Math.max(on, near)), seen));
         }

         float from = Math.max(at, top);
         float to = Math.min(at + h, bottom);
         if (to > from) {
            this.gui.hits.add(new Hit(x, from, w, to - from, Kind.RUN, (Runnable)() -> {
               Colors.wear(look.colors());
               this.shown = -1;
            }, 0));
         }
      }

      return y + (LOOKS.length + 3) / 4 * (h + 10.0F) + 12.0F;
   }

   private float panel(class_332 context, int group, float x, float y, float slide, float top, float bottom, float alpha) {
      MenuStyle style = this.gui.style;
      Setting<?>[] settings = GROUPS[group];
      float tall = 62.0F;

      for (Setting<?> setting : settings) {
         tall += this.shows(setting) ? this.gui.tall(setting) : 0.0F;
      }

      float at = y + slide;
      float seen = alpha * edge(at, tall, top, bottom);
      ClickGui.rect(context, ClickGui.fade(style.ink, 0.13F * seen), x - 1.0F, at - 1.0F, PANEL + 2.0F, tall + 2.0F, 17.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.paper, style.ink, 0.045F), 0.95F * seen), x, at, PANEL, tall, 16.0F);
      ClickGui.text(context, style.names, TABS[group + 2], x + 22.0F, at + 28.0F, 24.0F, ClickGui.fade(style.ink, seen * edge(at + 14.0F, 28.0F, top, bottom)));
      Module module = FrTlean.INSTANCE.getModuleManager().getModule(Colors.class);
      this.gui.px = x + 22.0F;
      float row = at + 48.0F;

      for (Setting<?> setting : settings) {
         if (this.shows(setting)) {
            float h = this.gui.tall(setting);
            if (row + h > top && row < bottom) {
               this.gui.setting(context, module, setting, row, h, top, bottom, alpha * edge(row, h, top, bottom));
            }

            row += h;
         }
      }

      this.gui.px = ClickGui.PANE;
      return y + tall + 12.0F;
   }

   /** Settings that do nothing right now are left out. */
   private boolean shows(Setting<?> setting) {
      if (setting == Colors.first) {
         return !Colors.source.isMode(Colors.Source.My_Colors);
      }

      return setting != Colors.second || Colors.source.isMode(Colors.Source.Two_Colors);
   }

   /** One colour of a setting as a round drop; a click opens it in the picker. */
   void swatch(class_332 context, ColorSetting setting, int index, float x, float y, float radius, float alpha, float top, float bottom) {
      MenuStyle style = this.gui.style;
      float on = this.gui.glide(List.of(setting, index), setting == this.picked && index == this.index ? 1.0F : 0.0F, 20.0F);
      ClickGui.dot(context, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, on), alpha), x, y, radius + 1.5F + 2.0F * on);
      ClickGui.dot(context, ClickGui.fade(style.paper, alpha), x, y, radius + 0.2F + on);
      ClickGui.dot(context, ClickGui.fade(new Color(setting.get(index)), alpha), x, y, radius - 1.0F);
      float from = Math.max(top, y - radius - 3.0F);
      float to = Math.min(bottom, y + radius + 3.0F);
      if (to > from) {
         this.gui.hits.add(new Hit(x - radius - 3.0F, from, radius * 2.0F + 6.0F, to - from, Kind.RUN, (Runnable)() -> this.pick(setting, index), 0));
      }
   }

   private void picker(class_332 context, float alpha, float slide) {
      MenuStyle style = this.gui.style;
      float x = ClickGui.PANE;
      float w = ClickGui.PANE_WIDTH;
      float top = ClickGui.PANE_TOP;
      int now = this.picked.get(this.index);
      if (now != this.shown) {
         float[] hsb = Color.RGBtoHSB(now >> 16 & 0xFF, now >> 8 & 0xFF, now & 0xFF, null);
         // Grey has no hue of its own; the last one stays.
         this.hue = hsb[1] > 0.0F && hsb[2] > 0.0F ? hsb[0] : this.hue;
         this.pure = hsb[1];
         this.bright = hsb[2];
         this.shown = now;
      }

      Draw.pose(context).method_22903();
      Draw.pose(context).method_46416(slide, 0.0F, 0.0F);
      ClickGui.rect(context, ClickGui.fade(style.accent, 0.20F * alpha), x - 19.0F, top - 1.0F, w + 40.0F, ClickGui.HEIGHT - top + 2.0F, 19.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.paper, style.ink, 0.045F), 0.95F * alpha), x - 18.0F, top, w + 38.0F, ClickGui.HEIGHT - top, 18.0F);
      String theme = ClickGUI.guiStyle.getMode().name().replace('_', ' ') + " Theme";
      ClickGui.text(context, style.display, theme, x, top + 34.0F, Math.min(25.0F, 25.0F * 236.0F / style.display.width(theme, 25.0F)), ClickGui.fade(style.ink, alpha));
      this.word(context, "Close", x + w, top + 35.0F, alpha, () -> this.gui.openSettings(FrTlean.INSTANCE.getModuleManager().getModule(Colors.class)));
      float each = (w - 3 * 10.0F) / 4.0F;
      float y = top + 64.0F;

      for (int i = 0; i < 4; i++) {
         int wanted = i;
         float at = x + i * (each + 10.0F);
         float on = this.gui.glide(List.of("four", i), this.picked == Colors.colors && this.index == i ? 1.0F : 0.0F, 18.0F);
         boolean over = this.gui.mx >= at && this.gui.mx < at + each && this.gui.my >= y && this.gui.my < y + 84.0F;
         float near = this.gui.glide(List.of("four near", i), over ? 1.0F : 0.0F, 22.0F);
         float up = 3.0F * near + 3.0F * on;
         Color color = new Color(Colors.colors.get(i));
         ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, on), (0.45F + 0.55F * on) * alpha), at - 1.0F - on * 1.5F, y - 1.0F - on * 1.5F - up, each + 2.0F + on * 3.0F, 58.0F + on * 3.0F, 15.0F + on);
         ClickGui.rect(context, ClickGui.fade(style.paper, on * alpha), at - 0.8F, y - 0.8F - up, each + 1.6F, 57.6F, 14.6F);
         ClickGui.rect(context, ClickGui.fade(color, alpha), at + on, y + on - up, each - 2.0F * on, 56.0F - 2.0F * on, 14.0F - on);
         ClickGui.text(context, style.text, NAMES[i], at + (each - style.text.width(NAMES[i], 16.0F)) / 2.0F, y + 72.0F, 16.0F, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, Math.max(on, near)), alpha));
         this.gui.hits.add(new Hit(at, y, each, 84.0F, Kind.RUN, (Runnable)() -> this.pick(Colors.colors, wanted), 0));
      }

      y += 98.0F;
      if (this.picked != Colors.colors) {
         ClickGui.text(context, style.text, "Now: " + this.picked.getName(), x, y + 4.0F, 17.0F, ClickGui.fade(style.quiet, alpha));
         y += 20.0F;
      }

      this.square(context, x, y, w, alpha);
      float squareTop = y;
      this.gui.hits.add(new Hit(x - 6.0F, y - 6.0F, w + 12.0F, SQUARE + 12.0F, Kind.DRAG, (Runnable)() -> {
         this.pure = clamp((float)(this.gui.mx - x) / w);
         this.bright = 1.0F - clamp((float)(this.gui.my - squareTop) / SQUARE);
         this.give(Color.HSBtoRGB(this.hue, this.pure, this.bright));
      }, 0));
      y += SQUARE + 20.0F;

      for (int i = 0; i < 12; i++) {
         int a = Color.HSBtoRGB(i / 12.0F, 1.0F, 1.0F) & 0xFFFFFF | Math.round(255.0F * alpha) << 24;
         int b = Color.HSBtoRGB((i + 1) / 12.0F, 1.0F, 1.0F) & 0xFFFFFF | Math.round(255.0F * alpha) << 24;
         WHITE.blend(context, x + w * i / 12.0F, y, w / 12.0F + 0.4F, 16.0F, a, b);
      }

      float held = x + w * this.hue;
      ClickGui.dot(context, ClickGui.fade(new Color(0x101012), 0.8F * alpha), held, y + 8.0F, 12.0F);
      ClickGui.dot(context, ClickGui.fade(Color.WHITE, alpha), held, y + 8.0F, 11.0F);
      ClickGui.dot(context, ClickGui.fade(new Color(Color.HSBtoRGB(this.hue, 1.0F, 1.0F)), alpha), held, y + 8.0F, 8.0F);
      this.gui.hits.add(new Hit(x - 6.0F, y - 6.0F, w + 12.0F, 28.0F, Kind.DRAG, (Runnable)() -> {
         this.hue = Math.min(0.9999F, clamp((float)(this.gui.mx - x) / w));
         if (this.pure < 0.05F || this.bright < 0.05F) {
            // From black, white or grey a hue alone would change nothing.
            this.pure = Math.max(this.pure, 0.6F);
            this.bright = Math.max(this.bright, 0.6F);
         }

         this.give(Color.HSBtoRGB(this.hue, this.pure, this.bright));
      }, 0));
      y += 34.0F;
      boolean writes = this.hex != null;
      String code = "#" + (writes ? this.hex : String.format(Locale.ROOT, "%06X", now));
      ClickGui.rect(context, ClickGui.fade(writes ? style.accent : style.quiet, (writes ? 1.0F : 0.45F) * alpha), x - 1.0F, y - 1.0F, w + 2.0F, 42.0F, 12.0F);
      ClickGui.rect(context, ClickGui.fade(style.paper, alpha), x, y, w, 40.0F, 11.0F);
      ClickGui.dot(context, ClickGui.fade(new Color(now), alpha), x + 21.0F, y + 20.0F, 10.0F);
      ClickGui.text(context, style.text, code, x + 40.0F, y + 20.0F, 20.0F, ClickGui.fade(style.ink, alpha));
      if (writes && System.currentTimeMillis() / 500L % 2L == 0L) {
         ClickGui.rect(context, ClickGui.fade(style.accent, alpha), x + 42.0F + style.text.width(code, 20.0F), y + 11.0F, 1.5F, 18.0F, 0.0F);
      }

      String hint = writes ? "Six signs" : "Type or Ctrl V";
      ClickGui.text(context, style.text, hint, x + w - 14.0F - style.text.width(hint, 15.0F), y + 20.0F, 15.0F, ClickGui.fade(style.quiet, alpha));
      this.gui.hits.add(new Hit(x, y, w, 40.0F, Kind.RUN, (Runnable)() -> this.hex = "", 0));
      y += 54.0F;
      float half = (w - 12.0F) / 2.0F;
      this.button(context, "Surprise Me", x, y, half, true, alpha, this::surprise);
      this.button(context, "Swap", x + half + 12.0F, y, half, false, alpha, () -> {
         int first = Colors.colors.get(0);
         Colors.colors.set(0, Colors.colors.get(1));
         Colors.colors.set(1, first);
         this.shown = -1;
         this.wear();
      });
      y += 52.0F;
      this.button(context, Colors.active() ? "Back To Chrome" : "Turn Colors On", x, y, w, !Colors.active(), alpha, () -> {
         if (Colors.active()) {
            this.reset();
         } else {
            this.wear();
         }
      });
      Draw.pose(context).method_22909();
   }

   private void word(class_332 context, String word, float right, float y, float alpha, Runnable run) {
      MenuStyle style = this.gui.style;
      float w = style.text.width(word, 20.0F);
      boolean over = this.gui.mx >= right - w - 8.0F && this.gui.mx < right + 8.0F && this.gui.my >= y - 20.0F && this.gui.my < y + 20.0F;
      ClickGui.text(context, style.text, word, right - w, y, 20.0F, ClickGui.fade(over ? style.ink : style.quiet, alpha));
      this.gui.hits.add(new Hit(right - w - 8.0F, y - 20.0F, w + 16.0F, 40.0F, Kind.RUN, run, 0));
   }

   private void button(class_332 context, String name, float x, float y, float w, boolean strong, float alpha, Runnable run) {
      MenuStyle style = this.gui.style;
      boolean over = this.gui.mx >= x && this.gui.mx < x + w && this.gui.my >= y && this.gui.my < y + 42.0F;
      float near = this.gui.glide(List.of("button", name), over ? 1.0F : 0.0F, 22.0F);
      ClickGui.rect(context, strong ? ClickGui.fade(ClickGui.mix(style.accent, style.quiet, 0.3F * near), alpha) : ClickGui.fade(style.ink, (0.10F + 0.10F * near) * alpha), x, y - near, w, 42.0F, 12.0F);
      ClickGui.text(context, style.text, name, x + (w - style.text.width(name, 19.0F)) / 2.0F, y + 21.0F - near, 19.0F, ClickGui.fade(strong ? style.over() : style.ink, alpha));
      this.gui.hits.add(new Hit(x, y, w, 42.0F, Kind.RUN, run, 0));
   }

   /** Pure to the right, dark at the bottom. */
   private void square(class_332 context, float x, float y, float w, float alpha) {
      int across = 8;
      int down = 12;
      int seen = Math.round(255.0F * alpha) << 24;

      for (int i = 0; i < across; i++) {
         for (int j = 0; j < down; j++) {
            float s = (float)i / across;
            float s2 = (float)(i + 1) / across;
            float b = 1.0F - (float)j / down;
            float b2 = 1.0F - (float)(j + 1) / down;
            WHITE.corners(
               context, x + w * s, y + SQUARE * j / down, w / across + 0.4F, SQUARE / down + 0.4F,
               Color.HSBtoRGB(this.hue, s, b) & 0xFFFFFF | seen, Color.HSBtoRGB(this.hue, s2, b) & 0xFFFFFF | seen,
               Color.HSBtoRGB(this.hue, s2, b2) & 0xFFFFFF | seen, Color.HSBtoRGB(this.hue, s, b2) & 0xFFFFFF | seen
            );
         }
      }

      float px = x + w * this.pure;
      float py = y + SQUARE * (1.0F - this.bright);
      ClickGui.dot(context, ClickGui.fade(new Color(0x101012), 0.8F * alpha), px, py, 10.5F);
      ClickGui.dot(context, ClickGui.fade(Color.WHITE, alpha), px, py, 9.5F);
      ClickGui.dot(context, ClickGui.fade(new Color(Color.HSBtoRGB(this.hue, this.pure, this.bright)), alpha), px, py, 7.0F);
   }

   private static float clamp(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   /** Four that go together, never the same twice. */
   private void surprise() {
      float hue = this.random.nextFloat();
      float[] steps = {0.08F, 0.16F, 0.5F, -0.12F};
      float next = hue + steps[this.random.nextInt(steps.length)];
      float pure = 0.55F + 0.4F * this.random.nextFloat();
      Colors.wear(new int[]{
         Color.HSBtoRGB(hue, pure, 1.0F), Color.HSBtoRGB(next, pure * 0.9F, 0.92F), Color.HSBtoRGB(hue, 0.75F, 0.42F), Color.HSBtoRGB(hue, 0.4F, 0.05F)
      });
      this.shown = -1;
   }

   private void reset() {
      Colors.wear(null);

      for (Setting<?>[] group : GROUPS) {
         for (Setting<?> setting : group) {
            if (setting instanceof ColorSetting color) {
               color.reset();
            } else if (setting instanceof BooleanSetting value) {
               value.setValue(value.getOriginalValue());
            } else if (setting instanceof NumberSetting value) {
               value.setValue(value.getOriginalValue());
            } else if (setting instanceof ModeSetting<?> value) {
               value.setModeIndex(value.getOriginalValue());
            }
         }
      }

      Colors.colors.set(Colors.four());
      this.pick(Colors.colors, 0);
   }
}
