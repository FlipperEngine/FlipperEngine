package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.List;
import net.minecraft.class_332;
import net.minecraft.class_4587;

/**
 * The menu as a cursed book. Chrome claws hold it, an eye watches from its leather cover, and on the right page the paper is torn open where that eye looks
 * through: every module of the section has its part of the iris, and the pupil widens over the page to hold the settings. Another section turns the leaves.
 */
final class BookView implements View {
   private static final float SPINE = ClickGui.MIDDLE;
   private static final float PAGE = 536.0F;
   private static final float TOP = 164.0F;
   private static final float BOTTOM = 726.0F;
   private static final float MIDDLE = (TOP + BOTTOM) / 2.0F;
   private static final float EYE_X = SPINE + 272.0F;
   private static final float EYE_Y = MIDDLE + 2.0F;
   private static final float RIM = 212.0F;
   private static final float SMALL = 92.0F;
   private static final float ROW = 54.0F;
   private static final float LIST = TOP + 74.0F;
   private static final float LIST_END = BOTTOM - 22.0F;
   private static final float LIST_X = SPINE - PAGE + 44.0F;
   private static final float LIST_W = PAGE - 104.0F;
   private static final float TAB = 128.0F;
   private static final int FOLDS = 24;
   private static final int TORN = 96;
   /** How long a leaf is in the air, and how long after the one before it follows. */
   private static final double FLIGHT = 540.0;
   private static final double STEP = 52.0;
   /** When the parts of the opening begin: the clasps, the cover, the leaves behind it, and all that can be clicked. */
   private static final double CLASPS = 330.0;
   private static final double COVER = 450.0;
   private static final double LEAVES = 760.0;
   private static final double READY = 1060.0;
   private static final Picture PAPER = new Picture("gui/book-paper.png");
   private static final Picture LEATHER = new Picture("gui/book-leather.png");
   private static final Picture CLAW = new Picture("gui/book-claw.png");
   private static final Picture MIST = new Picture("gui/book-mist.png");
   /** Where something in the dark around the book opens its eyes: place and size */
   private static final float[][] WATCHERS = {
      {-92.0F, 214.0F, 44.0F}, {-48.0F, 262.0F, 26.0F}, {-104.0F, 392.0F, 30.0F}, {-60.0F, 640.0F, 48.0F}, {-112.0F, 702.0F, 28.0F},
      {1246.0F, 236.0F, 34.0F}, {1204.0F, 196.0F, 24.0F}, {1262.0F, 420.0F, 46.0F}, {1212.0F, 668.0F, 30.0F}, {1264.0F, 716.0F, 40.0F}
   };
   private static final float[] FINGERS = {292.0F, 366.0F, 436.0F, 502.0F};
   private static final float[] DRIPS = {-148.0F, -96.0F, -41.0F, 24.0F, 83.0F, 139.0F};
   private static final float[] TEAR = new float[TORN + 1];
   private static final float[] FLAPS = new float[TORN + 1];

   static {
      java.util.Random random = new java.util.Random(13);

      for (int i = 0; i < TORN; i++) {
         TEAR[i] = 4.0F + 9.0F * random.nextFloat();
         FLAPS[i] = i % 8 == 3 ? 22.0F + 18.0F * random.nextFloat() : 0.0F;
      }

      TEAR[TORN] = TEAR[0];
   }

   private final ClickGui gui;
   private final Lids lids;
   private final Embers embers = new Embers();
   private final Lids.Move settings = new Lids.Move(520.0);
   private Module last;
   private int section = -1;
   /** The leaves in the air: when they started, how many there are, and which way they go. */
   private long turnedAt;
   private int leaves;
   private int landed;
   private boolean forward;
   private boolean burst;
   /** What was on the left page before, for it to fade while the leaf comes over. */
   private List<Module> before = List.of();
   private int beforeSection;
   private List<Module> now = List.of();
   private long toggledAt;
   /** Where its heart is between two beats, the light on the pages, and when the eye shuts next. */
   private float pulse;
   private float light = 1.0F;
   private long blinkAt;

   BookView(ClickGui gui) {
      this.gui = gui;
      this.lids = new Lids(gui);
   }

   @Override
   public void begin() {
      this.settings.place(0.0F);
      this.last = null;
      this.section = this.gui.section;
      this.before = List.of();
      this.beforeSection = this.section;
      // The first leaves turn by themselves, behind the cover.
      this.turnedAt = this.gui.openedAt + (long)(LEAVES / ClickGui.pace());
      this.leaves = 3;
      this.landed = 0;
      this.forward = true;
      this.burst = false;
      this.toggledAt = 0L;
      this.pulse = 0.0F;
      this.blinkAt = this.gui.openedAt + 6500L;
      this.lids.reset();
      this.embers.clear();
      PAPER.prepare();
      LEATHER.prepare();
      CLAW.prepare();
      MIST.prepare();
      IrisView.VEINS.prepare();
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
      this.toggledAt = System.currentTimeMillis();
      this.pulse = 0.0F;
      if (!this.gui.keyboard) {
         this.embers.burst((float)this.gui.mx, (float)this.gui.my, 120.0F, 20.0F, module.isEnabled() ? 16 : 9, 110.0F, !module.isEnabled());
      }
   }

   /** The part of the iris under the mouse belongs to a module, too. */
   @Override
   public Module under(List<Module> modules) {
      double x = this.gui.mx - EYE_X;
      double y = this.gui.my - EYE_Y;
      double away = Math.hypot(x, y);
      if (this.gui.opened != null || modules.isEmpty() || away < SMALL + 6.0F || away > RIM || this.flying() || this.age() < READY + 200.0) {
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

   private float leafAt(int i) {
      float t = Lids.part(this.flight(), i * STEP, FLIGHT);
      // Slow to come up, and it falls the faster.
      return Lids.smooth((float)Math.pow(t, 1.15));
   }

   private boolean flying() {
      return !ClickGui.still() && this.flight() < FLIGHT + (this.leaves - 1) * STEP;
   }

   private static double clock() {
      return ClickGui.still() ? 0.0 : System.nanoTime() / 1.0E9;
   }

   /** Two beats close together, then a pause. */
   private float beat() {
      if (ClickGui.still()) {
         return 0.0F;
      }

      float p = this.pulse;
      return (float)(Math.exp(-Math.pow((p - 0.08) / 0.045, 2.0)) + 0.62 * Math.exp(-Math.pow((p - 0.27) / 0.06, 2.0)));
   }

   private float grip() {
      return ClickGui.still() ? 0.0F : (float)Math.max(0.0, 1.0 - (System.currentTimeMillis() - this.toggledAt) / 460.0);
   }

   /** How a page is bent: it sinks into the spine and rises in front of it. */
   private static float bend(float s) {
      return 15.0F * (float)Math.pow(1.0F - s, 5.0) - 10.0F * (float)Math.sin(Math.PI * Math.pow(s, 0.6));
   }

   private static float top(float x) {
      return TOP + bend(Math.min(1.0F, Math.abs(x - SPINE) / PAGE));
   }

   private static float bottom(float x) {
      return BOTTOM + bend(Math.min(1.0F, Math.abs(x - SPINE) / PAGE));
   }

   /** The colour the paper is laid in, with the light that falls on it there. */
   private Color sheet(float s, float light) {
      MenuStyle style = this.gui.style;
      float shade = this.light * light * (0.22F + 0.78F * (float)Math.pow(Math.sin(Math.PI / 2.0 * Math.min(1.0F, s * 3.0F)), 0.8)) * (1.0F - 0.26F * s);
      if (!style.dark()) {
         return ClickGui.mix(ClickGui.mix(Color.BLACK, style.quiet, 0.5F), ClickGui.mix(style.paper, Color.WHITE, 0.5F), 0.25F + 0.75F * Math.min(1.0F, shade));
      }

      Color lit = style.themed ? ClickGui.mix(Color.WHITE, style.accent, 0.34F) : new Color(0xF2F3F7);
      return ClickGui.mix(new Color(0x020203), lit, Math.min(1.0F, 0.30F * shade));
   }

   @Override
   public void draw(class_332 context, List<Module> modules, Module shown, float pane, float opening, float turned, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      double age = this.age();
      // The book falls onto the screen, its clasps spring open, and the cover is thrown over to the left.
      float rise = ClickGui.easeOut(age / 340.0);
      float clasps = Lids.smooth(Lids.part(age, CLASPS, 170.0));
      float cover = Lids.smooth((float)Math.pow(Lids.part(age, COVER, 520.0), 1.2));
      float ready = Lids.smooth(Lids.part(age, READY, 200.0));
      if (gui.section != this.section) {
         if (this.section >= 0) {
            this.turnedAt = System.currentTimeMillis();
            this.leaves = Math.min(7, 2 + 2 * Math.abs(gui.section - this.section));
            this.landed = 0;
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
      gui.eye.focus(cover < 1.0F && clasps > 0.0F ? 0.5 : gui.dragging != null ? 0.72 : focus ? 0.86 : 1.06);
      gui.eye.update(gui.delta, (gui.mx - SPINE) / 620.0, (gui.my - 46.0F) / 380.0);
      double clock = clock();
      // Candlelight, and a heart that goes faster while something is looked at
      float flame = (float)(Math.sin(clock * 7.1) * Math.sin(clock * 3.3 + 1.0) * Math.sin(clock * 1.7 + 2.0));
      this.light = 1.0F + 0.07F * flame - 0.30F * Math.max(0.0F, flame - 0.55F) / 0.45F;
      this.pulse += ClickGui.still() ? 0.0F : gui.delta * (focus || gui.opened != null ? 1.25F : 0.78F);
      this.pulse %= 1.0F;

      class_4587 pose = Draw.pose(context);
      float seen = alpha * Math.min(1.0F, rise * 1.5F);
      this.dark(context, clock, seen);
      pose.method_22903();
      double struck = Math.max(0.0, age - 290.0);
      double landing = age < 290.0 ? 0.0 : Math.exp(-struck / 75.0) * 9.0;
      double thrown = Math.max(0.0, age - COVER - 500.0);
      double slam = age < COVER + 500.0 ? 0.0 : Math.exp(-thrown / 80.0) * 7.0;
      float grip = this.grip();
      double shake = ClickGui.still() ? 0.0 : landing * Math.sin(struck / 11.0) + slam * Math.sin(thrown / 12.0) + 2.2 * grip * grip * Math.sin(age / 13.0);
      pose.method_46416(-PAGE / 2.0F * (1.0F - cover) + (float)shake * 0.6F, (1.0F - rise) * -300.0F + (float)shake, 0.0F);
      this.tabs(context, ready, alpha);
      this.bound(context, cover, seen);
      this.page(context, 1, seen);
      boolean open = cover >= 1.0F;
      if (open) {
         this.page(context, -1, seen);
         this.stitches(context, seen);
      }

      if (ready > 0.0F && gui.mx > SPINE - PAGE && gui.mx < SPINE + PAGE && gui.my > TOP && gui.my < BOTTOM) {
         // The mouse is a candle over the paper.
         float wide = 430.0F * (1.0F + 0.05F * flame);
         ClickGui.GLOW.draw(context, (float)gui.mx - wide / 2.0F, (float)gui.my - wide / 2.0F, wide, wide, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.themed ? style.accent : new Color(0xFFE9CF), (style.themed ? 0.13F : 0.075F) * ready * alpha).getRGB());
      }

      if (cover > 0.0F && deep < 1.0F) {
         this.right(context, modules, deep, seen);
      }

      if (deep > 0.0F && this.last != null) {
         float far = (float)Math.hypot(PAGE, BOTTOM - TOP) * 0.62F;
         float radius = SMALL + (far - SMALL) * deep;
         this.lids.widen(context, EYE_X, EYE_Y, radius, SPINE + 10.0F, SPINE + PAGE - 9.0F, x -> top(x) + 9.0F, x -> bottom(x) - 9.0F, alpha * Math.min(1.0F, deep * 6.0F));
         float told = Math.max(0.0F, deep * 2.4F - 1.4F);
         if (told > 0.0F) {
            this.halo(context, told * alpha);
            this.lids.settings(context, this.last, EYE_X, TOP + 26.0F, BOTTOM - 24.0F, gui.opened == this.last && deep >= 1.0F && !flying, alpha * told);
         }
      }

      if (open) {
         if (flying) {
            float left = 1.0F - Lids.smooth(Lids.part(this.flight(), 40.0, 240.0));
            this.names(context, this.before, ClickGui.SECTIONS[this.beforeSection], 0L, false, this.before.isEmpty() ? 0.0F : alpha * left);
         } else {
            this.left(context, modules, ready >= 1.0F, alpha * ready);
         }
      }

      if (cover > 0.0F && cover < 1.0F) {
         // Something shines out as it opens.
         float out = (float)Math.sin(Math.PI * cover);
         ClickGui.GLOW.draw(context, SPINE - 420.0F, MIDDLE - 480.0F, 1080.0F, 960.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, (style.themed ? 0.50F : 0.24F) * out * alpha).getRGB());
         if (!this.burst) {
            this.burst = true;
            this.embers.burst(SPINE + 120.0F, MIDDLE, 260.0F, 460.0F, 42, 260.0F, false);
         }
      }

      if (flying) {
         this.fly(context, open, alpha);
      }

      if (!open) {
         this.cover(context, cover, clasps, seen);
      }

      this.claws(context, age, clock, grip, alpha);
      if (deep < 1.0F && ready > 0.0F) {
         this.embers.rise(EYE_X, EYE_Y + RIM * 0.7F, RIM * 1.7F, 5.0F, gui.delta);
      }

      this.embers.rise(SPINE, BOTTOM + 20.0F, PAGE * 2.2F, 7.0F * ready, gui.delta);
      this.embers.draw(context, this.lids, style.themed ? ClickGui.mix(style.accent, Colors.other(), 0.45F) : new Color(0xDCE4F0), style.dark() ? new Color(0x8C8A88) : new Color(0x4A4644), gui.delta, alpha);

      for (int i = 0; i < 5; i++) {
         float x = SPINE - 640.0F + i * 320.0F + 60.0F * (float)Math.sin(clock * 0.21 + i * 1.7);
         this.mist(context, x, BOTTOM + 34.0F, 430.0F, (float)(clock * (i % 2 == 0 ? 3.0 : -4.0) + i * 70.0), 0.15F * seen);
      }

      pose.method_22909();
      if (ready > 0.0F) {
         float total = Math.min(gui.width - 40.0F, 1408.0F);
         gui.top(context, (ClickGui.WIDTH - total) / 2.0F, total, alpha * ready, "Left click: on or off      Right click: settings      Tab: next page");
      }
   }

   // Around the book

   private void mist(class_332 context, float x, float y, float wide, float angle, float alpha) {
      MenuStyle style = this.gui.style;
      Color color = style.themed ? ClickGui.mix(ClickGui.mix(style.paper, style.accent, 0.42F), Color.GRAY, 0.12F) : new Color(0x8E949E);
      MIST.draw(context, x - wide / 2.0F, y - wide * 0.31F, wide, wide * 0.62F, 0.0F, 0.0F, 1.0F, 1.0F, (float)Math.sin(Math.toRadians(angle)) * 14.0F, ClickGui.fade(color, alpha).getRGB());
   }

   /** What is behind it: a deep shadow, mist, and others that watch. They shut their eyes when the mouse comes near. */
   private void dark(class_332 context, double clock, float alpha) {
      ClickGui gui = this.gui;
      MenuStyle style = gui.style;
      ClickGui.GLOW.draw(context, SPINE - 960.0F, MIDDLE - 620.0F, 1920.0F, 1280.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(Color.BLACK, (style.dark() ? 0.80F : 0.42F) * alpha).getRGB());

      for (int i = 0; i < 8; i++) {
         float x = SPINE + (i % 2 == 0 ? -1.0F : 1.0F) * (540.0F + 80.0F * (float)Math.sin(clock * 0.17 + i * 2.3));
         float y = 210.0F + i * 68.0F + 36.0F * (float)Math.sin(clock * 0.23 + i);
         this.mist(context, x, y, 520.0F, (float)(clock * 5.0 + i * 47.0), 0.17F * alpha);
      }

      for (int i = 0; i < WATCHERS.length; i++) {
         float[] one = WATCHERS[i];
         double period = 7.0 + i * 0.83;
         double at = (clock + i * 3.7) % period / period;
         boolean shy = Math.hypot(gui.mx - one[0], gui.my - one[1]) < 105.0;
         boolean up = at > 0.30 && at < 0.92 && !(at > 0.58 && at < 0.58 + 0.16 / period) && !shy;
         float open = gui.glide(List.of("watcher", i), up ? 1.0F : 0.0F, shy ? 26.0F : 11.0F);
         if (open > 0.02F) {
            float look = Math.max(-1.0F, Math.min(1.0F, (float)(gui.mx - one[0]) / 500.0F));
            float x = one[0] + 3.0F * look;
            float glow = one[2] * 2.7F;
            ClickGui.GLOW.draw(context, x - glow / 2.0F, one[1] - glow * 0.36F, glow, glow * 0.72F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(style.accent, 0.20F * open * alpha).getRGB());
            ClickGui.peek(context, x - one[2] / 2.0F, one[1], one[2], open, ClickGui.fade(ClickGui.mix(style.accent, Color.WHITE, 0.15F), (style.dark() ? 0.62F : 0.8F) * open * alpha));
         }
      }
   }

   /** Fingers of chrome that come over the edges. They drum when nothing happens, and tighten when a module is switched. */
   private void claws(class_332 context, double age, double clock, float grip, float alpha) {
      MenuStyle style = this.gui.style;
      Color metal = style.themed ? ClickGui.mix(new Color(0xB9B9BE), style.accent, 0.30F) : new Color(0xD2D3D8);

      for (int pass = 0; pass < 2; pass++) {
         for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < FINGERS.length; i++) {
               float come = ClickGui.easeOut((age - READY + 120.0 - i * 75.0 - (side > 0 ? 45.0 : 0.0)) / 420.0);
               if (come <= 0.0F) {
                  continue;
               }

               double drum = (clock + (side > 0 ? 3.1 : 0.0)) % 6.4 - i * 0.13;
               float lift = drum > 0.0 && drum < 0.30 ? (float)Math.sin(Math.PI * drum / 0.30) : 0.0F;
               float breathe = 1.4F * (float)Math.sin(clock * 1.3 + i * 0.8 + side);
               float w = 214.0F - 8.0F * Math.abs(i - 1.3F);
               float h = w * 0.375F;
               float in = (i == 0 || i == 3 ? -9.0F : 0.0F) - 92.0F * (1.0F - come) + 9.0F * grip * grip + breathe;
               float x = side < 0 ? SPINE - PAGE - 158.0F + in : SPINE + PAGE + 158.0F - in - w;
               float y = FINGERS[i] - h / 2.0F - 7.0F * lift + 40.0F;
               float angle = (-13.0F + i * 8.5F - 9.0F * lift + 4.0F * grip) * -side;
               if (pass == 0) {
                  CLAW.draw(context, x + 5.0F, y + 11.0F - 3.0F * grip + 5.0F * lift, w, h, side < 0 ? 0.0F : 1.0F, 0.0F, side < 0 ? 1.0F : 0.0F, 1.0F, angle, ClickGui.fade(Color.BLACK, 0.62F * come * alpha).getRGB());
               } else {
                  CLAW.draw(context, x, y, w, h, side < 0 ? 0.0F : 1.0F, 0.0F, side < 0 ? 1.0F : 0.0F, 1.0F, angle, ClickGui.fade(metal, come * alpha).getRGB());
               }
            }
         }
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
         // Where it goes in between the leaves it is dark.
         this.lids.dusk(context, x, w, 160.0F, -26.0F, Color.BLACK, 0.7F * alpha * come);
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

   /** The thread that holds the leaves, down in the fold. */
   private void stitches(class_332 context, float alpha) {
      int none = ClickGui.fade(Color.BLACK, 0.0F).getRGB();
      int full = ClickGui.fade(Color.BLACK, 0.66F * alpha).getRGB();
      this.lids.column(SPINE - 74.0F, TOP + 2.0F, BOTTOM + 2.0F, none, SPINE, TOP + 14.0F, BOTTOM + 14.0F, full);
      this.lids.column(SPINE, TOP + 14.0F, BOTTOM + 14.0F, full, SPINE + 74.0F, TOP + 2.0F, BOTTOM + 2.0F, none);
      this.lids.columns(context);
      Color thread = ClickGui.mix(this.gui.style.accent, Color.GRAY, 0.35F);

      for (int i = 0; i < 9; i++) {
         float y = TOP + 44.0F + i * 60.0F;
         this.lids.line(context, new float[]{SPINE - 9.0F, y - 5.0F, SPINE + 9.0F, y + 5.0F}, 2, 3.4F, ClickGui.fade(Color.BLACK, 0.8F * alpha));
         this.lids.line(context, new float[]{SPINE - 8.0F, y - 6.0F, SPINE + 8.0F, y + 3.0F}, 2, 1.9F, ClickGui.fade(thread, 0.75F * alpha));
      }
   }

   private void page(class_332 context, int side, float alpha) {
      int parts = 40;

      for (int i = 0; i < parts; i++) {
         float s = i / (float)parts;
         float s2 = (i + 1) / (float)parts;
         float x = SPINE + side * s * PAGE;
         float x2 = SPINE + side * s2 * PAGE;
         this.lids.piece(x, top(x), x, bottom(x), x2, top(x2), x2, bottom(x2), s, s2, ClickGui.fade(this.sheet(s, 1.0F), alpha).getRGB(), ClickGui.fade(this.sheet(s2, 1.0F), alpha).getRGB());
      }

      this.lids.flush(context, PAPER, false);
      float[] over = new float[82];

      for (int i = 0; i <= 40; i++) {
         over[i * 2] = SPINE + side * i / 40.0F * PAGE;
         over[i * 2 + 1] = top(over[i * 2]);
      }

      this.lids.line(context, over, 41, 1.4F, ClickGui.fade(this.gui.style.ink, 0.24F * alpha));
   }

   // The leaves

   private void fly(class_332 context, boolean open, float alpha) {
      int down = 0;

      for (int i = 0; i < this.leaves; i++) {
         float t = this.leafAt(i);
         down += t >= 1.0F ? 1 : 0;
         if (t > 0.0F && t < 1.0F && open) {
            this.shadow(context, this.forward ? t : 1.0F - t, alpha);
         }
      }

      if (down > this.landed) {
         this.landed = down;
         this.embers.burst(SPINE + (this.forward ? -PAGE * 0.72F : PAGE * 0.72F), MIDDLE, 260.0F, BOTTOM - TOP, 7, 95.0F, true);
      }

      // The last to start lies lowest while they rise, and highest once they have gone over.
      for (int i = this.leaves - 1; i >= 0; i--) {
         float t = this.leafAt(i);
         if (t < 0.5F && t > 0.0F) {
            this.leaf(context, this.forward ? t : 1.0F - t, i, alpha);
         }
      }

      for (int i = 0; i < this.leaves && open; i++) {
         float t = this.leafAt(i);
         if (t >= 0.5F) {
            this.leaf(context, this.forward ? t : 1.0F - t, i, alpha);
         }
      }
   }

   /** What a leaf in the air keeps the light from: dark at the spine, soft where it ends. */
   private void shadow(class_332 context, float t, float alpha) {
      float up = (float)Math.sin(Math.PI * t);
      float side = t < 0.5F ? 1.0F : -1.0F;
      float reach = Math.min(PAGE - 4.0F, PAGE * Math.abs((float)Math.cos(Math.PI * t)) + 150.0F * up);
      float soft = 40.0F + 130.0F * up;
      int full = ClickGui.fade(Color.BLACK, 0.34F * up * alpha).getRGB();
      int none = ClickGui.fade(Color.BLACK, 0.0F).getRGB();
      float from = SPINE + side * Math.max(0.0F, reach - soft);
      float to = SPINE + side * reach;
      this.lids.column(SPINE, top(SPINE), bottom(SPINE), full, from, top(from), bottom(from), full);
      this.lids.column(from, top(from), bottom(from), full, to, top(to), bottom(to), none);
      this.lids.columns(context);
   }

   /** A leaf in the air: 0 is flat on the right, 1 flat on the left. Its free edge runs ahead, one corner before the other. */
   private void leaf(class_332 context, float t, int number, float alpha) {
      Folded folded = this.fold(context, t, 1.02F, PAGE, 0.0F, alpha, number);
      Color ink = ClickGui.fade(this.gui.style.ink, 0.26F * alpha);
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
            float to = SMALL + 60.0F + 50.0F * (i * 7 % 5) / 4.0F;
            folded.at((EYE_X - SPINE + (float)Math.cos(angle) * from) / PAGE, EYE_Y + (float)Math.sin(angle) * from, ray, 0);
            folded.at((EYE_X - SPINE + (float)Math.cos(angle) * to) / PAGE, EYE_Y + (float)Math.sin(angle) * to, ray, 2);
            this.lids.soft(ray, 1.3F, ink.getRGB());
         }

         this.lids.columns(context);
      } else {
         // Its back is the page with the names.
         float[] row = new float[26];

         for (int i = 0; i < 8; i++) {
            for (int j = 0; j <= 12; j++) {
               folded.at((60.0F + (LIST_W - 40.0F) * (1.0F - (1.0F - j / 12.0F) * (i == 0 ? 0.35F : 1.0F))) / PAGE, LIST + (i == 0 ? -34.0F : -27.0F + i * (ROW + 8.0F)), row, j * 2);
            }

            this.lids.line(context, row, 13, i == 0 ? 3.0F : 1.6F, ink);
         }
      }
   }

   /** Where the parts of a bent leaf are, from the spine to its free edge; above and below they need not be over each other. */
   private record Folded(float[] x, float[] top, float[] xb, float[] bottom) {
      void at(float s, float y, float[] to, int index) {
         float place = Math.max(0.0F, Math.min(1.0F, s)) * FOLDS;
         int i = Math.min(FOLDS - 1, (int)place);
         float part = place - i;
         float down = (y - TOP) / (BOTTOM - TOP);
         float a = this.x[i] + (this.x[i + 1] - this.x[i]) * part;
         float b = this.xb[i] + (this.xb[i + 1] - this.xb[i]) * part;
         float up = this.top[i] + (this.top[i + 1] - this.top[i]) * part;
         float under = this.bottom[i] + (this.bottom[i + 1] - this.bottom[i]) * part;
         to[index] = a + (b - a) * down;
         to[index + 1] = up + (under - up) * down;
      }
   }

   /** @param number which of the leaves it is, or -1 for the cover */
   private Folded fold(class_332 context, float t, float curl, float wide, float more, float alpha, int number) {
      MenuStyle style = this.gui.style;
      boolean board = number < 0;
      float[][] xs = new float[2][FOLDS + 1];
      float[][] ys = new float[2][FOLDS + 1];
      float[] turn = new float[FOLDS + 1];
      float way = this.forward || board ? 1.0F : -1.0F;
      double middleTurn = Math.PI * t;

      for (int edge = 0; edge < 2; edge++) {
         // The lower corner is what a finger takes; the upper one follows.
         float ahead = board ? 0.0F : way * (edge == 0 ? -0.075F : 0.055F) * (float)Math.sin(middleTurn) * (number % 2 == 0 ? 1.0F : 0.4F);
         double phi = Math.PI * Math.max(0.0F, Math.min(1.0F, t + ahead));
         float x = 0.0F;
         float z = 0.0F;
         float before = 0.0F;

         for (int i = 0; i <= FOLDS; i++) {
            float s = i / (float)FOLDS;
            float flutter = board ? 0.0F : 0.10F * (float)(Math.sin(s * 6.5 - t * 15.0 + number) * Math.sin(phi));
            float angle = (float)(phi + way * curl * Math.sin(phi) * (s - 0.45F)) + flutter * s;
            if (i > 0) {
               x += (float)Math.cos((angle + before) / 2.0F) * wide / FOLDS;
               z += (float)Math.sin((angle + before) / 2.0F) * wide / FOLDS;
            }

            before = angle;
            turn[i] = edge == 0 ? angle : (turn[i] + angle) / 2.0F;
            float near = 1.0F / (1.0F - Math.max(0.0F, z) / 2200.0F);
            float flat = board ? 0.0F : 1.0F - (float)Math.sin(phi);
            xs[edge][i] = SPINE + x * near;
            ys[edge][i] = MIDDLE + ((edge == 0 ? TOP - more : BOTTOM + more) - MIDDLE) * near + bend(s) * flat;
         }
      }

      Folded folded = new Folded(xs[0], ys[0], xs[1], ys[1]);
      boolean outside = board && middleTurn < Math.PI / 2.0;
      int color = 0;

      for (int i = 0; i <= FOLDS; i++) {
         float s = i / (float)FOLDS;
         float flat = 1.0F - (float)Math.sin(middleTurn);
         float light = 0.42F + 1.55F * (float)Math.pow(Math.max(0.0, Math.sin(turn[i] + 0.35)), 2.0);
         Color hide = style.themed ? ClickGui.mix(Color.WHITE, style.accent, 0.30F) : Color.WHITE;
         Color skin = outside ? ClickGui.mix(Color.BLACK, hide, Math.min(1.0F, 0.72F * light + 0.36F * flat)) : this.sheet(Math.max(0.05F, s), light + 0.42F * flat);
         int next = ClickGui.fade(skin, alpha).getRGB();
         if (i > 0) {
            this.lids.piece(xs[0][i - 1], ys[0][i - 1], xs[1][i - 1], ys[1][i - 1], xs[0][i], ys[0][i], xs[1][i], ys[1][i], (i - 1) / (float)FOLDS, s, color, next);
         }

         color = next;
      }

      this.lids.flush(context, outside ? LEATHER : PAPER, false);
      float[] over = new float[(FOLDS + 1) * 2];

      for (int i = 0; i <= FOLDS; i++) {
         over[i * 2] = xs[0][i];
         over[i * 2 + 1] = ys[0][i];
      }

      Color rim = ClickGui.mix(Color.WHITE, style.accent, 0.5F);
      this.lids.line(context, over, FOLDS + 1, 1.5F, ClickGui.fade(rim, 0.38F * alpha));
      this.lids.line(context, new float[]{xs[0][FOLDS], ys[0][FOLDS], xs[1][FOLDS], ys[1][FOLDS]}, 2, 2.0F, ClickGui.fade(rim, 0.62F * alpha));
      return folded;
   }

   /** The front board: stitched skin around an eye. Two clasps spring off it before it opens. */
   private void cover(class_332 context, float t, float clasps, float alpha) {
      MenuStyle style = this.gui.style;
      if (t > 0.0F) {
         this.shadow(context, t, alpha);
      }

      this.fold(context, t, 0.0F, PAGE + 14.0F, 7.0F, alpha, -1);
      float seen = Math.max(0.0F, 1.0F - t * 3.0F);
      if (seen > 0.0F) {
         float squeezed = (float)Math.cos(Math.PI * t);
         float x = SPINE + (PAGE + 14.0F) / 2.0F * squeezed;
         float y = TOP + (BOTTOM - TOP) * 0.47F;
         float tall = 274.0F * squeezed * (1.0F + 0.10F * clasps);
         ClickGui.GLOW.draw(context, x - tall, y - tall * 0.66F, tall * 2.0F, tall * 1.32F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(Color.BLACK, 0.85F * seen * alpha).getRGB());
         this.gui.eye(context, x, y, tall, alpha * seen, 1.0F);
         String name = "FlipperEngine";
         float size = 32.0F;
         float at = x - style.display.width(name, size) / 2.0F;
         ClickGui.text(context, style.display, name, at + 1.5F, TOP + 72.0F, size, ClickGui.fade(Color.BLACK, 0.9F * seen * alpha));
         ClickGui.text(context, style.display, name, at, TOP + 70.0F, size, ClickGui.fade(ClickGui.mix(Color.WHITE, style.accent, style.themed ? 0.35F : 0.0F), 0.82F * seen * alpha));
      }

      if (clasps < 1.0F) {
         for (int i = 0; i < 2; i++) {
            float w = 104.0F;
            float x = SPINE + PAGE - 62.0F + 90.0F * clasps;
            float y = TOP + 104.0F + i * 320.0F - 60.0F * clasps * (i == 0 ? 1.0F : -1.0F);
            float angle = 64.0F * clasps * (i == 0 ? 1.0F : -1.0F);
            float left = alpha * (1.0F - clasps);
            ClickGui.CARD_ON.draw(context, x + 4.0F, y + 7.0F, w, 40.0F, 0.0F, 0.0F, 1.0F, 1.0F, angle, ClickGui.fade(Color.BLACK, 0.6F * left).getRGB());
            ClickGui.CARD_ON.draw(context, x, y, w, 40.0F, 0.0F, 0.0F, 1.0F, 1.0F, angle, ClickGui.fade(ClickGui.mix(new Color(0x8A8C93), style.accent, style.themed ? 0.35F : 0.0F), left).getRGB());
            ClickGui.peek(context, x + 20.0F, y + 20.0F, 28.0F, 0.25F + clasps, ClickGui.fade(new Color(0x0A0A0C), left));
         }
      }
   }

   private void left(class_332 context, List<Module> modules, boolean live, float alpha) {
      ClickGui gui = this.gui;
      long begun = Math.max(gui.switchedAt, Math.max(this.turnedAt + (long)((FLIGHT * 0.8 + (this.leaves - 1) * STEP) / ClickGui.pace()), gui.openedAt + (long)(READY / ClickGui.pace())));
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
      if (!ClickGui.still()) {
         // The writing does not hold still.
         double t = clock();
         float loose = (float)(Math.sin(t * 5.3) * Math.sin(t * 2.1 + 1.0));
         float torn = Math.abs(loose) > 0.72F ? 5.0F : 2.0F;
         ClickGui.text(context, style.display, title, LIST_X + 2.0F + torn * loose, TOP + 41.0F + 1.4F * loose, 30.0F, ClickGui.fade(style.themed ? style.accent : style.quiet, 0.42F * come * alpha));
      }

      // The burnt edge of the paper is dark in light colours, too.
      Color ink = style.dark() ? style.ink : Color.WHITE;
      float at = LIST_X + 2.0F - (1.0F - come) * 18.0F;
      ClickGui.text(context, style.display, title, at + 1.5F, TOP + 42.0F, 30.0F, ClickGui.fade(Color.BLACK, 0.8F * come * alpha));
      ClickGui.text(context, style.display, title, at, TOP + 40.0F, 30.0F, ClickGui.fade(ink, come * alpha));
      String count = searches ? modules.size() + " found" : gui.on(section.category()) + " of " + modules.size() + " on";
      ClickGui.text(context, style.text, count, LIST_X + LIST_W - 2.0F - style.text.width(count, 17.0F), TOP + 41.0F, 17.0F, ClickGui.fade(style.dark() ? style.quiet : ink, come * alpha));
      this.lids.rows(context, modules, LIST_X, LIST_W, ROW, LIST, LIST_END, begun, live, null, alpha);
   }

   // The eye in the page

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

      float beat = this.beat();
      float breath = ClickGui.still() ? 0.0F : 2.0F * (float)Math.sin(System.nanoTime() / 1.3E9);
      float pupil = SMALL + breath + 3.5F * beat + 24.0F * gui.glide("page pupil", focus != null ? 1.0F : 0.0F, 13.0F);
      float x = EYE_X + (float)gui.eye.lookX() * 6.0F;
      float y = EYE_Y + (float)gui.eye.lookY() * 6.0F;
      float around = alpha * Math.max(0.0F, 1.0F - deep * 3.0F);
      this.veins(context, beat, around);
      this.drips(context, around);
      this.tear(context, alpha);
      this.lids.disc(context, EYE_X, EYE_Y, RIM + 2.0F, ClickGui.fade(Color.BLACK, alpha));
      this.lids.iris(context, x, y, pupil, pupil, true, RIM - 4.0F, 0.95F, (cos, sin, down) -> {
         if (count == 0) {
            return 0.0F;
         }

         float at = turn(cos, sin) * count;
         int index = Math.min(count - 1, (int)at);
         float side = Math.min(at - index, index + 1.0F - at) * (float)(2.0 * Math.PI * RIM / count);
         return light[index] * Lids.smooth(side / 14.0F) * Lids.smooth(down * 9.0F) * (1.0F - 0.25F * down) + 0.10F * beat * (1.0F - down);
      }, alpha);
      // It lies deep behind the paper: the edge throws its shadow onto it.
      this.lids.ring(EYE_X, EYE_Y, RIM - 62.0F, RIM + 3.0F, ClickGui.fade(Color.BLACK, 0.0F).getRGB(), ClickGui.fade(Color.BLACK, 0.92F * alpha).getRGB());
      this.lids.ring(EYE_X, EYE_Y - 26.0F, RIM - 40.0F, RIM - 23.0F, ClickGui.fade(Color.BLACK, 0.0F).getRGB(), ClickGui.fade(Color.BLACK, 0.30F * alpha).getRGB());
      this.lids.columns(context);
      this.lids.disc(context, x, y, pupil, ClickGui.fade(Color.BLACK, alpha));
      ClickGui.GLOW.draw(context, x + 58.0F, y - 146.0F, 92.0F, 74.0F, 0.0F, 0.0F, 1.0F, 1.0F, 34.0F, ClickGui.fade(Color.WHITE, 0.20F * alpha).getRGB());
      float says = alpha * Math.max(0.0F, 1.0F - deep * 5.0F);
      if (says > 0.0F) {
         this.tell(context, modules, focus, count, x, y, says);
      }

      this.blink(context, deep, alpha);
   }

   /** How far along a direction the page goes. */
   private static float room(float cos, float sin) {
      float across = cos > 0.0F ? (SPINE + PAGE - 16.0F - EYE_X) / cos : cos < 0.0F ? (EYE_X - SPINE - 12.0F) / -cos : 1.0E4F;
      float down = sin > 0.0F ? (BOTTOM - 16.0F - EYE_Y) / sin : sin < 0.0F ? (EYE_Y - TOP - 14.0F) / -sin : 1.0E4F;
      return Math.min(across, down);
   }

   /** Veins that grow out of the hole into the paper; every beat runs along them. */
   private void veins(class_332 context, float beat, float alpha) {
      MenuStyle style = this.gui.style;
      if (!style.dark() || alpha <= 0.0F) {
         return;
      }

      Color blood = style.themed ? style.accent : new Color(0xA9B4C6);
      int black = 0xFF000000;
      float near = (0.34F + 0.60F * beat) * alpha;
      float run = ClickGui.still() ? 0.0F : (float)Math.exp(-Math.pow((this.pulse - 0.40) / 0.12, 2.0));
      int in = ClickGui.mix(Color.BLACK, blood, Math.min(1.0F, near)).getRGB();
      int mid = ClickGui.mix(Color.BLACK, blood, Math.min(1.0F, (0.20F + 0.55F * run) * alpha)).getRGB();

      for (int i = 0; i < 120; i++) {
         double a = 2.0 * Math.PI * i / 120.0;
         double b = 2.0 * Math.PI * (i + 1) / 120.0;
         float u = i % 60 / 60.0F;

         for (int band = 0; band < 2; band++) {
            for (int c = 0; c < 4; c++) {
               boolean second = c == 1 || c == 2;
               float cos = (float)Math.cos(second ? b : a);
               float sin = (float)Math.sin(second ? b : a);
               float far = Math.max(0.0F, Math.min(170.0F, room(cos, sin) - RIM));
               float down = (band + (c < 2 ? 0 : 1)) / 2.0F;
               float r = RIM + far * down;
               this.lids.put(EYE_X + cos * r, EYE_Y + sin * r, second ? u + 1.0F / 60.0F : u, 1.0F - down * far / 170.0F, down == 0.0F ? in : down < 1.0F ? mid : black);
            }
         }
      }

      this.lids.flush(context, IrisView.VEINS, true);
   }

   /** The hole itself: torn fibres around it, and scraps of paper that were bent outwards. */
   private void tear(class_332 context, float alpha) {
      float wide = (RIM + 84.0F) * 2.0F;
      ClickGui.GLOW.draw(context, EYE_X - wide / 2.0F, EYE_Y - wide / 2.0F + 6.0F, wide, wide, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ClickGui.fade(Color.BLACK, 0.75F * alpha).getRGB());
      int fibre = ClickGui.fade(this.sheet(0.45F, 2.3F), alpha).getRGB();
      int dark = ClickGui.fade(Color.BLACK, alpha).getRGB();
      int none = ClickGui.fade(Color.BLACK, 0.0F).getRGB();

      for (int i = 0; i < TORN; i++) {
         double a = 2.0 * Math.PI * i / TORN;
         double b = 2.0 * Math.PI * (i + 1) / TORN;
         float ca = (float)Math.cos(a);
         float sa = (float)Math.sin(a);
         float cb = (float)Math.cos(b);
         float sb = (float)Math.sin(b);
         float ra = RIM + TEAR[i];
         float rb = RIM + TEAR[i + 1];
         this.lids.put(EYE_X + ca * (RIM - 3.0F), EYE_Y + sa * (RIM - 3.0F), 0.5F, 0.5F, dark);
         this.lids.put(EYE_X + cb * (RIM - 3.0F), EYE_Y + sb * (RIM - 3.0F), 0.5F, 0.5F, dark);
         this.lids.put(EYE_X + cb * rb, EYE_Y + sb * rb, 0.5F, 0.5F, fibre);
         this.lids.put(EYE_X + ca * ra, EYE_Y + sa * ra, 0.5F, 0.5F, fibre);
      }

      for (int i = 0; i < TORN; i++) {
         if (FLAPS[i] > 0.0F) {
            double middle = 2.0 * Math.PI * (i + 0.5) / TORN;
            double half = 2.0 * Math.PI * (1.5 + i % 3 * 0.45) / TORN;
            float lift = FLAPS[i] + 3.0F * this.beat();
            float tipX = EYE_X + (float)Math.cos(middle + half * 0.35) * Math.min(RIM + lift, room((float)Math.cos(middle), (float)Math.sin(middle)));
            float tipY = EYE_Y + (float)Math.sin(middle + half * 0.35) * Math.min(RIM + lift, room((float)Math.cos(middle), (float)Math.sin(middle)));
            float r = RIM + 2.0F;
            float ax = EYE_X + (float)Math.cos(middle - half) * r;
            float ay = EYE_Y + (float)Math.sin(middle - half) * r;
            float bx = EYE_X + (float)Math.cos(middle + half) * r;
            float by = EYE_Y + (float)Math.sin(middle + half) * r;
            float cx = EYE_X + (float)Math.cos(middle) * (r - 2.0F);
            float cy = EYE_Y + (float)Math.sin(middle) * (r - 2.0F);
            this.lids.corner(ax + 5.0F, ay + 10.0F, dark, bx + 5.0F, by + 10.0F, dark, tipX + 6.0F, tipY + 13.0F, none);
            float bright = 0.95F + 0.6F * (float)Math.sin(middle * 2.0 + 0.7);
            int one = ClickGui.fade(this.sheet(0.45F, bright), alpha).getRGB();
            int two = ClickGui.fade(this.sheet(0.45F, bright * 0.45F), alpha).getRGB();
            int tip = ClickGui.fade(this.sheet(0.45F, bright * 1.35F), alpha).getRGB();
            this.lids.corner(ax, ay, two, cx, cy, one, tipX, tipY, tip);
            this.lids.corner(cx, cy, two, bx, by, two, tipX, tipY, one);
         }
      }

      this.lids.columns(context);
   }

   /** It runs down from the hole, slower and slower, and now and then a drop lets go. */
   private void drips(class_332 context, float alpha) {
      MenuStyle style = this.gui.style;
      double wet = Math.max(0.0, this.age() - READY);
      if (alpha <= 0.0F) {
         return;
      }

      Color ink = style.themed ? ClickGui.mix(Color.BLACK, style.accent, 0.62F) : new Color(0x9BA3AF);

      for (int i = 0; i < DRIPS.length; i++) {
         float x = EYE_X + DRIPS[i];
         float from = EYE_Y + (float)Math.sqrt(RIM * RIM - DRIPS[i] * DRIPS[i]) - 2.0F;
         float most = Math.min(BOTTOM - 22.0F - from, 34.0F + i * 37 % 5 * 14.0F);
         float length = most * (1.0F - (float)Math.exp(-wet / (1900.0 + i * 37 % 4 * 900.0)));
         float end = from + length;
         float thick = 2.6F + i % 3 * 0.7F;
         this.lids.line(context, new float[]{x, from, x + 0.8F, from + length * 0.5F, x, end}, 3, thick + 1.6F, ClickGui.fade(Color.BLACK, 0.55F * alpha));
         this.lids.line(context, new float[]{x, from, x + 0.8F, from + length * 0.5F, x, end}, 3, thick, ClickGui.fade(ink, alpha));
         ClickGui.dot(context, ClickGui.fade(ink, alpha), x, end, thick * 1.25F);
         ClickGui.dot(context, ClickGui.fade(Color.WHITE, 0.55F * alpha), x - 1.0F, end - 1.2F, 1.0F);
         double period = 5.0 + i * 1.3;
         double at = (clock() + i * 2.1) % period;
         if (wet > 3000.0 && at < 0.75 && !ClickGui.still()) {
            float fall = end + (float)(at * at) * 420.0F;
            ClickGui.dot(context, ClickGui.fade(ink, alpha * (float)(1.0 - at / 0.75)), x, fall, thick * 1.1F);
         }
      }
   }

   /** Two lids of old skin that shut over the hole for a moment, and open when the leaves have come down. */
   private void blink(class_332 context, float deep, float alpha) {
      long now = System.currentTimeMillis();
      double at = (now - this.blinkAt) * ClickGui.pace();
      if (at > 330.0) {
         this.blinkAt = now + (long)Embers.any(5200.0, 11000.0);
      }

      float open = ClickGui.still() || at < 0.0 || at > 330.0 || deep > 0.0F ? 1.0F : at < 120.0 ? 1.0F - Lids.smooth((float)at / 120.0F) : Lids.smooth((float)(at - 120.0) / 210.0F);
      double since = this.flight() - (this.leaves - 1) * STEP - FLIGHT * 0.55;
      if (!ClickGui.still() && deep <= 0.0F) {
         open = Math.min(open, Lids.smooth((float)Math.max(0.0, since / 460.0)));
      }

      if (open >= 1.0F) {
         return;
      }

      int parts = 56;
      float r = RIM + 5.0F;
      float[] over = new float[parts * 2 + 2];
      int skin = ClickGui.fade(this.sheet(0.4F, 1.5F), alpha).getRGB();
      int edge = ClickGui.fade(this.sheet(0.4F, 0.35F), alpha).getRGB();
      float[] under = new float[parts * 2 + 2];

      for (int i = 0; i <= parts; i++) {
         float side = 2.0F * i / parts - 1.0F;
         float half = r * (float)Math.sqrt(Math.max(0.0F, 1.0F - side * side));
         float gap = half * Lids.gap(side, open);
         float line = EYE_Y + half * 0.22F * (1.0F - open);
         over[i * 2] = under[i * 2] = EYE_X + side * r;
         over[i * 2 + 1] = Math.max(EYE_Y - half, line - gap);
         under[i * 2 + 1] = Math.min(EYE_Y + half, line + gap);
      }

      for (int i = 0; i < parts; i++) {
         float side = 2.0F * i / parts - 1.0F;
         float next = 2.0F * (i + 1) / parts - 1.0F;
         float a = r * (float)Math.sqrt(Math.max(0.0F, 1.0F - side * side));
         float b = r * (float)Math.sqrt(Math.max(0.0F, 1.0F - next * next));
         this.lid(over[i * 2], EYE_Y - a, over[i * 2 + 1], over[i * 2 + 2], EYE_Y - b, over[i * 2 + 3], i / (float)parts, (i + 1.0F) / parts, 0.12F, 0.5F, skin, edge);
         this.lid(under[i * 2], under[i * 2 + 1], EYE_Y + a, under[i * 2 + 2], under[i * 2 + 3], EYE_Y + b, i / (float)parts, (i + 1.0F) / parts, 0.5F, 0.85F, edge, skin);
      }

      this.lids.flush(context, PAPER, false);
      Color rim = ClickGui.fade(ClickGui.mix(this.gui.style.accent, Color.WHITE, 0.2F), 0.55F * alpha);
      this.lids.line(context, over, parts + 1, 1.8F, rim);
      this.lids.line(context, under, parts + 1, 1.8F, rim);
   }

   private void lid(float x, float top, float bottom, float x2, float top2, float bottom2, float u, float u2, float v, float v2, int upper, int lower) {
      if (bottom > top || bottom2 > top2) {
         this.lids.put(x, Math.max(top, bottom), u, v2, lower);
         this.lids.put(x2, Math.max(top2, bottom2), u2, v2, lower);
         this.lids.put(x2, top2, u2, v, upper);
         this.lids.put(x, top, u, v, upper);
      }
   }

   /** The dark the settings lie in breathes a little of the light behind it. */
   private void halo(class_332 context, float alpha) {
      MenuStyle style = this.gui.style;
      float strong = ((style.themed ? 0.16F : 0.07F) + 0.10F * this.beat()) * alpha;
      int full = ClickGui.fade(style.accent, strong).getRGB();
      int none = ClickGui.fade(style.accent, 0.0F).getRGB();
      float left = SPINE + 10.0F;
      float right = SPINE + PAGE - 9.0F;
      this.lids.column(left, top(left) + 9.0F, bottom(left) - 9.0F, full, left + 110.0F, top(left + 110.0F) + 9.0F, bottom(left + 110.0F) - 9.0F, none);
      this.lids.column(right - 90.0F, top(right - 90.0F) + 9.0F, bottom(right - 90.0F) - 9.0F, none, right, top(right) + 9.0F, bottom(right) - 9.0F, full);
      this.lids.columns(context);
   }

   /** What stands in the pupil: the section, or the module that is looked at. */
   private void tell(class_332 context, List<Module> modules, Module focus, int count, float x, float y, float says) {
      ClickGui gui = this.gui;
      MenuStyle inside = gui.style.pupil();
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
