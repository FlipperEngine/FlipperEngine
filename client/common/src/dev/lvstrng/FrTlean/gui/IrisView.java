package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.modules.client.Theme;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import dev.lvstrng.FrTlean.cosmetics.Stage;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.List;
import java.util.Random;
import net.minecraft.class_332;

/**
 * The menu as one large eye. The modules of a section stand along the edge of the iris, each with fibres of its own that light up and grow while it is on.
 * The pupil tells what is under the mouse, and widens to hold the settings.
 */
final class IrisView {
   private static final float X = 816.0F;
   private static final float Y = ClickGui.HEIGHT / 2.0F;
   private static final float RIM = 495.0F;
   private static final float SMALL = 168.0F;
   private static final float LARGE = 334.0F;
   /** The angle between two modules, and how far the wheel goes for one. */
   private static final double STEP = Math.toRadians(9.2);
   private static final float TURN = 74.0F;
   /** How many modules there are above and below the middle one. */
   private static final int REACH = 5;
   private static final float EDGE = -100.0F;
   private static final float SECTION_TOP = 112.0F;
   private static final float SECTION_STEP = 68.0F;
   private static final int FIBRES = 1500;
   private static final int ROUND = 180;
   /** Angle, where it starts and ends, how much it leans, how thick and how bright it is. */
   private static final float[][] FIBRE = new float[FIBRES][];

   static {
      Random random = new Random(7L);

      for (int i = 0; i < FIBRES; i++) {
         FIBRE[i] = new float[]{
            (float)((i + random.nextDouble()) / FIBRES * 2.0 * Math.PI), random.nextFloat(), random.nextFloat(), random.nextFloat() - 0.5F, random.nextFloat(), random.nextFloat()
         };
      }
   }

   private final ClickGui gui;
   private final float[] quads = new float[FIBRES * 16];
   private final int[] colors = new int[FIBRES];
   private final float[] on = new float[2 * REACH + 5];
   private final float[] near = new float[2 * REACH + 5];
   private float middle;
   private float wide = SMALL;

   IrisView(ClickGui gui) {
      this.gui = gui;
   }

   /** Only the looks with the chrome eye have an iris to stand around. */
   static boolean fits(MenuStyle style) {
      return style == MenuStyle.CHROME_EYE || style == MenuStyle.THEMED;
   }

   /** @return whether the wheel moves the settings here, and not the modules */
   boolean overSettings() {
      return this.gui.opened != null && Math.hypot(this.gui.mx - X, this.gui.my - Y) < LARGE;
   }

   /** Brings a module the keyboard went to into sight. */
   void reveal(int at) {
      double first = at - 2 * REACH;
      this.gui.scrollTarget = Math.max(first * TURN, Math.min(at * TURN, this.gui.scrollTarget));
   }

   void draw(class_332 context, List<Module> modules, Module shown, float pane, float opening, float turned, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      int count = modules.size();
      double limit = Math.max(0, count - 1 - 2 * REACH) * TURN;
      gui.scrollTarget = Math.max(0.0, Math.min(limit, gui.scrollTarget));
      gui.scroll = Math.max(0.0, Math.min(limit, gui.scroll));
      // The place of the middle among the modules
      float middle = limit > 0.0 ? REACH + (float)(gui.scroll / TURN) : (count - 1) / 2.0F;
      float wide = SMALL + (LARGE - SMALL) * Math.max(pane, 1.0F - opening);

      double dx = gui.mx - X;
      double dy = gui.my - Y;
      int first = Math.round(middle) - REACH - 1;
      this.middle = middle;
      this.wide = wide;
      gui.hovered = this.under(modules);
      Module focus = gui.keyboard && gui.selected != null ? gui.selected : gui.hovered;
      gui.eye.focus(gui.dragging != null ? 0.72 : focus != null ? 0.86 : 1.06);
      gui.eye.update(gui.delta, dx / 620.0, dy / 380.0);

      for (int s = 0; s < this.on.length; s++) {
         int i = first + s;
         Module module = i >= 0 && i < count ? modules.get(i) : null;
         this.on[s] = module == null ? 0.0F : gui.glide(List.of("iris", module), module.isEnabled() ? 1.0F : 0.0F, 11.0F) * turned;
         this.near[s] = module == null ? 0.0F : gui.glide(List.of("iris near", module), module == focus || module == gui.opened ? 1.0F : 0.0F, 20.0F);
      }

      float lookX = (float)gui.eye.lookX() * 7.0F * (1.0F - pane);
      float lookY = (float)gui.eye.lookY() * 7.0F * (1.0F - pane);
      Color dark = style.dark() ? ClickGui.mix(style.paper, Color.BLACK, 0.55F) : style.paper;
      this.disc(context, X, Y, RIM, ClickGui.fade(dark, 0.94F * alpha));
      this.fibres(context, dark, first, middle, wide, lookX, lookY, opening, alpha);
      float inner = wide * (0.965F + 0.035F * gui.glide("iris pupil", focus != null ? 0.0F : 1.0F, 14.0F));
      this.disc(context, X + lookX, Y + lookY, inner, ClickGui.fade(style.dark() ? dark : style.paper, alpha));
      this.circle(context, X + lookX, Y + lookY, inner, 15.0F, ClickGui.fade(style.accent, 0.20F * alpha));
      this.circle(context, X + lookX, Y + lookY, inner, 3.4F, ClickGui.fade(ClickGui.mix(style.accent, style.ink, 0.35F), alpha));

      this.names(context, modules, first, middle, turned, alpha);
      this.sections(context, alpha);
      if (pane < 0.5F) {
         this.middle(context, modules, focus, X + lookX, Y + lookY, alpha * opening * (1.0F - pane * 2.0F));
      }

      if (shown != null && pane > 0.5F) {
         this.settings(context, shown, alpha * (pane * 2.0F - 1.0F));
      }
   }

   /** The module under the mouse: on its name or on its fibres. Asked again for every click, which can come before the next picture. */
   Module under(List<Module> modules) {
      ClickGui gui = this.gui;
      float middle = this.middle;
      int count = modules.size();
      double dx = gui.mx - X;
      double dy = gui.my - Y;
      double away = Math.hypot(dx, dy);
      int first = Math.round(middle) - REACH - 1;
      int under = -1;
      if (away > this.wide + 6.0F && away < RIM && dx < 0.0) {
         double place = Math.atan2(dy, -dx) / STEP;
         int at = Math.round((float)place + middle);
         under = Math.abs(place) < REACH + 0.6 && at >= 0 && at < count ? at : -1;
      }

      for (int i = first; i < first + 2 * REACH + 3; i++) {
         if (i >= 0 && i < count && Math.abs(i - middle) < REACH + 0.6F) {
            float[] label = this.place(modules.get(i), i - middle);
            if (gui.mx >= label[0] - 34.0F && gui.mx < label[1] + 20.0F && Math.abs(gui.my - label[2]) < 27.0F && away >= RIM) {
               under = i;
            }
         }
      }

      return under >= 0 ? modules.get(under) : null;
   }

   /** Left and right end of a module's name, how high it is, and its size. */
   private float[] place(Module module, float at) {
      float size = 26.0F;
      double angle = at * STEP;
      float right = X - (float)Math.cos(angle) * (RIM + 20.0F);
      return new float[]{right - this.gui.style.names.width(module.getName(), size), right, Y + (float)Math.sin(angle) * (RIM + 20.0F), size};
   }

   private static float seen(float at) {
      return Math.max(0.0F, Math.min(1.0F, (REACH + 0.75F - Math.abs(at)) * 2.0F));
   }

   private void names(class_332 context, List<Module> modules, int first, float middle, float turned, float alpha) {
      MenuStyle style = this.gui.style;
      if (modules.isEmpty()) {
         String none = "Nothing is called that";
         ClickGui.text(context, style.text, none, X - RIM - 26.0F - style.text.width(none, 20.0F), Y, 20.0F, ClickGui.fade(style.quiet, alpha));
      }

      for (int s = 0; s < this.on.length; s++) {
         int i = first + s;
         if (i < 0 || i >= modules.size() || seen(i - middle) <= 0.0F) {
            continue;
         }

         Module module = modules.get(i);
         float[] label = this.place(module, i - middle);
         float shown = alpha * turned * seen(i - middle);
         float push = (1.0F - turned) * 18.0F - this.near[s] * 7.0F;
         Color ink = ClickGui.mix(style.quiet, style.ink, 0.15F + 0.85F * Math.max(this.on[s], this.near[s]));
         UiFont font = this.on[s] > 0.5F ? style.names : style.text;
         float width = font.width(module.getName(), label[3]);
         ClickGui.text(context, font, module.getName(), label[1] - width + push, label[2], label[3], ClickGui.fade(ink, shown));
         double angle = (i - middle) * STEP;
         float dot = 2.5F + 2.5F * this.on[s] + 1.5F * this.near[s];
         ClickGui.dot(
            context, ClickGui.fade(ClickGui.mix(style.quiet, style.accent, this.on[s]), shown * (0.35F + 0.65F * this.on[s])),
            X - (float)Math.cos(angle) * (RIM + 1.0F), Y + (float)Math.sin(angle) * (RIM + 1.0F), dot
         );
         int key = module.getKey();
         if (key != -1 && key != 0) {
            String name = String.valueOf(KeyUtils.getKey(key));
            ClickGui.text(context, style.text, name, label[1] - width + push - 14.0F - style.text.width(name, 16.0F), label[2] + 1.0F, 16.0F, ClickGui.fade(style.quiet, 0.9F * shown));
         }
      }
   }

   private void sections(class_332 context, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      ClickGui.text(context, style.display, "FlipperEngine", EDGE, 8.0F, 25.0F, ClickGui.fade(style.ink, alpha));
      gui.newsButton(context, EDGE, 36.0F, alpha, true);
      gui.palette(context, EDGE + 128.0F, 36.0F, alpha, true);

      for (int i = 0; i < ClickGui.SECTIONS.length; i++) {
         float y = SECTION_TOP + (i + 0.5F) * SECTION_STEP;
         String name = ClickGui.SECTIONS[i].name();
         float wide = 58.0F + style.names.width(name, 20.0F);
         boolean here = i == gui.section && gui.search.isEmpty();
         boolean over = gui.mx >= EDGE - 12.0F && gui.mx < EDGE + wide && Math.abs(gui.my - y) < SECTION_STEP / 2.0F;
         float on = gui.glide(List.of("iris section", i), here ? 1.0F : 0.0F, 18.0F);
         float lit = Math.max(on, gui.glide(List.of("iris section over", i), over ? 0.8F : 0.0F, 24.0F));
         Color ink = ClickGui.fade(ClickGui.mix(style.quiet, style.ink, 0.15F + 0.85F * lit), alpha);
         ClickGui.icon(context, i, EDGE + 15.0F, y, 26.0F + 5.0F * on, ink);
         ClickGui.text(context, here ? style.names : style.text, name, EDGE + 42.0F + 4.0F * on, y, 20.0F, ink);
         gui.hits.add(new ClickGui.Hit(EDGE - 12.0F, y - SECTION_STEP / 2.0F, wide + 12.0F, SECTION_STEP, ClickGui.Kind.SECTION, null, i));
      }

      gui.searchBox(context, EDGE, ClickGui.HEIGHT - 46.0F, alpha);
   }

   private static void center(class_332 context, UiFont font, String line, float x, float y, float size, Color color) {
      ClickGui.text(context, font, line, x - font.width(line, size) / 2.0F, y, size, color);
   }

   /** What the pupil says while no settings are open. */
   private void middle(class_332 context, List<Module> modules, Module focus, float x, float y, float alpha) {
      MenuStyle style = this.gui.style;
      boolean searches = !this.gui.search.isEmpty();
      String title = focus != null ? focus.getName().toString() : searches ? "Search" : ClickGui.SECTIONS[this.gui.section].name();
      float size = Math.min(focus != null ? 26.0F : 34.0F, 34.0F * 264.0F / Math.max(1.0F, style.display.width(title, 34.0F)));
      Color quiet = ClickGui.fade(style.quiet, alpha);
      if (focus != null && focus.getDescription() != null && ClickGUI.showDescription.getValue()) {
         List<String> lines = ClickGui.wrap(style.text, focus.getDescription().toString(), 17.0F, 256.0F);
         int all = Math.min(5, lines.size());
         float top = y - all * 11.0F;
         center(context, style.display, title, x, top - 8.0F, size, ClickGui.fade(style.ink, alpha));

         for (int i = 0; i < all; i++) {
            String line = i == all - 1 && lines.size() > all ? ClickGui.fit(style.text, lines.get(i) + " " + lines.get(i + 1), 17.0F, 236.0F) : lines.get(i);
            center(context, style.text, line, x, top + 24.0F + i * 22.0F, 17.0F, quiet);
         }

         return;
      }

      center(context, style.display, title, x, y - 26.0F, size, ClickGui.fade(style.ink, alpha));
      if (focus == null) {
         long on = modules.stream().filter(Module::isEnabled).count();
         center(context, style.text, searches ? modules.size() + " found" : on + " of " + modules.size() + " on", x, y + 8.0F, 19.0F, ClickGui.fade(style.ink, 0.85F * alpha));
         center(context, style.text, "Left click: on or off", x, y + 46.0F, 16.0F, quiet);
         center(context, style.text, "Right click: settings", x, y + 68.0F, 16.0F, quiet);
         if (modules.size() > 2 * REACH + 1) {
            center(context, style.text, "Scroll: more", x, y + 90.0F, 16.0F, quiet);
         }
      }
   }

   private void settings(class_332 context, Module module, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      float before = gui.px;
      gui.px = X - ClickGui.PANE_WIDTH / 2.0F;
      String title = module.getName().toString();
      center(context, style.display, title, X, Y - 276.0F, Math.min(27.0F, 27.0F * 320.0F / style.display.width(title, 27.0F)), ClickGui.fade(style.ink, alpha));
      float from = Y - 244.0F;
      if (module.getDescription() != null) {
         for (String line : ClickGui.wrap(style.text, module.getDescription().toString(), 17.0F, 380.0F)) {
            center(context, style.text, line, X, from, 17.0F, ClickGui.fade(style.quiet, alpha));
            from += 21.0F;
         }
      }

      if (Stage.fits(module)) {
         gui.stage(context, module, from, alpha);
         from += ClickGui.STAGE + 10.0F;
      }

      float bottom = Y + 254.0F;
      float all = 0.0F;

      for (Setting<?> setting : module.getSettings()) {
         all += setting.isShown() ? gui.tall(setting) : 0.0F;
      }

      double limit = Math.max(0.0, all - (bottom - from));
      gui.paneScrollTarget = Math.max(0.0, Math.min(limit, gui.paneScrollTarget));
      gui.paneScroll = Math.max(0.0, Math.min(limit, gui.paneScroll));
      gui.scissor(gui.px - 12.0F, from, ClickGui.PANE_WIDTH + 26.0F, bottom - from);
      float y = from - (float)gui.paneScroll;

      for (Setting<?> setting : module.getSettings()) {
         if (setting.isShown()) {
            float h = gui.tall(setting);
            if (y + h > from && y < bottom) {
               gui.setting(context, module, setting, y, h, from, bottom, alpha);
            }

            y += h;
         }
      }

      Draw.clearScissor();
      if (limit > 0.0) {
         float bar = (bottom - from) * (bottom - from) / all;
         ClickGui.rect(context, ClickGui.fade(style.quiet, 0.6F * alpha), gui.px + ClickGui.PANE_WIDTH + 14.0F, from + (float)(gui.paneScroll / limit) * (bottom - from - bar), 3.0F, bar, 1.5F);
      }

      boolean over = Math.abs(gui.mx - X) < 60.0 && Math.abs(gui.my - (Y + 288.0F)) < 20.0;
      center(context, style.text, "Close", X, Y + 288.0F, 19.0F, ClickGui.fade(over ? style.ink : style.quiet, alpha));
      gui.hits.add(new ClickGui.Hit(X - 60.0F, Y + 268.0F, 120.0F, 40.0F, ClickGui.Kind.CLOSE, null, 0));
      gui.explain(context, gui.px - 18.0F, gui.px - 18.0F, alpha);
      gui.px = before;
   }

   // Shapes

   private void disc(class_332 context, float x, float y, float radius, Color color) {
      float[] xy = new float[ROUND * 2];

      for (int i = 0; i < ROUND; i++) {
         // The other way round the game would leave it out.
         double angle = -2.0 * Math.PI * i / ROUND;
         xy[i * 2] = x + (float)Math.cos(angle) * radius;
         xy[i * 2 + 1] = y + (float)Math.sin(angle) * radius;
      }

      Draw.fan(ClickGui.matrix(context), xy, ROUND, color);
      this.circle(context, x, y, radius, 3.0F, color);
   }

   /** A soft line around a middle. */
   private void circle(class_332 context, float x, float y, float radius, float thick, Color color) {
      float[] quad = new float[ROUND * 16];
      int[] tint = new int[ROUND];

      for (int i = 0; i < ROUND; i++) {
         double a = 2.0 * Math.PI * i / ROUND;
         double b = 2.0 * Math.PI * (i + 1) / ROUND;
         corner(quad, i * 16, x, y, a, radius - thick, 0.48F, 1.0F);
         corner(quad, i * 16 + 4, x, y, b, radius - thick, 0.52F, 1.0F);
         corner(quad, i * 16 + 8, x, y, b, radius + thick, 0.52F, 0.0F);
         corner(quad, i * 16 + 12, x, y, a, radius + thick, 0.48F, 0.0F);
         tint[i] = color.getRGB();
      }

      ClickGui.LINE.batch(context, quad, tint);
   }

   private static void corner(float[] to, int at, float x, float y, double angle, float radius, float u, float v) {
      to[at] = x + (float)Math.cos(angle) * radius;
      to[at + 1] = y + (float)Math.sin(angle) * radius;
      to[at + 2] = u;
      to[at + 3] = v;
   }

   private void fibres(class_332 context, Color dark, int first, float middle, float wide, float lookX, float lookY, float opening, float alpha) {
      MenuStyle style = this.gui.style;
      Color main = style.themed ? style.accent : Color.WHITE;
      Color second = style.themed ? ClickGui.mix(Theme.other(), main, 0.35F) : new Color(0xC3CAD6);
      Color dim = ClickGui.mix(style.quiet, style.ink, 0.35F);
      float room = RIM - 14.0F - wide;

      for (int i = 0; i < FIBRES; i++) {
         float[] f = FIBRE[i];
         // Counted from the left, downwards
         float at = (float)((f[0] - Math.PI) / STEP);
         float place = at + middle;
         int index = Math.round(place);
         int s = index - first;
         float lit = 0.0F;
         float near = 0.0F;
         if (s >= 0 && s < this.on.length && Math.abs(place - index) < 0.43F) {
            lit = this.on[s] * seen(at);
            near = this.near[s] * seen(at);
         }

         float start = wide + 2.0F + f[1] * 12.0F;
         float reach = 0.34F + 0.50F * f[2];
         float end = start + (room - 12.0F) * (reach + (0.70F + 0.28F * f[2] - reach) * Math.max(lit, near * 0.8F)) * (0.35F + 0.65F * opening);
         float shine = 0.09F + 0.21F * f[5] + near * 0.20F;
         shine += (0.30F + 0.65F * f[5] - shine) * lit;
         // Faint ones are dark instead of see-through: 1.21.1 leaves out whatever is nearly invisible, which would tear them.
         this.colors[i] = ClickGui.fade(ClickGui.mix(dark, ClickGui.mix(dim, f[4] > 0.6F ? second : main, Math.max(lit, near * 0.5F)), Math.min(1.0F, shine)), alpha).getRGB();
         // On the screen the angle runs downwards.
         double turn = f[0];
         float ax = X + lookX + (float)Math.cos(turn) * start;
         float ay = Y + lookY - (float)Math.sin(turn) * start;
         turn += f[3] * 0.035;
         float bx = X + (float)Math.cos(turn) * end;
         float by = Y - (float)Math.sin(turn) * end;
         float length = Math.max(1.0F, (float)Math.hypot(bx - ax, by - ay));
         float half = 1.5F + 1.5F * f[4] + 0.5F * lit;
         float nx = -(by - ay) / length * half;
         float ny = (bx - ax) / length * half;
         float[] q = this.quads;
         int o = i * 16;
         q[o] = ax + nx;
         q[o + 1] = ay + ny;
         q[o + 2] = 0.0F;
         q[o + 3] = 1.0F;
         q[o + 4] = bx + nx;
         q[o + 5] = by + ny;
         q[o + 6] = 1.0F;
         q[o + 7] = 1.0F;
         q[o + 8] = bx - nx;
         q[o + 9] = by - ny;
         q[o + 10] = 1.0F;
         q[o + 11] = 0.0F;
         q[o + 12] = ax - nx;
         q[o + 13] = ay - ny;
         q[o + 14] = 0.0F;
         q[o + 15] = 0.0F;
      }

      ClickGui.LINE.batch(context, this.quads, this.colors);
   }
}
