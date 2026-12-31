package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.cosmetics.Stage;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.class_332;

/**
 * The menu as columns. They hang from a rail with the eye on it and slide down one after the other. The settings of a module open right under its name:
 * its column grows wide enough for them and the others make room.
 */
final class SlideView {
   private static final float RAIL = 98.0F;
   private static final float GAP = 8.0F;
   private static final float HEAD = 44.0F;
   private static final float ROW = 34.0F;
   private static final float PAD = 14.0F;
   private static final float OPEN = ClickGui.PANE_WIDTH + 2.0F * PAD;
   private final ClickGui gui;
   private final Panel[] panels = new Panel[ClickGui.SECTIONS.length];
   private Module open;
   /** The column the open module is in; one module can be in two. */
   private int where;
   /** Until its settings are all there, the column keeps them in view. */
   private boolean follow;
   private long begun;
   private boolean away = true;
   private boolean interested;

   /** One column, on springs that swing a little past their place. */
   private static final class Panel {
      boolean shut;
      double drop;
      double dropSpeed;
      double fold;
      double foldSpeed;
      double scroll;
      double target;
      float x;
      float w;
   }

   SlideView(ClickGui gui) {
      this.gui = gui;

      for (int i = 0; i < this.panels.length; i++) {
         this.panels[i] = new Panel();
      }
   }

   private static double[] swing(double at, double speed, double goal, double delta) {
      if (ClickGui.still()) {
         return new double[]{goal, 0.0};
      }

      delta *= ClickGui.pace();

      for (int i = 0; i < 4; i++) {
         speed += ((goal - at) * 260.0 - speed * 24.0) * delta / 4.0;
         at += speed * delta / 4.0;
      }

      return new double[]{at, speed};
   }

   /** The columns are not on the screen, or the screen is new: next time they slide down again. */
   void leave() {
      this.away = true;
   }

   boolean interested() {
      return this.interested;
   }

   void wheel(double by) {
      for (Panel panel : this.panels) {
         if (this.gui.mx >= panel.x && this.gui.mx < panel.x + panel.w) {
            panel.target -= by;
            this.follow = false;
         }
      }
   }

   private List<Module> modules(int section) {
      String wanted = this.gui.search.trim().toLowerCase(Locale.ROOT);
      List<Module> result = new ArrayList<>();

      for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
         if (ClickGui.belongs(module, ClickGui.SECTIONS[section].category()) && module.getName().toString().toLowerCase(Locale.ROOT).contains(wanted)) {
            result.add(module);
         }
      }

      return result;
   }

   private int columnOf(Module module) {
      int first = 0;

      for (int i = this.panels.length - 1; i >= 0; i--) {
         if (ClickGui.belongs(module, ClickGui.SECTIONS[i].category())) {
            first = i;
            if (this.gui.mx >= this.panels[i].x && this.gui.mx < this.panels[i].x + this.panels[i].w) {
               return i;
            }
         }
      }

      return first;
   }

   void draw(class_332 context, float alpha) {
      long now = System.currentTimeMillis();
      if (this.away) {
         this.away = false;
         this.begun = now;

         for (Panel panel : this.panels) {
            panel.drop = panel.fold = panel.dropSpeed = panel.foldSpeed = 0.0;
         }
      }

      if (this.gui.opened != this.open) {
         this.open = this.gui.opened;
         if (this.open != null) {
            this.where = this.columnOf(this.open);
            this.panels[this.where].shut = false;
            this.follow = true;
         }
      }

      MenuStyle style = this.gui.style;
      float total = Math.min(this.gui.width - 40.0F, 1408.0F);
      float start = (ClickGui.WIDTH - total) / 2.0F;
      this.interested = false;
      ClickGui.LINE.draw(context, start, RAIL - 2.0F, total, 4.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, 0.7F * alpha).getRGB());
      this.columns(context, start, total, alpha, now);
      this.gui.top(context, start, total, alpha, "Left click: on or off      Right click: settings      Click a title: roll it up");
   }

   private void columns(class_332 context, float start, float total, float alpha, long now) {
      int count = this.panels.length;
      float[] wide = new float[count];
      float sum = 0.0F;

      for (int i = 0; i < count; i++) {
         wide[i] = this.gui.glide(List.of("wide", i), this.open != null && this.where == i ? 1.0F : 0.0F, 15.0F);
         sum += wide[i];
      }

      float room = total - GAP * (count - 1);
      float narrow = (room - OPEN * sum) / (count - sum);
      float x = start;

      for (int i = 0; i < count; i++) {
         Panel panel = this.panels[i];
         panel.x = x;
         panel.w = narrow + (OPEN - narrow) * wide[i];
         x += panel.w + GAP;
         double late = (now - this.begun) * ClickGui.pace() - i * 38.0;
         double[] moved = swing(panel.drop, panel.dropSpeed, late > 0.0 || ClickGui.still() ? 1.0 : 0.0, this.gui.delta);
         panel.drop = moved[0];
         panel.dropSpeed = moved[1];
         boolean unrolled = (!panel.shut || !this.gui.search.isEmpty()) && (late > 90.0 || ClickGui.still());
         moved = swing(panel.fold, panel.foldSpeed, unrolled ? 1.0 : 0.0, this.gui.delta);
         panel.fold = moved[0];
         panel.foldSpeed = moved[1];
         this.column(context, i, panel, alpha);
      }
   }

   private float inside(Module module) {
      float tall = 12.0F;
      if (module.getDescription() != null) {
         tall += ClickGui.wrap(this.gui.style.text, module.getDescription().toString(), 17.0F, ClickGui.PANE_WIDTH).size() * 21.0F + 6.0F;
      }

      if (Stage.fits(module)) {
         tall += ClickGui.STAGE + 10.0F;
      }

      for (Setting<?> setting : module.getSettings()) {
         if (setting.isShown()) {
            tall += this.gui.tall(setting);
         }
      }

      return tall + 8.0F;
   }

   private void column(class_332 context, int index, Panel panel, float alpha) {
      MenuStyle style = this.gui.style;
      List<Module> modules = this.modules(index);
      boolean searches = !this.gui.search.isEmpty();
      float seen = alpha * this.gui.glide(List.of("found", index), searches && modules.isEmpty() ? 0.35F : 1.0F, 16.0F) * (float)Math.max(0.0, Math.min(1.0, panel.drop * 1.6));
      float x = panel.x;
      float w = panel.w;
      float end = this.gui.lowest();
      float y = RAIL + 13.0F - (float)(1.0 - panel.drop) * (HEAD + 60.0F);
      float[] opened = new float[modules.size()];
      float all = 5.0F;

      for (int i = 0; i < modules.size(); i++) {
         Module module = modules.get(i);
         float slid = this.gui.glide(List.of(module, "slid", index), module == this.open && this.where == index ? 1.0F : 0.0F, 15.0F);
         opened[i] = slid <= 0.0F ? 0.0F : slid * this.inside(module);
         if (module == this.open && this.where == index && this.follow) {
            // Its name goes to the top when there is no room for all of it below.
            float most = end - RAIL - 13.0F - HEAD;
            if (all - panel.target + ROW + opened[i] > most) {
               panel.target = all - 5.0F;
            }

            this.follow = slid < 1.0F;
         }

         all += ROW + opened[i];
      }

      all += 5.0F;
      float body = Math.min(all, end - RAIL - 13.0F - HEAD);
      double limit = Math.max(0.0, all - body);
      panel.target = Math.max(0.0, Math.min(limit, panel.target));
      panel.scroll += (panel.target - panel.scroll) * (1.0 - Math.exp(-20.0F * this.gui.delta));
      panel.scroll = Math.max(0.0, Math.min(limit, panel.scroll));
      body *= (float)Math.max(0.0, panel.fold);
      // Nothing is seen above the rail it comes from.
      this.gui.scissor(x - 6.0F, RAIL, w + 12.0F, end - RAIL + 12.0F);
      for (int side = 0; side < 2; side++) {
         ClickGui.rect(context, ClickGui.fade(style.accent, 0.4F * seen), side == 0 ? x + 20.0F : x + w - 21.5F, RAIL, 1.5F, Math.max(0.0F, y - RAIL), 0.0F);
      }

      boolean overHead = this.gui.mx >= x && this.gui.mx < x + w && this.gui.my >= Math.max(RAIL, y) && this.gui.my < y + HEAD;
      float lit = this.gui.glide(List.of("head", index), overHead ? 1.0F : 0.0F, 22.0F);
      ClickGui.rect(context, ClickGui.fade(style.accent, (0.18F + 0.2F * lit) * seen), x - 1.0F, y - 1.0F, w + 2.0F, HEAD + body + 2.0F, 13.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.paper, style.accent, 0.05F), (style.dark() ? 0.95F : 1.0F) * seen), x, y, w, HEAD + body, 12.0F);
      this.head(context, index, panel, x, y, w, lit, seen);
      if (overHead) {
         this.interested = true;
      }

      if (panel.drop > 0.5) {
         this.gui.hits.add(new ClickGui.Hit(x, Math.max(RAIL, y), w, HEAD, ClickGui.Kind.RUN, (Runnable)() -> panel.shut = !panel.shut, 0));
      }

      Draw.clearScissor();
      if (body > 1.0F) {
         float from = y + HEAD;
         this.rows(context, index, panel, modules, opened, from, Math.min(from + body, end), seen);
         if (limit > 0.0 && panel.fold > 0.9) {
            float bar = Math.max(24.0F, body * body / all);
            ClickGui.rect(context, ClickGui.fade(style.quiet, 0.55F * seen), x + w - 4.0F, from + 3.0F + (float)(panel.scroll / limit) * (body - bar - 12.0F), 2.0F, bar, 1.0F);
         }
      }
   }

   private void head(class_332 context, int index, Panel panel, float x, float y, float w, float lit, float alpha) {
      MenuStyle style = this.gui.style;
      ClickGui.Section section = ClickGui.SECTIONS[index];
      float middle = y + HEAD / 2.0F;
      int on = this.gui.on(section.category());
      float some = this.gui.glide(List.of("some", index), on > 0 ? 1.0F : 0.0F, 16.0F);
      ClickGui.icon(context, index, x + 21.0F, middle, 23.0F, ClickGui.fade(ClickGui.mix(style.ink, style.accent, some), alpha));
      float right = x + w - 14.0F;
      float turn = (float)Math.max(0.0, Math.min(1.0, panel.fold)) * 2.0F - 1.0F;
      ClickGui.stroke(context, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, lit), alpha), new float[]{right - 10.0F, middle + 2.5F * turn, right - 5.0F, middle - 2.5F * turn, right, middle + 2.5F * turn}, 3, 1.8F, 1.8F);
      right -= 18.0F;
      if (on > 0) {
         String count = String.valueOf(on);
         float wide = style.text.width(count, 15.0F);
         ClickGui.text(context, style.text, count, right - wide, middle, 15.0F, ClickGui.fade(style.accent, alpha));
         right -= wide + 8.0F;
      }

      ClickGui.text(context, style.names, ClickGui.fit(style.names, section.name(), 19.0F, right - x - 39.0F), x + 39.0F, middle, 19.0F, ClickGui.fade(style.ink, alpha));
      ClickGui.LINE.draw(context, x + 6.0F, y + HEAD - 2.0F, w - 12.0F, 3.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, (0.25F + 0.55F * some) * alpha).getRGB());
   }

   private void rows(class_332 context, int index, Panel panel, List<Module> modules, float[] opened, float from, float to, float alpha) {
      float y = from + 5.0F - (float)panel.scroll;
      from = Math.max(from, RAIL);
      if (to <= from) {
         return;
      }

      this.gui.scissor(panel.x, from, panel.w, to - from);

      for (int i = 0; i < modules.size(); i++) {
         Module module = modules.get(i);
         if (y + ROW > from && y < to) {
            this.row(context, module, panel.x, y, panel.w, from, to, opened[i] > 0.0F, alpha);
         }

         y += ROW;
         if (opened[i] > 0.0F && y + opened[i] > from && y < to) {
            this.settings(context, module, panel, y, Math.max(from, y), Math.min(to, y + opened[i]), alpha);
            this.gui.scissor(panel.x, from, panel.w, to - from);
         }

         y += opened[i];
      }

      Draw.clearScissor();
   }

   private void row(class_332 context, Module module, float x, float y, float w, float from, float to, boolean open, float alpha) {
      MenuStyle style = this.gui.style;
      float top = Math.max(from, y);
      float bottom = Math.min(to, y + ROW);
      boolean over = this.gui.mx >= x && this.gui.mx < x + w && this.gui.my >= top && this.gui.my < bottom;
      if (over) {
         this.gui.hovered = module;
         this.interested = true;
      }

      float on = this.gui.glide(module, module.isEnabled() ? 1.0F : 0.0F, 18.0F);
      float near = this.gui.glide(List.of(module, "near", x > 0.0F ? "" : "l"), over ? 1.0F : 0.0F, 28.0F);
      float middle = y + ROW / 2.0F;
      ClickGui.rect(context, ClickGui.fade(style.accent, (0.17F * on + 0.08F * near) * alpha), x + 5.0F, y + 2.0F, w - 10.0F, ROW - 4.0F, 8.0F);
      // The light on the left grows from the middle when it goes on.
      ClickGui.rect(context, ClickGui.fade(style.accent, on * alpha), x + 5.0F, middle - 9.0F * on, 3.0F, 18.0F * on, 1.5F);
      float right = x + w - 12.0F;
      float eye = Math.max(on, Math.max(near * 0.8F, open ? 0.8F : 0.0F));
      if (eye > 0.02F) {
         this.gui.eyeSwitch(context, right - 24.0F, middle, 24.0F, on, on > 0.5F ? style.accent : style.quiet, alpha * eye);
      }

      right -= 30.0F * eye;
      int key = module.getKey();
      if (key != -1 && key != 0) {
         String name = ClickGui.fit(style.text, String.valueOf(KeyUtils.getKey(key)), 13.0F, 46.0F);
         float wide = style.text.width(name, 13.0F);
         ClickGui.rect(context, ClickGui.fade(style.ink, 0.12F * alpha), right - wide - 10.0F, middle - 10.0F, wide + 10.0F, 20.0F, 6.0F);
         ClickGui.text(context, style.text, name, right - wide - 5.0F, middle, 13.0F, ClickGui.fade(style.ink, alpha));
         right -= wide + 16.0F;
      }

      float at = x + 14.0F + 3.0F * on + 2.0F * near;
      Color ink = ClickGui.mix(ClickGui.mix(style.quiet, style.ink, 0.45F), style.ink, Math.max(on, near));
      ClickGui.text(context, style.text, ClickGui.fit(style.text, module.getName(), 17.0F, right - at), at, middle, 17.0F, ClickGui.fade(ink, alpha));
      if (bottom > top) {
         this.gui.hits.add(new ClickGui.Hit(x, top, w, bottom - top, ClickGui.Kind.MODULE, module, 0));
      }
   }

   private void settings(class_332 context, Module module, Panel panel, float y, float from, float to, float alpha) {
      MenuStyle style = this.gui.style;
      if (to <= from) {
         return;
      }

      // Drawn as wide as it will be, and uncovered by the column as it grows.
      this.gui.scissor(panel.x, from, panel.w, to - from);
      this.gui.within = new float[]{panel.x, from, panel.w, to - from};
      ClickGui.rect(context, ClickGui.fade(style.ink, 0.045F * alpha), panel.x + 5.0F, y, panel.w - 10.0F, this.inside(module) - 4.0F, 9.0F);
      float before = this.gui.px;
      this.gui.px = panel.x + PAD;
      float at = y + 10.0F;
      if (module.getDescription() != null) {
         for (String line : ClickGui.wrap(style.text, module.getDescription().toString(), 17.0F, ClickGui.PANE_WIDTH)) {
            ClickGui.text(context, style.text, line, this.gui.px, at + 9.0F, 17.0F, ClickGui.fade(style.quiet, alpha));
            at += 21.0F;
         }

         at += 6.0F;
      }

      if (Stage.fits(module)) {
         if (at + ClickGui.STAGE > from && at < to) {
            // The picture cannot be cut, so it fades while it goes out of the column.
            float out = Math.max(0.0F, Math.max(from - at, at + ClickGui.STAGE - to));
            this.gui.stage(context, module, at, alpha * Math.max(0.0F, 1.0F - out / 40.0F));
            this.gui.scissor(panel.x, from, panel.w, to - from);
         }

         at += ClickGui.STAGE + 10.0F;
      }

      for (Setting<?> setting : module.getSettings()) {
         if (setting.isShown()) {
            float h = this.gui.tall(setting);
            if (at + h > from && at < to) {
               this.gui.setting(context, module, setting, at, h, from, to, alpha);
            }

            at += h;
         }
      }

      this.gui.within = null;
      this.gui.explain(context, panel.x, panel.x + panel.w, alpha);
      this.gui.px = before;
   }
}
