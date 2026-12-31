package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.List;
import net.minecraft.class_332;
import net.minecraft.class_4587;

/**
 * The menu as a book with an eye on its cover. The modules of a section are on the left page; on the right one is an iris in which each of them has its
 * part, and whose pupil widens over the page to hold the settings. Another section turns the pages.
 */
final class BookView implements View {
   private static final float SPINE = ClickGui.MIDDLE;
   private static final float PAGE = 536.0F;
   private static final float TOP = 164.0F;
   private static final float BOTTOM = 726.0F;
   private static final float EYE_X = SPINE + 272.0F;
   private static final float EYE_Y = (TOP + BOTTOM) / 2.0F + 4.0F;
   private static final float RIM = 236.0F;
   private static final float SMALL = 96.0F;
   private static final float ROW = 54.0F;
   private static final float LIST = TOP + 74.0F;
   private static final float LIST_END = BOTTOM - 14.0F;
   private static final float LIST_X = SPINE - PAGE + 34.0F;
   private static final float LIST_W = PAGE - 84.0F;
   private static final float TAB = 128.0F;
   private static final int FOLDS = 22;

   private final ClickGui gui;
   private final Lids lids;
   private final Lids.Move settings = new Lids.Move(480.0);
   private Module last;
   private int section = -1;
   /** The leaves in the air: when they started, how many there are, and which way they go. */
   private long turnedAt;
   private int leaves;
   private boolean forward;
   /** What was on the left page before, for it to fade while the leaf comes over. */
   private List<Module> before = List.of();
   private int beforeSection;
   private List<Module> now = List.of();

   BookView(ClickGui gui) {
      this.gui = gui;
      this.lids = new Lids(gui);
   }

   @Override
   public void begin() {
      this.settings.place(0.0F);
      this.last = null;
      this.section = -1;
      this.turnedAt = 0L;
      this.lids.reset();
   }

   @Override
   public boolean overSettings() {
      return this.gui.opened != null && this.gui.mx >= SPINE;
   }

   @Override
   public void reveal(int at) {
      this.lids.reveal(at, ROW, LIST_END - LIST);
   }

   @Override
   public void toggled(Module module) {
      double x = this.gui.mx - EYE_X;
      double y = this.gui.my - EYE_Y;
      double away = Math.hypot(x, y);
      boolean near = away < RIM && !this.gui.keyboard;
      this.lids.wave(near ? (float)(x / away) : 0.0F, near ? (float)(y / away) : 0.0F, module.isEnabled());
   }

   /** The part of the iris under the mouse belongs to a module, too. */
   @Override
   public Module under(List<Module> modules) {
      double x = this.gui.mx - EYE_X;
      double y = this.gui.my - EYE_Y;
      double away = Math.hypot(x, y);
      if (this.gui.opened != null || modules.isEmpty() || away < SMALL + 6.0F || away > RIM || this.flying() || this.age() < 1250.0) {
         return null;
      }

      return modules.get(Math.min(modules.size() - 1, (int)(turn((float)(x / away), (float)(y / away)) * modules.size())));
   }

   /** Once around from the top, clockwise. */
   private static float turn(float cos, float sin) {
      double angle = Math.atan2(cos, -sin) / 2.0 / Math.PI;
      return (float)(angle < 0.0 ? angle + 1.0 : angle);
   }

   private double age() {
      return ClickGui.still() ? 1.0E6 : (System.currentTimeMillis() - this.gui.openedAt) * ClickGui.pace();
   }

   private double flight() {
      return (System.currentTimeMillis() - this.turnedAt) * ClickGui.pace();
   }

   private boolean flying() {
      return !ClickGui.still() && this.flight() < 560.0 + (this.leaves - 1) * 90.0;
   }

   /** How a page is bent: it sinks into the spine and rises in front of it. */
   private static float bend(float s) {
      return 13.0F * (float)Math.pow(1.0F - s, 5.0) - 9.0F * (float)Math.sin(Math.PI * Math.pow(s, 0.6));
   }

   private static float top(float x) {
      return TOP + bend(Math.min(1.0F, Math.abs(x - SPINE) / PAGE));
   }

   private static float bottom(float x) {
      return BOTTOM + bend(Math.min(1.0F, Math.abs(x - SPINE) / PAGE));
   }

   private Color sheet(float s, float light) {
      MenuStyle style = this.gui.style;
      float shade = light * (0.30F + 0.70F * (float)Math.pow(Math.sin(Math.PI / 2.0 * Math.min(1.0F, s * 3.2F)), 0.8)) * (1.0F - 0.30F * s);
      return ClickGui.mix(style.dark() ? new Color(0x020203) : style.quiet, style.dark() ? ClickGui.mix(Color.WHITE, style.accent, style.themed ? 0.35F : 0.0F) : style.paper, style.dark() ? 0.105F * shade : 0.6F + 0.4F * Math.min(1.0F, shade));
   }

   @Override
   public void draw(class_332 context, List<Module> modules, Module shown, float pane, float opening, float turned, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      double age = this.age();
      // The book comes up shut, and its cover is laid over to the left.
      float rise = ClickGui.easeOut(age / 420.0);
      float cover = Lids.smooth(Lids.part(age, 380.0, 640.0));
      float ready = Lids.smooth(Lids.part(age, 920.0, 260.0));
      if (gui.section != this.section) {
         if (this.section >= 0) {
            this.turnedAt = System.currentTimeMillis();
            this.leaves = Math.min(3, Math.abs(gui.section - this.section));
            this.forward = gui.section > this.section;
            this.before = this.now;
            this.beforeSection = this.section;
         }

         this.section = gui.section;
      }

      this.now = modules;
      boolean flying = this.flying();
      if (gui.opened != null) {
         this.last = gui.opened;
      }

      this.settings.to(gui.opened != null ? 1.0F : 0.0F);
      float deep = this.settings.now();
      gui.hovered = ready >= 1.0F ? this.under(modules) : null;
      boolean focus = gui.hovered != null || gui.keyboard && gui.selected != null;
      gui.eye.focus(gui.dragging != null ? 0.72 : focus ? 0.86 : 1.06);
      gui.eye.update(gui.delta, (gui.mx - SPINE) / 620.0, (gui.my - 46.0F) / 380.0);

      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      pose.method_46416(-PAGE / 2.0F * (1.0F - cover), (1.0F - rise) * 420.0F, 0.0F);
      this.tabs(context, ready, alpha);
      this.bound(context, cover, alpha * Math.min(1.0F, rise * 1.5F));
      float inked = alpha * Math.min(1.0F, rise * 1.5F);
      this.page(context, 1, inked);
      boolean open = cover >= 1.0F;
      if (open) {
         this.page(context, -1, inked);
      }

      if (cover > 0.0F && deep < 1.0F) {
         this.right(context, modules, deep, alpha);
      }

      if (deep > 0.0F && this.last != null) {
         float far = (float)Math.hypot(PAGE, BOTTOM - TOP) * 0.62F;
         float radius = SMALL + (far - SMALL) * deep;
         this.lids.widen(context, EYE_X, EYE_Y, radius, SPINE + 8.0F, SPINE + PAGE - 6.0F, x -> top(x) + 6.0F, x -> bottom(x) - 6.0F, alpha * Math.min(1.0F, deep * 6.0F));
         float seen = Math.max(0.0F, deep * 2.4F - 1.4F);
         if (seen > 0.0F) {
            this.lids.settings(context, this.last, EYE_X, TOP + 26.0F, BOTTOM - 22.0F, gui.opened == this.last && deep >= 1.0F && !flying, alpha * seen);
         }
      }

      if (open) {
         if (flying) {
            float left = 1.0F - Lids.smooth(Lids.part(this.flight(), 60.0, 260.0));
            this.names(context, this.before, ClickGui.SECTIONS[this.beforeSection], 0L, false, alpha * left);
         } else {
            this.left(context, modules, ready >= 1.0F, alpha * ready);
         }
      } else {
         this.cover(context, cover, alpha * Math.min(1.0F, rise * 1.5F));
      }

      if (flying) {
         for (int i = this.leaves - 1; i >= 0; i--) {
            // The last to start lies lowest while they rise, and highest once they have gone over.
            float t = Lids.smooth(Lids.part(this.flight(), i * 90.0, 560.0));
            if (t < 0.5F && t > 0.0F) {
               this.leaf(context, this.forward ? t : 1.0F - t, alpha);
            }
         }

         for (int i = 0; i < this.leaves; i++) {
            float t = Lids.smooth(Lids.part(this.flight(), i * 90.0, 560.0));
            if (t >= 0.5F) {
               this.leaf(context, this.forward ? t : 1.0F - t, alpha);
            }
         }
      }

      pose.method_22909();
      if (ready > 0.0F) {
         float total = Math.min(gui.width - 40.0F, 1408.0F);
         gui.top(context, (ClickGui.WIDTH - total) / 2.0F, total, alpha * ready, "Left click: on or off      Right click: settings      Tab: next page");
      }
   }

   /** The bookmarks above the pages, one for each section. */
   private void tabs(class_332 context, float ready, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      int count = ClickGui.SECTIONS.length;
      float start = SPINE - count * TAB / 2.0F;

      for (int i = 0; i < count; i++) {
         float x = start + i * TAB + 4.0F;
         float w = TAB - 8.0F;
         boolean here = i == gui.section && gui.search.isEmpty();
         boolean over = ready >= 1.0F && gui.mx >= x && gui.mx < x + w && gui.my >= 104.0F && gui.my < 152.0F;
         float on = gui.glide(List.of("tab", i), here ? 1.0F : 0.0F, 14.0F);
         float lit = gui.glide(List.of("tab over", i), over ? 1.0F : 0.0F, 22.0F);
         float come = Math.max(0.0F, Math.min(1.0F, ready * 2.2F - i * 0.15F));
         float y = 116.0F - 8.0F * on - 5.0F * lit + (1.0F - come) * 46.0F;
         this.lids.tab(context, "tab " + i, x, y, w, 70.0F, on, lit, alpha * come);
         Color ink = ClickGui.fade(ClickGui.mix(ClickGui.mix(style.quiet, style.ink, 0.3F + 0.7F * lit), style.over(), Lids.smooth(on * 1.8F - 0.4F)), alpha * come);
         String name = ClickGui.SECTIONS[i].name();
         float wide = 26.0F + style.names.width(name, 15.0F);
         ClickGui.icon(context, i, x + (w - wide) / 2.0F + 9.0F, y + 19.0F, 19.0F, ink);
         ClickGui.text(context, style.names, name, x + (w - wide) / 2.0F + 26.0F, y + 19.0F, 15.0F, ink);
         if (ready >= 1.0F) {
            gui.hits.add(new ClickGui.Hit(x - 4.0F, 100.0F, TAB, 50.0F, ClickGui.Kind.SECTION, null, i));
         }
      }
   }

   /** The boards behind the pages, and the edges of the leaves that lie below. */
   private void bound(class_332 context, float cover, float alpha) {
      MenuStyle style = this.gui.style;
      float from = cover >= 1.0F ? SPINE - PAGE - 15.0F : SPINE - 10.0F;
      float w = SPINE + PAGE + 15.0F - from;
      Color metal = ClickGui.mix(new Color(0x77787E), style.accent, style.themed ? 0.6F : 0.0F);
      ClickGui.rect(context, ClickGui.fade(Color.BLACK, 0.45F * alpha), from - 10.0F, TOP + 2.0F, w + 20.0F, BOTTOM - TOP + 26.0F, 20.0F);
      ClickGui.rect(context, ClickGui.fade(metal, alpha), from - 1.5F, TOP - 7.5F, w + 3.0F, BOTTOM - TOP + 21.0F, 13.5F);
      ClickGui.rect(context, ClickGui.fade(new Color(0x0C0C0F), alpha), from, TOP - 6.0F, w, BOTTOM - TOP + 18.0F, 12.0F);

      for (int side = cover >= 1.0F ? -1 : 1; side <= 1; side += 2) {
         // As many leaves on each side as there are sections before and after this one
         int part = side < 0 ? this.gui.section : ClickGui.SECTIONS.length - 1 - this.gui.section;
         int count = 2 + part;

         for (int i = count; i > 0; i--) {
            float out = side * (PAGE + i * 1.4F);
            int color = ClickGui.fade(i % 2 == 0 ? ClickGui.mix(Color.BLACK, metal, 0.75F) : new Color(0x141417), alpha).getRGB();
            this.lids.column(SPINE + side * (PAGE - 8.0F), TOP + 1.0F + i * 0.9F, BOTTOM + 1.0F + i * 0.9F, color, SPINE + out, TOP + 1.0F + i * 0.9F, BOTTOM + 1.0F + i * 0.9F, color);
         }
      }

      this.lids.columns(context);
   }

   private void page(class_332 context, int side, float alpha) {
      for (int i = 0; i < 40; i++) {
         float s = i / 40.0F;
         float s2 = (i + 1) / 40.0F;
         float x = SPINE + side * s * PAGE;
         float x2 = SPINE + side * s2 * PAGE;
         this.lids.column(x, top(x), bottom(x), ClickGui.fade(this.sheet(s, 1.0F), alpha).getRGB(), x2, top(x2), bottom(x2), ClickGui.fade(this.sheet(s2, 1.0F), alpha).getRGB());
      }

      this.lids.columns(context);
      float[] over = new float[82];

      for (int i = 0; i <= 40; i++) {
         over[i * 2] = SPINE + side * i / 40.0F * PAGE;
         over[i * 2 + 1] = top(over[i * 2]);
      }

      this.lids.line(context, over, 41, 1.4F, ClickGui.fade(this.gui.style.ink, 0.28F * alpha));
   }

   /** A leaf in the air: 0 is flat on the right, 1 flat on the left. Its free edge runs ahead. */
   private void leaf(class_332 context, float t, float alpha) {
      Folded folded = this.fold(context, t, 0.95F, PAGE, 0.0F, alpha, false);
      Color ink = ClickGui.fade(this.gui.style.ink, 0.30F * alpha);
      if (t < 0.5F) {
         // Its front is the page with the iris.
         for (float radius : new float[]{SMALL, RIM}) {
            float[] ring = new float[74];

            for (int i = 0; i <= 36; i++) {
               double angle = Math.PI * i / 18.0;
               folded.at((EYE_X - SPINE + (float)Math.cos(angle) * radius) / PAGE, EYE_Y + (float)Math.sin(angle) * radius, ring, i * 2);
            }

            this.lids.line(context, ring, 37, 1.6F, ink);
         }

         float[] ray = new float[4];

         for (int i = 0; i < 48; i++) {
            double angle = Math.PI * i / 24.0;
            float from = SMALL + 10.0F;
            float to = SMALL + 70.0F + 55.0F * (i * 7 % 5) / 4.0F;
            folded.at((EYE_X - SPINE + (float)Math.cos(angle) * from) / PAGE, EYE_Y + (float)Math.sin(angle) * from, ray, 0);
            folded.at((EYE_X - SPINE + (float)Math.cos(angle) * to) / PAGE, EYE_Y + (float)Math.sin(angle) * to, ray, 2);
            this.lids.line(context, ray, 2, 1.3F, ink);
         }
      } else {
         // Its back is the page with the names.
         float[] row = new float[26];

         for (int i = 0; i < 8; i++) {
            for (int j = 0; j <= 12; j++) {
               folded.at((34.0F + 50.0F + (LIST_W - 50.0F) * (1.0F - (1.0F - j / 12.0F) * (i == 0 ? 0.35F : 1.0F))) / PAGE, LIST + (i == 0 ? -34.0F : -27.0F + i * (ROW + 8.0F)), row, j * 2);
            }

            this.lids.line(context, row, 13, i == 0 ? 3.0F : 1.6F, ink);
         }
      }
   }

   /** Where the parts of a bent leaf are, from the spine to its free edge. */
   private record Folded(float[] x, float[] top, float[] bottom) {
      void at(float s, float y, float[] to, int index) {
         float place = Math.max(0.0F, Math.min(1.0F, s)) * FOLDS;
         int i = Math.min(FOLDS - 1, (int)place);
         float part = place - i;
         float up = this.top[i] + (this.top[i + 1] - this.top[i]) * part;
         float under = this.bottom[i] + (this.bottom[i + 1] - this.bottom[i]) * part;
         to[index] = this.x[i] + (this.x[i + 1] - this.x[i]) * part;
         to[index + 1] = up + (under - up) * (y - TOP) / (BOTTOM - TOP);
      }
   }

   private Folded fold(class_332 context, float t, float curl, float wide, float more, float alpha, boolean board) {
      MenuStyle style = this.gui.style;
      double phi = Math.PI * t;
      float[] xs = new float[FOLDS + 1];
      float[] zs = new float[FOLDS + 1];
      float[] turn = new float[FOLDS + 1];
      boolean ahead = this.forward || board;

      for (int i = 0; i <= FOLDS; i++) {
         float s = i / (float)FOLDS;
         turn[i] = (float)(phi + (ahead ? 1.0 : -1.0) * curl * Math.sin(phi) * (s - 0.45F));
         if (i > 0) {
            float angle = (turn[i] + turn[i - 1]) / 2.0F;
            xs[i] = xs[i - 1] + (float)Math.cos(angle) * wide / FOLDS;
            zs[i] = zs[i - 1] + (float)Math.sin(angle) * wide / FOLDS;
         }
      }

      float middle = (TOP + BOTTOM) / 2.0F;
      float[] edge = new float[4];
      float[] over = new float[(FOLDS + 1) * 2];
      Folded folded = new Folded(new float[FOLDS + 1], new float[FOLDS + 1], new float[FOLDS + 1]);
      float x = 0.0F;
      float up = 0.0F;
      float under = 0.0F;
      int color = 0;

      for (int i = 0; i <= FOLDS; i++) {
         float near = 1.0F / (1.0F - Math.max(0.0F, zs[i]) / 2600.0F);
         float s = i / (float)FOLDS;
         float flat = 1.0F - (float)Math.sin(phi);
         float x2 = SPINE + xs[i] * near;
         float up2 = middle + (TOP - more - middle) * near + bend(s) * flat * (board ? 0.0F : 1.0F);
         float under2 = middle + (BOTTOM + more - middle) * near + bend(s) * flat * (board ? 0.0F : 1.0F);
         float light = 0.55F + 1.5F * (float)Math.pow(Math.max(0.0, Math.sin(turn[i] + 0.35)), 2.0);
         Color skin = board && turn[i] < Math.PI / 2.0 ? ClickGui.mix(new Color(0x0C0C0F), Color.WHITE, 0.05F * light) : this.sheet(Math.max(0.05F, s), light + 0.35F * flat);
         int color2 = ClickGui.fade(skin, alpha).getRGB();
         if (i > 0) {
            this.lids.column(x, up, under, color, x2, up2, under2, color2);
         }

         x = x2;
         up = up2;
         under = under2;
         color = color2;
         folded.x[i] = x2;
         folded.top[i] = up2;
         folded.bottom[i] = under2;
         over[i * 2] = x2;
         over[i * 2 + 1] = up2;
         edge[0] = edge[2] = x2;
         edge[1] = up2;
         edge[3] = under2;
      }

      this.lids.columns(context);
      Color rim = ClickGui.mix(Color.WHITE, style.accent, 0.5F);
      this.lids.line(context, over, FOLDS + 1, 1.5F, ClickGui.fade(rim, 0.45F * alpha));
      this.lids.line(context, edge, 2, 2.0F, ClickGui.fade(rim, 0.75F * alpha));
      return folded;
   }

   /** The front board on its way over, with the eye that looks at you from it. */
   private void cover(class_332 context, float t, float alpha) {
      this.fold(context, t, 0.0F, PAGE + 14.0F, 7.0F, alpha, true);
      float seen = Math.max(0.0F, 1.0F - t * 3.6F);
      if (seen > 0.0F) {
         MenuStyle style = this.gui.style;
         float squeezed = (float)Math.cos(Math.PI * t);
         float x = SPINE + PAGE / 2.0F * squeezed;
         this.lids.arc(context, x, (TOP + BOTTOM) / 2.0F, 214.0F * squeezed, 0.0, 2.0 * Math.PI, 2.2F, ClickGui.fade(style.accent, 0.22F * seen * alpha));
         this.gui.eye(context, x, (TOP + BOTTOM) / 2.0F, 262.0F * squeezed, alpha * seen, 1.0F);
         String name = "FlipperEngine";
         ClickGui.text(context, style.display, name, x - style.display.width(name, 30.0F) / 2.0F, BOTTOM - 48.0F, 30.0F, ClickGui.fade(style.ink, seen * alpha));
      }
   }

   private void left(class_332 context, List<Module> modules, boolean live, float alpha) {
      ClickGui gui = this.gui;
      long begun = Math.max(gui.switchedAt, Math.max(this.turnedAt + (long)((470.0 + (this.leaves - 1) * 90.0) / ClickGui.pace()), gui.openedAt + (long)(900.0 / ClickGui.pace())));
      this.names(context, modules, ClickGui.SECTIONS[gui.section], begun, live, alpha);
   }

   private void names(class_332 context, List<Module> modules, ClickGui.Section section, long begun, boolean live, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      if (alpha <= 0.0F) {
         return;
      }

      boolean searches = !gui.search.isEmpty();
      String title = searches ? "Search" : section.name();
      float come = ClickGui.since(begun, 420.0);
      ClickGui.text(context, style.display, title, LIST_X + 2.0F - (1.0F - come) * 18.0F, TOP + 40.0F, 30.0F, ClickGui.fade(style.ink, come * alpha));
      String count = searches ? modules.size() + " found" : gui.on(section.category()) + " of " + modules.size() + " on";
      ClickGui.text(context, style.text, count, LIST_X + LIST_W - 2.0F - style.text.width(count, 17.0F), TOP + 41.0F, 17.0F, ClickGui.fade(style.quiet, come * alpha));
      this.lids.rows(context, modules, LIST_X, LIST_W, ROW, LIST, LIST_END, begun, live, this.sheet(0.55F, 1.0F), alpha);
   }

   private void right(class_332 context, List<Module> modules, float deep, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      Module focus = gui.keyboard && gui.selected != null ? gui.selected : gui.hovered;
      int count = modules.size();
      float[] light = new float[count];

      for (int i = 0; i < count; i++) {
         Module module = modules.get(i);
         float on = gui.glide(List.of("page", module), module.isEnabled() ? 1.0F : 0.0F, 9.0F);
         light[i] = Math.max(on * 0.85F, gui.glide(List.of("page near", module), module == focus ? 1.0F : 0.0F, 18.0F) * (0.4F + 0.6F * on));
      }

      float breath = ClickGui.still() ? 0.0F : 2.0F * (float)Math.sin(System.nanoTime() / 1.3E9) + 1.2F * (float)Math.sin(System.nanoTime() / 4.7E8);
      float pupil = SMALL + breath + 26.0F * gui.glide("page pupil", focus != null ? 1.0F : 0.0F, 13.0F);
      float x = EYE_X + (float)gui.eye.lookX() * 5.0F;
      float y = EYE_Y + (float)gui.eye.lookY() * 5.0F;
      this.lids.disc(context, EYE_X, EYE_Y, RIM + 1.0F, ClickGui.fade(Color.BLACK, alpha));
      this.lids.iris(context, EYE_X, EYE_Y, pupil, pupil, true, RIM + 5.0F, 0.95F, (cos, sin, down) -> {
         if (count == 0) {
            return 0.0F;
         }

         float at = turn(cos, sin) * count;
         int index = Math.min(count - 1, (int)at);
         float side = Math.min(at - index, index + 1.0F - at) * (float)(2.0 * Math.PI * RIM / count);
         return light[index] * Lids.smooth(side / 14.0F) * Lids.smooth(down * 9.0F) * (1.0F - 0.25F * down);
      }, alpha);
      this.lids.disc(context, x, y, pupil, ClickGui.fade(Color.BLACK, alpha));
      float says = alpha * Math.max(0.0F, 1.0F - deep * 5.0F);
      if (says <= 0.0F) {
         return;
      }

      MenuStyle inside = style.pupil();
      String title = focus != null ? focus.getName().toString() : gui.search.isEmpty() ? ClickGui.SECTIONS[gui.section].name() : "Search";
      float size = Math.min(26.0F, 26.0F * 184.0F / inside.display.width(title, 26.0F));
      Color quiet = ClickGui.fade(inside.quiet, says);
      if (focus != null && focus.getDescription() != null && ClickGUI.showDescription.getValue()) {
         List<String> lines = ClickGui.wrap(inside.text, focus.getDescription().toString(), 15.0F, 178.0F);
         int all = Math.min(4, lines.size());
         float from = y - all * 9.5F;
         middle(context, inside.display, title, x, from - 8.0F, size, ClickGui.fade(inside.ink, says));

         for (int i = 0; i < all; i++) {
            String line = i == all - 1 && lines.size() > all ? ClickGui.fit(inside.text, lines.get(i) + " " + lines.get(i + 1), 15.0F, 160.0F) : lines.get(i);
            middle(context, inside.text, line, x, from + 19.0F + i * 19.0F, 15.0F, quiet);
         }
      } else {
         middle(context, inside.display, title, x, y - 12.0F, size, ClickGui.fade(inside.ink, says));
         long on = modules.stream().filter(Module::isEnabled).count();
         middle(context, inside.text, on + " of " + count + " on", x, y + 18.0F, 17.0F, quiet);
      }
   }

   private static void middle(class_332 context, UiFont font, String line, float x, float y, float size, Color color) {
      ClickGui.text(context, font, line, x - font.width(line, size) / 2.0F, y, size, color);
   }
}
