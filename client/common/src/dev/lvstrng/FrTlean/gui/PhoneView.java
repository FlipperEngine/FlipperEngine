package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import dev.lvstrng.FrTlean.module.modules.client.Community;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.class_332;
import net.minecraft.class_4587;

/**
 * The menu as a phone beside the chrome eye, which watches the mouse and what is switched. The screen opens like an eye and every section is an app. The camera is an eye, too: it opens to say what went on or off.
 */
final class PhoneView implements View {
   private static final float X = ClickGui.MIDDLE + 305.0F;
   private static final float Y = ClickGui.HEIGHT / 2.0F;
   private static final float W = 392.0F;
   private static final float H = 712.0F;
   private static final float LEFT = X - W / 2.0F;
   private static final float TOP = Y - H / 2.0F;
   private static final float CORNER = 48.0F;
   private static final float FRAME = 11.0F;
   private static final float EYE = 640.0F;
   /** How much wider than tall the lids are. */
   private static final float LIDS = 1.26F;
   private static final float LIST = TOP + 116.0F;
   private static final float LIST_END = TOP + H - 34.0F;
   private static final float ROW = 54.0F;
   private static final float ROWS = 344.0F;
   private static final int CURVE = 14;
   private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("H:mm");

   private final ClickGui gui;
   private final Lids lids;
   private final Embers sparks = new Embers();
   /** How far an app and the settings are open, and where their pupils started. */
   private final Lids.Move app = new Lids.Move(460.0);
   private final Lids.Move settings = new Lids.Move(460.0);
   private float appX = X;
   private float appY = Y;
   private float fromX = X;
   private float fromY = Y;
   private boolean inside;
   private long entered;
   private Module last;
   private String said = "";
   private boolean saidOn;
   private long saidAt;

   PhoneView(ClickGui gui) {
      this.gui = gui;
      this.lids = new Lids(gui);
   }

   @Override
   public void begin() {
      this.inside = false;
      this.app.place(0.0F);
      this.settings.place(0.0F);
      this.last = null;
      this.saidAt = 0L;
      this.sparks.clear();
      this.lids.reset();
   }

   @Override
   public void enter() {
      if (!this.inside) {
         this.inside = true;
         this.entered = System.currentTimeMillis();
         this.appX = X;
         this.appY = Y;
      }
   }

   private void open(int section, float x, float y) {
      this.gui.section = section;
      this.gui.scroll = this.gui.scrollTarget = 0.0;
      this.gui.selected = null;
      this.enter();
      this.appX = x;
      this.appY = y;
   }

   private boolean searches() {
      return this.gui.searching || !this.gui.search.isEmpty();
   }

   @Override
   public boolean back() {
      if (!this.inside) {
         return false;
      }

      this.inside = false;
      this.gui.selected = null;
      return true;
   }

   @Override
   public boolean key(int key) {
      if (this.inside || this.searches() || this.gui.opened != null) {
         return false;
      }

      int by = switch (key) {
         case 258, 262 -> 1;
         case 263 -> -1;
         case 264 -> 4;
         case 265 -> -4;
         default -> 0;
      };
      if (by != 0) {
         this.gui.keyboard = true;
         this.gui.section = Math.floorMod(this.gui.section + by, ClickGui.SECTIONS.length);
         return true;
      } else if (key == 257 || key == 335) {
         this.gui.keyboard = true;
         this.open(this.gui.section, this.appAt(this.gui.section)[0], this.appAt(this.gui.section)[1]);
         return true;
      }

      return false;
   }

   @Override
   public void toggled(Module module) {
      this.said = module.getName() + (module.isEnabled() ? " on" : " off");
      this.saidOn = module.isEnabled();
      this.saidAt = System.currentTimeMillis();
      if (!this.gui.keyboard) {
         this.sparks.burst((float)this.gui.mx, (float)this.gui.my, 60.0F, 16.0F, this.saidOn ? 14 : 8, 105.0F, !this.saidOn);
      }
   }

   /** From 1 to 0 after something was switched. */
   private float flash() {
      return ClickGui.still() ? 0.0F : (float)Math.max(0.0, 1.0 - (System.currentTimeMillis() - this.saidAt) * ClickGui.pace() / 1100.0);
   }

   @Override
   public boolean overSettings() {
      return this.gui.opened != null;
   }

   @Override
   public void reveal(int at) {
      this.lids.reveal(at, ROW, LIST_END - LIST);
   }

   private float[] appAt(int section) {
      return new float[]{LEFT + 55.0F + section % 4 * 94.0F, TOP + 408.0F + section / 4 * 100.0F};
   }

   /** The edge of the screen, which has round corners. */
   private static float inset(float x, float left, float w, float corner) {
      float in = Math.min(x - left, left + w - x);
      return in >= corner ? 0.0F : corner - (float)Math.sqrt(Math.max(0.0F, corner * corner - (corner - in) * (corner - in)));
   }

   private static float top(float x) {
      return TOP + inset(x, LEFT, W, CORNER);
   }

   private static float bottom(float x) {
      return TOP + H - inset(x, LEFT, W, CORNER);
   }

   @Override
   public void draw(class_332 context, List<Module> modules, Module shown, float pane, float opening, float turned, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      double age = (System.currentTimeMillis() - gui.openedAt) * ClickGui.pace();
      float rise = ClickGui.easeOut(age / 520.0);
      float open = Lids.smooth(Lids.part(age, 300.0, 460.0));
      boolean page = this.inside || this.searches();
      this.app.to(page ? 1.0F : 0.0F);
      if (gui.opened != null && !this.settings.open()) {
         this.last = gui.opened;
         this.fromX = gui.keyboard ? X : (float)Math.max(LEFT + 30.0F, Math.min(LEFT + W - 30.0F, gui.mx));
         this.fromY = gui.keyboard ? Y : (float)Math.max(TOP + 60.0F, Math.min(TOP + H - 60.0F, gui.my));
      } else if (gui.opened != null) {
         this.last = gui.opened;
      }

      this.settings.to(gui.opened != null ? 1.0F : 0.0F);
      float in = this.app.now();
      float deep = this.settings.now();
      boolean live = open >= 1.0F;
      gui.hovered = null;
      float side = ClickGui.MIDDLE - gui.width / 2.0F + 24.0F;
      float room = LEFT - FRAME - 24.0F - side;
      float eyeX = side + room / 2.0F;
      float tall = Math.min(EYE, room / LIDS);
      // What goes on widens its pupil for a moment, what goes off narrows it.
      boolean just = (System.currentTimeMillis() - this.saidAt) * ClickGui.pace() < 420.0;
      gui.eye.focus(just ? this.saidOn ? 1.35 : 0.62 : gui.dragging != null ? 0.72 : page ? 0.92 : 1.06);
      gui.eye.update(gui.delta, (gui.mx - eyeX) / 620.0, (gui.my - Y) / 380.0);

      gui.eye(context, eyeX, Y - 24.0F, tall * (0.88F + 0.12F * rise), alpha * rise, 0.0F);
      String name = "FlipperEngine";
      float under = Math.min(ClickGui.HEIGHT - 60.0F, Y - 24.0F + tall * 0.46F);
      ClickGui.text(context, style.display, name, eyeX - style.display.width(name, 34.0F) / 2.0F, under, 34.0F, ClickGui.fade(style.ink, alpha * open));

      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      if (rise < 1.0F) {
         // It comes up from below and swings upright.
         pose.method_46416(X, Y + (1.0F - rise) * 620.0F, 0.0F);
         ClickGui.matrix(context).rotateZ((1.0F - rise) * -0.42F);
         pose.method_46416(-X, -Y, 0.0F);
      }

      // Its screen is dark in light colors as well.
      gui.style = style.pupil();
      this.body(context, alpha);
      if (open > 0.0F) {
         if (in < 1.0F) {
            this.home(context, live && !page, alpha);
         }

         if (in > 0.0F) {
            float far = this.reach(this.appX, this.appY);
            this.lids.lens(context, this.appX, this.appY, far * in, LEFT, LEFT + W, PhoneView::top, PhoneView::bottom, alpha);
            float seen = Math.max(0.0F, in * 2.4F - 1.4F);
            if (seen > 0.0F && deep < 1.0F) {
               this.page(context, modules, live && page && in >= 1.0F && gui.opened == null, alpha * seen);
            }
         }

         if (deep > 0.0F && this.last != null) {
            this.lids.lens(context, this.fromX, this.fromY, this.reach(this.fromX, this.fromY) * deep, LEFT, LEFT + W, PhoneView::top, PhoneView::bottom, alpha);
            float seen = Math.max(0.0F, deep * 2.4F - 1.4F);
            if (seen > 0.0F) {
               this.lids.settings(context, this.last, X, TOP + 60.0F, LIST_END, gui.opened == this.last && deep >= 1.0F, alpha * seen);
               if (gui.tipAt != null) {
                  // What a setting does stands below the eye, not over it.
                  gui.tipAt[0] = eyeX - gui.tipAt[2] / 2.0F;
                  gui.tipAt[1] = under + 34.0F;
               }
            }
         }
      }

      if (open < 1.0F) {
         this.lids.shut(context, LEFT, TOP, W, H, open, new Color(0x08080A), style.accent, alpha);
      }

      this.glass(context, alpha * open);
      this.sparks.draw(context, this.lids, style.themed ? ClickGui.mix(style.accent, Colors.other(), 0.4F) : new Color(0xE4EBF5), new Color(0x8C8C90), gui.delta, alpha);
      this.frame(context, alpha);
      this.camera(context, Math.max(in, deep), alpha);
      this.bar(context, live, alpha * open);
      gui.style = style;
      pose.method_22909();
   }

   private float reach(float x, float y) {
      return (float)Math.hypot(Math.max(x - LEFT, LEFT + W - x), Math.max(y - TOP, TOP + H - y)) + 4.0F;
   }

   // The thing itself

   private void body(class_332 context, float alpha) {
      MenuStyle style = this.gui.style;
      // It stands before the dark, and throws light on it when something is switched.
      ClickGui.GLOW.draw(context, X - 420.0F, Y - 520.0F, 840.0F, 1080.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(Color.BLACK, 0.62F * alpha).getRGB());
      ClickGui.GLOW.draw(context, X - 400.0F, Y - 540.0F, 800.0F, 1080.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, ((style.themed ? 0.16F : 0.07F) + 0.34F * this.flash()) * alpha).getRGB());
      for (int i = 3; i > 0; i--) {
         ClickGui.rect(context, ClickGui.fade(Color.BLACK, 0.22F * alpha), LEFT - FRAME - 7.0F * i, TOP - FRAME - 7.0F * i, W + 2.0F * (FRAME + 7.0F * i), H + 2.0F * (FRAME + 7.0F * i), CORNER + FRAME + 7.0F * i);
      }

      ClickGui.rect(context, ClickGui.fade(new Color(0x08080A), alpha), LEFT - 3.0F, TOP - 3.0F, W + 6.0F, H + 6.0F, CORNER + 3.0F);
   }

   /** The edges of the screen at a height. */
   private static float left(float y) {
      return LEFT + inset(y, TOP, H, CORNER);
   }

   /** Two reflections on the glass, which slide against the mouse. */
   private void glass(class_332 context, float alpha) {
      float slide = (float)this.gui.eye.lookX() * -70.0F + (float)this.gui.eye.lookY() * 30.0F;
      int rows = 48;

      for (int band = 0; band < 2; band++) {
         float wide = band == 0 ? 120.0F : 26.0F;
         float at = LEFT + (band == 0 ? 270.0F : 424.0F) + slide * (band == 0 ? 1.0F : 1.25F);

         for (int i = 0; i < rows; i++) {
            float y = TOP + H * i / rows;
            float y2 = TOP + H * (i + 1) / rows;
            int up = ClickGui.fade(Color.WHITE, 0.060F * (1.0F - i / (float)rows) * alpha).getRGB();
            int down = ClickGui.fade(Color.WHITE, 0.060F * (1.0F - (i + 1.0F) / rows) * alpha).getRGB();
            float x = at - (y - TOP) * 0.42F;
            float x2 = at - (y2 - TOP) * 0.42F;
            float a = Math.max(left(y), Math.min(2.0F * X - left(y), x));
            float b = Math.max(left(y), Math.min(2.0F * X - left(y), x + wide));
            float a2 = Math.max(left(y2), Math.min(2.0F * X - left(y2), x2));
            float b2 = Math.max(left(y2), Math.min(2.0F * X - left(y2), x2 + wide));
            if (b > a || b2 > a2) {
               this.lids.put(a2, y2, 0.5F, 0.5F, down);
               this.lids.put(b2, y2, 0.5F, 0.5F, down);
               this.lids.put(b, y, 0.5F, 0.5F, up);
               this.lids.put(a, y, 0.5F, 0.5F, up);
            }
         }
      }

      this.lids.columns(context);
   }

   /** Liquid metal that flows across the screen behind everything. It rises when something is switched. */
   private void flow(class_332 context, float alpha) {
      MenuStyle style = this.gui.style;
      double t = ClickGui.still() ? 2.0 : System.nanoTime() / 1.0E9;
      int parts = 36;

      for (int wave = 0; wave < 4; wave++) {
         float[] line = new float[(parts + 1) * 2];
         Color color = style.themed ? wave % 2 == 0 ? style.accent : Colors.other() : new Color(0xC9D1DE);
         float strong = (0.15F + 0.10F * wave / 3.0F + 0.22F * this.flash()) * alpha;
         int full = ClickGui.fade(color, strong).getRGB();
         int none = ClickGui.fade(color, 0.0F).getRGB();

         for (int i = 0; i <= parts; i++) {
            float x = LEFT + W * i / parts;
            double s = i / (double)parts;
            double y = TOP + 96.0 + wave * 62.0 + (30.0 + 8.0 * wave) * Math.sin(s * (3.2 + wave * 0.7) + t * (0.34 + 0.09 * wave) + wave * 1.9) + 13.0 * Math.sin(s * 8.0 - t * 0.6 + wave);
            y += this.gui.eye.lookY() * 6.0 * (wave + 1) + Math.sin(s * 5.0 + this.gui.eye.lookX() * 1.4) * 7.0;
            line[i * 2] = x;
            line[i * 2 + 1] = Math.max(top(x), (float)y);
         }

         for (int i = 0; i < parts; i++) {
            float deep = 78.0F + 14.0F * wave;
            this.lids.put(line[i * 2], line[i * 2 + 1] + deep, 0.5F, 0.5F, none);
            this.lids.put(line[i * 2 + 2], line[i * 2 + 3] + deep, 0.5F, 0.5F, none);
            this.lids.put(line[i * 2 + 2], line[i * 2 + 3], 0.5F, 0.5F, full);
            this.lids.put(line[i * 2], line[i * 2 + 1], 0.5F, 0.5F, full);
         }

         this.lids.columns(context);
         this.lids.line(context, line, parts + 1, 1.7F, ClickGui.fade(ClickGui.mix(color, Color.WHITE, 0.45F), Math.min(1.0F, strong * 2.1F)));
      }
   }

   /** The chrome around the screen. The light on it wanders with the mouse. */
   private void frame(class_332 context, float alpha) {
      MenuStyle style = this.gui.style;
      double look = this.gui.eye.lookX() * 0.9 + this.gui.eye.lookY() * 0.5;
      this.band(context, FRAME - 4.0F, FRAME, look, 0.55F, style, alpha);
      this.band(context, 0.0F, FRAME - 4.0F, look + 1.3, 0.16F, style, alpha);
      // The key at the side shuts the menu.
      float x = LEFT + W + FRAME;
      float y = TOP + 150.0F;
      boolean over = this.gui.mx >= x - 6.0F && this.gui.mx < x + 18.0F && this.gui.my >= y - 6.0F && this.gui.my < y + 80.0F;
      float lit = this.gui.glide("phone key", over ? 1.0F : 0.0F, 22.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(new Color(0x4A4B50), style.accent, 0.2F + 0.8F * lit), alpha), x - 1.0F, y, 5.0F - 2.0F * lit, 74.0F, 2.0F);
      this.gui.hits.add(new ClickGui.Hit(x - 2.0F, y - 6.0F, 20.0F, 86.0F, ClickGui.Kind.RUN, (Runnable)this.gui::method_25419, 0));

      for (int i = 0; i < 2; i++) {
         ClickGui.rect(context, ClickGui.fade(new Color(0x4A4B50), alpha), LEFT - FRAME - 4.0F, TOP + 128.0F + i * 66.0F, 5.0F, 54.0F, 2.0F);
      }
   }

   /** One ring around the screen between two distances from its edge. A dark one hides what stands over the round corners. */
   private void band(class_332 context, float in, float out, double turn, float light, MenuStyle style, float alpha) {
      int count = 4 * (CURVE + 1);
      float[][] at = new float[count + 1][];

      for (int i = 0; i <= count; i++) {
         int corner = i / (CURVE + 1) % 4;
         double angle = Math.PI / 2.0 * (corner + (i % (CURVE + 1)) / (double)CURVE);
         float cx = corner == 0 || corner == 3 ? LEFT + W - CORNER : LEFT + CORNER;
         float cy = corner < 2 ? TOP + H - CORNER : TOP + CORNER;
         at[i] = new float[]{cx, cy, (float)Math.cos(angle), (float)Math.sin(angle)};
      }

      Color dark = new Color(0x111114);
      Color bright = ClickGui.mix(Color.WHITE, style.accent, style.themed ? 0.65F : 0.0F);
      float[] line = new float[(count + 1) * 2];

      for (int i = 0; i <= count; i++) {
         float middle = CORNER + (in + out) / 2.0F;
         line[i * 2] = at[i][0] + at[i][2] * middle;
         line[i * 2 + 1] = at[i][1] + at[i][3] * middle;
      }

      float thick = (out - in) / 2.0F;

      for (int i = 0; i < count; i++) {
         double angle = Math.atan2(line[i * 2 + 1] - Y, line[i * 2] - X);
         float shine = (float)Math.pow(0.5 + 0.5 * Math.sin(angle * 3.0 + turn * 2.0), 3.0);
         Color color = ClickGui.mix(ClickGui.mix(dark, bright, light * 0.45F), bright, Math.min(1.0F, shine * light * 1.4F));
         // Long straight sides are cut, so that the light runs along them.
         float dx = line[i * 2 + 2] - line[i * 2];
         float dy = line[i * 2 + 3] - line[i * 2 + 1];
         int parts = Math.max(1, (int)(Math.hypot(dx, dy) / 30.0));
         float[] piece = new float[4];

         for (int j = 0; j < parts; j++) {
            piece[0] = line[i * 2] + dx * j / parts;
            piece[1] = line[i * 2 + 1] + dy * j / parts;
            piece[2] = line[i * 2] + dx * (j + 1) / parts;
            piece[3] = line[i * 2 + 1] + dy * (j + 1) / parts;
            if (parts > 1) {
               angle = Math.atan2((piece[1] + piece[3]) / 2.0F - Y, (piece[0] + piece[2]) / 2.0F - X);
               shine = (float)Math.pow(0.5 + 0.5 * Math.sin(angle * 3.0 + turn * 2.0), 3.0);
               color = ClickGui.mix(ClickGui.mix(dark, bright, light * 0.45F), bright, Math.min(1.0F, shine * light * 1.4F));
            }

            // What was switched runs around the frame, from the camera down both sides.
            float flash = this.flash();
            if (flash > 0.0F) {
               float down = ((piece[1] + piece[3]) / 2.0F - TOP) / H - 1.35F * (1.0F - flash);
               color = ClickGui.mix(color, bright, (float)Math.exp(-down * down / 0.022F) * (this.saidOn ? 0.95F : 0.45F));
            }

            this.lids.solid(piece, thick, ClickGui.fade(color, alpha).getRGB());
         }
      }

      this.lids.columns(context);
   }

   /** The camera: a small eye that is nearly shut, and opens wide to tell what was switched. */
   private void camera(class_332 context, float paged, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      double t = (System.currentTimeMillis() - this.saidAt) * ClickGui.pace();
      boolean speaks = t < 1700.0;
      float wide = gui.spring("camera", speaks ? 1.0F : 0.0F);
      float full = Math.min(W - 60.0F, 84.0F + style.names.width(this.said, 18.0F));
      float w = 92.0F + (full - 92.0F) * wide;
      float h = 28.0F + 18.0F * wide;
      float x = X - w / 2.0F;
      float y = TOP + 12.0F;
      ClickGui.rect(context, ClickGui.fade(style.accent, (0.10F + 0.40F * Math.max(0.0F, Math.min(1.0F, wide))) * alpha), x - 1.0F, y - 1.0F, w + 2.0F, h + 2.0F, h / 2.0F + 1.0F);
      ClickGui.rect(context, ClickGui.fade(Color.BLACK, alpha), x, y, w, h, h / 2.0F);
      float eye = 26.0F + 14.0F * wide;
      float lid = gui.glide("camera lid", speaks && this.saidOn ? 1.0F : speaks ? 0.0F : 0.55F, speaks ? 13.0F : 7.0F);
      float at = X - 13.0F + (x + 14.0F - X + 13.0F) * Math.max(0.0F, Math.min(1.0F, wide));
      gui.eyeSwitch(context, at, y + h / 2.0F, eye, lid, ClickGui.mix(style.quiet, style.accent, 0.4F + 0.6F * Math.max(0.0F, Math.min(1.0F, wide))), alpha);
      float says = Math.max(0.0F, Math.min(1.0F, wide * 2.0F - 1.0F));
      if (says > 0.0F) {
         ClickGui.text(context, style.names, ClickGui.fit(style.names, this.said, 18.0F, w - 74.0F), x + 62.0F, y + h / 2.0F, 18.0F, ClickGui.fade(new Color(0xF6F6F7), says * alpha));
      }

      // Beside it the time and how much is on, as on any phone
      float rest = (1.0F - Math.max(0.0F, Math.min(1.0F, wide * 3.0F))) * paged * alpha;
      if (rest > 0.0F) {
         String clock = LocalTime.now().format(CLOCK);
         ClickGui.text(context, style.names, clock, LEFT + 40.0F, TOP + 27.0F, 17.0F, ClickGui.fade(style.ink, rest * this.lit()));
         long on = this.on();
         String count = on + " on";
         ClickGui.text(context, style.names, count, LEFT + W - 40.0F - style.names.width(count, 17.0F), TOP + 27.0F, 17.0F, ClickGui.fade(style.ink, rest * this.lit()));
      }
   }

   private float lit() {
      return Lids.part((System.currentTimeMillis() - this.gui.openedAt) * ClickGui.pace(), 560.0, 200.0);
   }

   private long on() {
      return FrTlean.INSTANCE.getModuleManager().getModules().stream().filter(Module::isEnabled).count();
   }

   /** The bar at the bottom leads one step back. */
   private void bar(class_332 context, boolean live, float alpha) {
      ClickGui gui = this.gui;
      boolean back = gui.opened != null || this.inside || this.searches();
      float y = TOP + H - 16.0F;
      boolean over = back && Math.abs(gui.mx - X) < 90.0 && Math.abs(gui.my - y) < 14.0;
      float lit = gui.glide("phone bar", over ? 1.0F : 0.0F, 20.0F);
      float w = 130.0F + 24.0F * lit;
      ClickGui.rect(context, ClickGui.fade(gui.style.ink, (0.40F + 0.5F * lit) * alpha), X - w / 2.0F, y - 2.5F, w, 5.0F, 2.5F);
      if (live && back) {
         gui.hits.add(new ClickGui.Hit(X - 90.0F, y - 14.0F, 180.0F, 28.0F, ClickGui.Kind.RUN, (Runnable)() -> {
            if (gui.opened != null) {
               gui.openSettings(gui.opened);
            } else if (this.searches()) {
               gui.search = "";
               gui.searching = false;
            } else {
               this.back();
            }
         }, 0));
      }
   }

   // What is on the screen

   private void home(class_332 context, boolean live, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      ClickGui.GLOW.draw(context, LEFT, TOP + 20.0F, W, 340.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, (style.themed ? 0.30F : 0.14F) * alpha).getRGB());
      this.flow(context, alpha);
      LocalTime now = LocalTime.now();
      String clock = now.format(CLOCK);
      ClickGui.text(context, style.display, clock, X - style.display.width(clock, 92.0F) / 2.0F + 2.0F, TOP + 174.0F, 92.0F, ClickGui.fade(Color.BLACK, 0.55F * alpha));
      // The minute fills up below the clock.
      float minute = (now.getSecond() + now.getNano() / 1.0E9F) / 60.0F;
      ClickGui.rect(context, ClickGui.fade(style.ink, 0.16F * alpha), X - 90.0F, TOP + 262.0F, 180.0F, 3.0F, 1.5F);
      ClickGui.rect(context, ClickGui.fade(style.accent, 0.95F * alpha), X - 90.0F, TOP + 262.0F, 180.0F * minute, 3.0F, 1.5F);
      ClickGui.GLOW.draw(context, X - 104.0F + 180.0F * minute, TOP + 249.5F, 28.0F, 28.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, 0.8F * alpha).getRGB());
      ClickGui.text(context, style.display, clock, X - style.display.width(clock, 92.0F) / 2.0F, TOP + 170.0F, 92.0F, ClickGui.fade(style.ink, alpha));
      long on = this.on();
      String many = on + (on == 1L ? " module on" : " modules on");
      ClickGui.text(context, style.names, many, X - style.names.width(many, 19.0F) / 2.0F, TOP + 240.0F, 19.0F, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, 0.5F), alpha));
      int under = -1;

      for (int i = 0; i < ClickGui.SECTIONS.length; i++) {
         float[] at = this.appAt(i);
         if (live && Math.abs(gui.mx - at[0]) < 45.0F && gui.my >= at[1] - 38.0F && gui.my < at[1] + 54.0F) {
            under = i;
         }
      }

      if (under < 0 && gui.keyboard) {
         under = gui.section;
      }

      String says = under >= 0 ? ClickGui.SECTIONS[under].about() : "Pick a section, or type to search";
      ClickGui.text(context, style.text, says, X - style.text.width(says, 17.0F) / 2.0F, TOP + 318.0F, 17.0F, ClickGui.fade(style.quiet, alpha));

      for (int i = 0; i < ClickGui.SECTIONS.length; i++) {
         int section = i;
         float[] at = this.appAt(i);
         // One after the other they pop up when the screen has opened.
         float come = ClickGui.easeOut(((System.currentTimeMillis() - gui.openedAt) * ClickGui.pace() - 470.0 - i * 40.0) / 380.0);
         ClickGui.Section named = ClickGui.SECTIONS[i];
         long all = FrTlean.INSTANCE.getModuleManager().getModules().stream().filter(module -> ClickGui.belongs(module, named.category())).count();
         float share = gui.glide(List.of("app share", i), all == 0L ? 0.0F : (float)gui.on(named.category()) / all, 8.0F);
         this.lids.orb(context, "app " + i, i, at[0], at[1] + (1.0F - come) * 26.0F, 31.0F * (0.6F + 0.4F * come), under == i ? 1.0F : 0.0F, share, live, () -> this.open(section, at[0], at[1]), alpha * come);
         float lit = gui.glide(List.of("app name", i), under == i ? 1.0F : 0.0F, 20.0F);
         ClickGui.text(context, style.text, named.name(), at[0] - style.text.width(named.name(), 15.0F) / 2.0F, at[1] + 48.0F, 15.0F, ClickGui.fade(ClickGui.mix(style.quiet, style.ink, 0.35F + 0.65F * lit), alpha * come));
      }

      float y = TOP + 616.0F;
      ClickGui.rect(context, ClickGui.fade(style.ink, 0.10F * alpha), LEFT + 17.0F, y - 45.0F, W - 34.0F, 90.0F, 31.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.paper, style.ink, 0.07F), alpha), LEFT + 18.0F, y - 44.0F, W - 36.0F, 88.0F, 30.0F);
      this.dock(context, 0, "Search", ClickGui.SEARCH_ICON, live, gui::seek, alpha);
      this.dock(context, 1, "Updates", ClickGui.NEWS_ICON, live, gui::openNews, alpha);
      this.dock(context, 2, "Community", ClickGui.COMMUNITY_ICON, live, gui::openCommunity, alpha);
      this.dock(context, 3, "Colors", -1, live, gui::openColors, alpha);
      Community community = FrTlean.INSTANCE.getModuleManager().getModule(Community.class);
      int waiting = community.isOwner() ? community.waiting().size() : 0;
      if (waiting > 0) {
         String count = waiting > 9 ? "9+" : Integer.toString(waiting);
         float x = this.appAt(2)[0] + 20.0F;
         ClickGui.dot(context, ClickGui.fade(style.paper, alpha), x, y - 28.0F, 12.0F);
         ClickGui.dot(context, ClickGui.fade(style.accent, alpha), x, y - 28.0F, 10.0F);
         ClickGui.text(context, style.names, count, x - style.names.width(count, 13.0F) / 2.0F, y - 28.0F, 13.0F, ClickGui.fade(style.over(), alpha));
      }
   }

   private void dock(class_332 context, int place, String name, int icon, boolean live, Runnable run, float alpha) {
      MenuStyle style = this.gui.style;
      float x = this.appAt(place)[0];
      float y = TOP + 607.0F;
      this.lids.orb(context, "dock " + place, icon, x, y, 25.0F, 0.0F, 0.0F, live, () -> {
         this.appX = x;
         this.appY = y;
         run.run();
      }, alpha);
      ClickGui.text(context, style.text, name, x - style.text.width(name, 14.0F) / 2.0F, y + 38.0F, 14.0F, ClickGui.fade(style.quiet, alpha));
   }

   private void page(class_332 context, List<Module> modules, boolean live, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle before = gui.style;
      MenuStyle style = gui.style = before.pupil();
      boolean searches = this.searches();
      int hits = gui.hits.size();
      this.lids.back(context, LEFT + 40.0F, TOP + 84.0F, live, () -> {
         if (searches) {
            gui.search = "";
            gui.searching = false;
         } else {
            this.back();
         }
      }, alpha);
      if (searches) {
         gui.searchBox(context, LEFT + 72.0F, TOP + 64.0F, alpha);
         String found = gui.search.isEmpty() ? "" : modules.size() + " found";
         ClickGui.text(context, style.text, found, LEFT + W - 24.0F - style.text.width(found, 16.0F), TOP + 84.0F, 16.0F, ClickGui.fade(style.quiet, alpha));
      } else {
         String title = ClickGui.SECTIONS[gui.section].name();
         ClickGui.text(context, style.display, title, LEFT + 74.0F, TOP + 84.0F, 28.0F, ClickGui.fade(style.ink, alpha));
         String count = gui.on(ClickGui.SECTIONS[gui.section].category()) + " of " + modules.size() + " on";
         ClickGui.text(context, style.text, count, LEFT + W - 24.0F - style.text.width(count, 16.0F), TOP + 85.0F, 16.0F, ClickGui.fade(style.quiet, alpha));
      }

      this.lids.rows(context, modules, X - ROWS / 2.0F, ROWS, ROW, LIST, LIST_END, Math.max(gui.switchedAt, this.entered + 180L), live, new Color(0x030304), alpha);
      if (!live && !searches) {
         gui.hits.subList(hits, gui.hits.size()).clear();
      }

      gui.style = before;
   }
}
