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
import net.minecraft.class_332;

/**
 * The menu as one large eye. The modules of a section stand along the edge of the iris, each with a part of it that lights up while it is on.
 * The pupil tells what is under the mouse, and widens to hold the settings.
 */
final class IrisView {
   private static final float X = 816.0F;
   private static final float Y = ClickGui.HEIGHT / 2.0F;
   private static final float RIM = 495.0F;
   private static final float SMALL = 168.0F;
   private static final float LARGE = 344.0F;
   /** The angle between two modules, and how far the wheel goes for one. */
   private static final double STEP = Math.toRadians(9.2);
   private static final float TURN = 74.0F;
   /** How many modules there are above and below the middle one. */
   private static final int REACH = 5;
   private static final float EDGE = -100.0F;
   private static final float SECTION_TOP = 112.0F;
   private static final float SECTION_STEP = 68.0F;
   private static final Picture IRIS = new Picture("gui/iris.png");
   private static final Picture VEINS = new Picture("gui/veins.png");
   /** Where the white of the eye has gone into the dark. */
   private static final float WHITE = 900.0F;
   private static final Color GOLD = new Color(0xD8C7A6);
   private static final Color SILVER = new Color(0xB4C0D2);
   /** The pink eye that goes with the flowers: the iris, around the pupil, what lights up, its shade, what is between the fibres, and their glow. */
   private static final Color[] PINK = {new Color(0xF08DB6), new Color(0xFFD3C4), new Color(0xFFC4DC), new Color(0x2C0A1B), new Color(0x7A2C50), new Color(0xFF6FA8)};
   private static final int ROUND = 360;

   private final ClickGui gui;
   private final float[] corners = new float[ROUND * 4 * 4 * 4];
   private final int[] colors = new int[ROUND * 4 * 4];
   private final float[] on = new float[2 * REACH + 5];
   private final float[] near = new float[2 * REACH + 5];
   private float middle;
   private float wide = SMALL;

   IrisView(ClickGui gui) {
      this.gui = gui;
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

      boolean still = ClickGui.still();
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
      if (!still) {
         // A pupil is never quite at rest.
         wide += (1.0F - pane) * (2.2F * (float)Math.sin(System.nanoTime() / 1.3E9) + 1.3F * (float)Math.sin(System.nanoTime() / 4.7E8));
      }

      float inner = wide * (0.965F + 0.035F * gui.glide("iris pupil", focus != null ? 0.0F : 1.0F, 14.0F));
      this.white(context, alpha);
      this.disc(context, X, Y, RIM - 3.0F, ClickGui.fade(pink(style) ? PINK[3] : Color.BLACK, alpha));
      this.iris(context, first, middle, inner - 3.0F, lookX, lookY, alpha);
      this.disc(context, X + lookX, Y + lookY, inner, ClickGui.fade(Color.BLACK, alpha));
      this.circle(context, X + lookX, Y + lookY, inner, 9.0F, ClickGui.fade(Color.BLACK, 0.75F * alpha));
      if (pane > 0.0F) {
         this.circle(context, X + lookX, Y + lookY, inner - 5.0F, 2.6F, ClickGui.fade(style.pupil().accent, 0.85F * pane * alpha));
      }

      this.shine(context, inner, lookX, lookY, alpha * opening);

      this.names(context, modules, first, middle, turned, alpha);
      this.sections(context, alpha);
      gui.style = style.pupil();
      if (pane < 0.5F) {
         this.middle(context, modules, focus, X + lookX, Y + lookY, alpha * opening * (1.0F - pane * 2.0F));
      }

      if (shown != null && pane > 0.5F) {
         this.settings(context, shown, alpha * (pane * 2.0F - 1.0F));
      }

      gui.style = style;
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

      from += 8.0F;
      this.power(context, module, from, alpha);
      from += 50.0F;
      if (Stage.fits(module)) {
         gui.stage(context, module, from, alpha);
         from += ClickGui.STAGE + 10.0F;
      }

      float bottom = Y + 258.0F;
      float all = 16.0F;

      for (Setting<?> setting : module.getSettings()) {
         all += setting.isShown() ? gui.tall(setting) : 0.0F;
      }

      double limit = Math.max(0.0, all - (bottom - from));
      gui.paneScrollTarget = Math.max(0.0, Math.min(limit, gui.paneScrollTarget));
      gui.paneScroll = Math.max(0.0, Math.min(limit, gui.paneScroll));
      gui.scissor(gui.px - 18.0F, from, ClickGui.PANE_WIDTH + 36.0F, bottom - from);
      float y = from + 8.0F - (float)gui.paneScroll;
      boolean line = false;

      for (Setting<?> setting : module.getSettings()) {
         if (setting.isShown()) {
            float h = gui.tall(setting);
            if (y + h > from && y < bottom) {
               boolean on = Math.abs(gui.mx - X) < ClickGui.PANE_WIDTH / 2.0F + 14.0F && gui.my >= Math.max(from, y) && gui.my < Math.min(bottom, y + h);
               float lit = gui.glide(List.of("iris row", setting), on ? 1.0F : 0.0F, 24.0F);
               if (line) {
                  ClickGui.rect(context, ClickGui.fade(style.ink, 0.12F * alpha), gui.px, y - 0.5F, ClickGui.PANE_WIDTH, 1.0F, 0.0F);
               }

               ClickGui.rect(context, ClickGui.fade(style.ink, 0.11F * lit * alpha), gui.px - 14.0F, y + 1.0F, ClickGui.PANE_WIDTH + 28.0F, h - 2.0F, 12.0F);
               gui.setting(context, module, setting, y, h, from, bottom, alpha);
            }

            line = true;
            y += h;
         }
      }

      if (limit > 0.0) {
         this.dusk(context, from, 26.0F * (float)Math.min(1.0, gui.paneScroll / 26.0), alpha);
         this.dusk(context, bottom, -26.0F * (float)Math.min(1.0, (limit - gui.paneScroll) / 26.0), alpha);
      }

      Draw.clearScissor();
      if (limit > 0.0) {
         // How far down it is, along the edge of the pupil
         float part = (bottom - from) / all;
         float at = (float)(gui.paneScroll / limit) * (1.0F - part);
         this.arc(context, X, Y, LARGE - 22.0F, 3.0F, -0.62, 0.62, ClickGui.fade(style.quiet, 0.35F * alpha));
         this.arc(context, X, Y, LARGE - 22.0F, 4.5F, -0.62 + 1.24 * at, -0.62 + 1.24 * (at + part), ClickGui.fade(style.accent, alpha));
      }

      boolean over = Math.abs(gui.mx - X) < 60.0 && Math.abs(gui.my - (Y + 288.0F)) < 20.0;
      center(context, style.text, "Close", X, Y + 288.0F, 19.0F, ClickGui.fade(over ? style.ink : style.quiet, alpha));
      gui.hits.add(new ClickGui.Hit(X - 60.0F, Y + 268.0F, 120.0F, 40.0F, ClickGui.Kind.CLOSE, null, 0));
      gui.explain(context, gui.px - 18.0F, gui.px - 18.0F, alpha);
      gui.px = before;
   }

   /** The switch of the module itself, so that it need not be looked for outside. */
   private void power(class_332 context, Module module, float y, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      float w = 116.0F;
      float on = gui.glide(List.of("iris power", module), module.isEnabled() ? 1.0F : 0.0F, 18.0F);
      boolean over = Math.abs(gui.mx - X) < w / 2.0F && gui.my >= y && gui.my < y + 38.0F;
      float lit = gui.glide("iris power over", over ? 1.0F : 0.0F, 24.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.quiet, style.accent, on), (0.45F + 0.55F * Math.max(on, lit)) * alpha), X - w / 2.0F, y, w, 38.0F, 19.0F);
      ClickGui.rect(context, ClickGui.fade(Color.BLACK, (1.0F - on) * alpha), X - w / 2.0F + 1.5F, y + 1.5F, w - 3.0F, 35.0F, 17.5F);
      Color ink = ClickGui.mix(style.ink, style.over(), on);
      gui.eyeSwitch(context, X - 43.0F, y + 19.0F, 34.0F, on, ink, alpha);
      ClickGui.text(context, style.names, module.isEnabled() ? "On" : "Off", X + 6.0F, y + 19.0F, 20.0F, ClickGui.fade(ink, alpha));
      gui.hits.add(new ClickGui.Hit(X - w / 2.0F, y, w, 38.0F, ClickGui.Kind.RUN, (Runnable)() -> gui.toggle(module), 0));
   }

   /** What goes out of sight goes into the black: from this height so far down, or up. */
   private void dusk(class_332 context, float y, float tall, float alpha) {
      if (Math.abs(tall) > 1.0F) {
         float left = this.gui.px - 18.0F;
         float right = left + ClickGui.PANE_WIDTH + 36.0F;
         int black = ClickGui.fade(Color.BLACK, alpha).getRGB();
         float top = Math.min(y, y + tall);
         float under = Math.max(y, y + tall);
         int a = tall > 0.0F ? black : 0;
         int b = tall > 0.0F ? 0 : black;
         float[] quad = {left, under, 0.5F, 0.5F, right, under, 0.5F, 0.5F, right, top, 0.5F, 0.5F, left, top, 0.5F, 0.5F};
         ClickGui.LINE.corners(context, quad, new int[]{b, b, a, a}, 4, false);
      }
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
      this.arc(context, x, y, radius, thick, 0.0, 2.0 * Math.PI, color);
   }

   private void arc(class_332 context, float x, float y, float radius, float thick, double from, double to, Color color) {
      int parts = Math.max(2, (int)Math.ceil((to - from) / 2.0 / Math.PI * ROUND));
      float[] quad = new float[parts * 16];
      int[] tint = new int[parts];

      for (int i = 0; i < parts; i++) {
         double a = from + (to - from) * i / parts;
         double b = from + (to - from) * (i + 1) / parts;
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

   /** One corner of what goes around the eye. */
   private int put(int n, float x, float y, float u, float v, int color) {
      this.corners[n * 4] = x;
      this.corners[n * 4 + 1] = y;
      this.corners[n * 4 + 2] = u;
      this.corners[n * 4 + 3] = v;
      this.colors[n] = color;
      return n + 1;
   }

   private static int light(Color color, float strength) {
      return 0xFF000000
         | Math.round(Math.min(255.0F, color.getRed() * strength)) << 16
         | Math.round(Math.min(255.0F, color.getGreen() * strength)) << 8
         | Math.round(Math.min(255.0F, color.getBlue() * strength));
   }

   private static float smooth(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }

   /** The white of the eye. It is in the shade, so that names can be read on it. */
   private void white(class_332 context, float alpha) {
      MenuStyle style = this.gui.style;
      boolean dark = style.dark();
      Color lit = dark ? ClickGui.mix(new Color(0x3C3E45), style.accent, style.themed ? 0.10F : 0.0F) : ClickGui.mix(Color.WHITE, style.paper, 0.4F);
      Color shade = pink(style) ? PINK[3] : Color.BLACK;
      float[] at = {RIM - 6.0F, RIM + (dark ? 30.0F : 15.0F), RIM + (dark ? 190.0F : 60.0F), WHITE};
      int[] tint = {
         ClickGui.fade(shade, alpha).getRGB(), ClickGui.fade(ClickGui.mix(shade, lit, dark ? 0.78F : 0.90F), 0.96F * alpha).getRGB(), ClickGui.fade(lit, 0.90F * alpha).getRGB(),
         ClickGui.fade(dark ? ClickGui.mix(lit, Color.BLACK, 0.7F) : lit, 0.0F).getRGB()
      };
      int n = 0;

      for (int i = 0; i < ROUND; i += 2) {
         double a = 2.0 * Math.PI * i / ROUND;
         double b = 2.0 * Math.PI * (i + 2) / ROUND;

         for (int band = 0; band < 3; band++) {
            n = this.around(n, a, b, at[band], at[band + 1], 0.5F, 0.5F, 0.5F, 0.5F, tint[band], tint[band], tint[band + 1], tint[band + 1]);
         }
      }

      ClickGui.LINE.corners(context, this.corners, this.colors, n, false);
      if (dark) {
         n = 0;
         int red = light(new Color(0x36131A), alpha);

         for (int i = 0; i < ROUND; i += 2) {
            float u = i % (ROUND / 2) / (ROUND / 2.0F);
            float far = u + 4.0F / ROUND;
            n = this.around(n, 2.0 * Math.PI * i / ROUND, 2.0 * Math.PI * (i + 2) / ROUND, RIM + 6.0F, RIM + 200.0F, u, far, 0.0F, 0.62F, 0xFF000000, 0xFF000000, red, red);
            n = this.around(n, 2.0 * Math.PI * i / ROUND, 2.0 * Math.PI * (i + 2) / ROUND, RIM + 200.0F, WHITE - 60.0F, u, far, 0.62F, 1.0F, red, red, 0xFF000000, 0xFF000000);
         }

         VEINS.corners(context, this.corners, this.colors, n, true);
      }
   }

   private int around(int n, double a, double b, float in, float out, float u, float far, float v, float under, int inA, int inB, int outA, int outB) {
      float ca = (float)Math.cos(a);
      float sa = (float)Math.sin(a);
      float cb = (float)Math.cos(b);
      float sb = (float)Math.sin(b);
      n = this.put(n, X + ca * in, Y + sa * in, u, v, inA);
      n = this.put(n, X + cb * in, Y + sb * in, far, v, inB);
      n = this.put(n, X + cb * out, Y + sb * out, far, under, outB);
      return this.put(n, X + ca * out, Y + sa * out, u, under, outA);
   }

   private static boolean pink(MenuStyle style) {
      return style == MenuStyle.ANIME_FLOWERS && !style.themed;
   }

   /** How much of its module's light a place of the iris has; at runs downwards from the left in steps of a module. */
   private float glow(float at, int first, float middle) {
      float place = at + middle;
      int index = Math.round(place);
      int s = index - first;
      if (s < 0 || s >= this.on.length) {
         return 0.0F;
      }

      float part = smooth((0.5F - Math.abs(place - index)) / 0.16F) * seen(at);
      return Math.max(this.on[s], this.near[s] * 0.32F) * part;
   }

   /** The iris is one unrolled picture, stretched between the pupil and the white: it folds together by itself when the pupil widens. */
   private void iris(class_332 context, int first, float middle, float wide, float lookX, float lookY, float alpha) {
      MenuStyle style = this.gui.style;
      Color main = style.themed ? style.accent : pink(style) ? PINK[0] : SILVER;
      Color heart = style.themed ? ClickGui.mix(Theme.other(), GOLD, 0.25F) : pink(style) ? PINK[1] : GOLD;
      Color lit = style.themed ? ClickGui.mix(style.accent, Color.WHITE, 0.12F) : pink(style) ? PINK[2] : Color.WHITE;
      Color[] tint = {heart, ClickGui.mix(heart, main, 0.55F), main, main};
      float[] v = {0.0F, 0.30F, 0.70F, 1.0F};

      // The pink eye is a light one: all of it glows a little, and what is between its fibres is pink too.
      boolean pink = pink(style);

      for (int pass = 0; pass < (pink ? 3 : 2); pass++) {
         int n = 0;

         for (int i = 0; i < ROUND; i++) {
            float[] shade = new float[2];
            float[] glow = new float[2];

            for (int side = 0; side < 2; side++) {
               double angle = 2.0 * Math.PI * (i + side) / ROUND;
               // The lid throws its shadow from above; the light falls in at the top right and gathers on the other side.
               float up = Math.max(0.0F, (float)-Math.sin(angle));
               shade[side] = (0.50F + 0.16F * (float)Math.cos(angle - 2.45)) * (1.0F - 0.42F * up * up);
               glow[side] = this.glow((float)((Math.PI - angle) / STEP), first, middle);
            }

            if (pass == 1 && !pink && glow[0] <= 0.0F && glow[1] <= 0.0F) {
               continue;
            }

            float u = i % (ROUND / 2) / (ROUND / 2.0F);
            float far = u + 2.0F / ROUND;

            for (int band = 0; band < 3; band++) {
               int[] color = new int[4];

               for (int c = 0; c < 4; c++) {
                  int side = c == 0 || c == 3 ? 0 : 1;
                  int ring = c < 2 ? band : band + 1;
                  color[c] = pass == 0
                     ? ClickGui.fade(new Color(light(tint[ring], shade[side] * (1.0F - 0.25F * glow[side]))), alpha).getRGB()
                     : pass == 2 ? light(PINK[4], shade[side] * (ring == 3 ? 0.35F : 1.0F) * alpha)
                     : pink ? light(ClickGui.mix(ring == 0 ? PINK[1] : PINK[5], lit, glow[side]), Math.max(shade[side] * 0.95F, glow[side]) * alpha)
                     : light(ring == 0 ? ClickGui.mix(lit, heart, 0.5F) : lit, glow[side] * 0.88F * alpha);
               }

               for (int c = 0; c < 4; c++) {
                  double angle = 2.0 * Math.PI * (i + (c == 0 || c == 3 ? 0 : 1)) / ROUND;
                  float down = v[c < 2 ? band : band + 1];
                  float radius = wide + (RIM - wide) * down;
                  n = this.put(
                     n, X + lookX * (1.0F - down) + (float)Math.cos(angle) * radius, Y + lookY * (1.0F - down) + (float)Math.sin(angle) * radius, pass == 2 ? 0.5F : c == 0 || c == 3 ? u : far, pass == 2 ? 0.5F : down, color[c]
                  );
               }
            }
         }

         (pass == 2 ? ClickGui.LINE : IRIS).corners(context, this.corners, this.colors, n, pass > 0);
      }
   }

   /** The window the light comes from, on the wet front of the eye. It moves against the look, as it lies nearer. */
   private void shine(class_332 context, float wide, float lookX, float lookY, float alpha) {
      float room = RIM - wide;
      this.pane(context, wide + room * 0.30F, wide + room * 0.74F, -0.98, -0.80, -lookX, -lookY, 0.50F * alpha);
      this.pane(context, wide + room * 0.30F, wide + room * 0.74F, -0.77, -0.52, -lookX, -lookY, 0.60F * alpha);
      this.pane(context, RIM - 40.0F, RIM - 14.0F, 0.45, 1.15, -lookX, -lookY, 0.13F * alpha);
   }

   private void pane(class_332 context, float in, float out, double from, double to, float x, float y, float strength) {
      int across = 10;
      int down = 6;
      int n = 0;

      for (int i = 0; i < across; i++) {
         for (int j = 0; j < down; j++) {
            for (int c = 0; c < 4; c++) {
               float s = (i + (c == 0 || c == 3 ? 0 : 1)) / (float)across;
               float t = (j + (c < 2 ? 0 : 1)) / (float)down;
               double angle = from + (to - from) * s;
               float radius = in + (out - in) * t;
               float soft = smooth(Math.min(s, 1.0F - s) * 7.0F) * smooth(Math.min(t, 1.0F - t) * 5.0F) * (0.55F + 0.45F * t);
               n = this.put(n, X + x + (float)Math.cos(angle) * radius, Y + y + (float)Math.sin(angle) * radius, 0.5F, 0.5F, light(Color.WHITE, strength * soft));
            }
         }
      }

      ClickGui.LINE.corners(context, this.corners, this.colors, n, true);
   }
}
