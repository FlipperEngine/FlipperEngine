package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.class_243;
import net.minecraft.class_4588;
import org.joml.Vector3f;

/**
 * The wings on a player's back. Every wing lies in a plane of its own: "a" runs outwards, "b" upwards and "c" away from the back, in blocks. The layers do
 * not hide each other by themselves, so whatever is nearer to the camera is drawn later.
 */
final class Wings {
   private static final float[] PLAIN = {0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F};
   /** Where a feather is cut into pieces: closer together at its round tip. */
   private static final double[] CUTS = {0.0, 0.14, 0.30, 0.46, 0.62, 0.76, 0.87, 0.95, 1.0};
   /** Shoulder, elbow, wrist and hand. The first and the last only bend the ends. */
   private static final double[][] ARM = {{-0.30, -0.35}, {0.0, 0.0}, {0.36, 0.40}, {0.80, 0.70}, {1.20, 0.62}, {1.55, 0.40}};
   private static final double WRIST = 0.62;
   private final Lights lights;
   private final Light light;
   private final double size;
   private class_243 root;
   private class_243 out;
   private class_243 back;
   private boolean behind;
   private final List<Stroke> strokes = new ArrayList<>();

   private record Stroke(List<Vector3f> points, double half, float strength, float end, double phase, float glow) {
   }

   private Wings(Lights lights, Light light) {
      this.lights = lights;
      this.light = light;
      this.size = light.size() * 0.84;
   }

   static void draw(Lights lights, Light light, float yawDegrees, class_243 me) {
      Wings wings = new Wings(lights, light);
      double yaw = Math.toRadians(yawDegrees);
      class_243 back = new class_243(Math.sin(yaw), 0.0, -Math.cos(yaw));
      Light.Wing style = light.style();
      double time = lights.now * light.time();
      // Down fast, up slowly.
      double beat = Math.sin(time * 2.2 + 0.45 * Math.sin(time * 2.2));
      double open = style == Light.Wing.Butterfly ? 0.95 + 0.38 * beat : 1.22 + 0.24 * beat;
      class_243 middle = me.method_1031(0.0, 1.22, 0.0).method_1019(back.method_1021(0.19));
      float glow = light.glow();
      if (glow > 0.0F) {
         class_4588 halo = lights.added(Vfx.GLOW);
         Vfx.billboard(halo, lights.view(middle), (float)(1.5 * wings.size), 0.0F, Vfx.light(light.tint(), 0.20F * glow, 0.1));
      }

      for (int side = -1; side <= 1; side += 2) {
         class_243 right = new class_243(-Math.cos(yaw) * side, 0.0, -Math.sin(yaw) * side);
         wings.root = middle.method_1019(right.method_1021(0.08));
         wings.out = right.method_1021(Math.sin(open)).method_1019(back.method_1021(Math.cos(open)));
         wings.back = back.method_1021(Math.sin(open)).method_1019(right.method_1021(-Math.cos(open)));
         wings.behind = wings.at(0.5, 0.3, 0.1).z > wings.at(0.5, 0.3, 0.0).z;
         switch (style) {
            case Feather -> wings.feathers(beat, Math.sin(time * 2.2 - 0.7));
            case Butterfly -> wings.butterfly();
            case Bone -> wings.bones(beat, Math.sin(time * 2.2 - 0.7));
         }

         wings.ink();
         if (light.flag()) {
            wings.around(side, time);
         }
      }
   }

   private Vector3f at(double a, double b, double c) {
      double s = this.size;
      return this.lights
         .view(
            this.root.field_1352 + (this.out.field_1352 * a + this.back.field_1352 * c) * s,
            this.root.field_1351 + b * s,
            this.root.field_1350 + (this.out.field_1350 * a + this.back.field_1350 * c) * s
         );
   }

   /** The colour of a place: white where the light falls, the chosen colour in the shade. */
   private int color(double phase, double bright, double white, double alpha) {
      int rgb = this.light.tint().at(phase);
      int all = (int)Math.round(255.0 * Math.max(0.0, Math.min(1.0, alpha))) << 24;
      // The shade of pure white leans a little to blue, or it would look dirty.
      double[] cool = {bright, bright + (1.0 - bright) * 0.18, bright + (1.0 - bright) * 0.42};

      for (int i = 0; i < 3; i++) {
         int shift = 16 - 8 * i;
         double value = rgb >> shift & 0xFF;
         value = (value + (255.0 - value) * white) * cool[i];
         all |= (int)Math.max(0.0, Math.min(255.0, value)) << shift;
      }

      return all;
   }

   /** Remembers a line. All of them are drawn together over what is filled. */
   private void stroke(List<Vector3f> points, double half, double strength, double end, double phase, double glow) {
      this.strokes.add(new Stroke(points, half * this.size, (float)strength, (float)end, phase, (float)glow));
   }

   private void ink() {
      class_4588 ink = this.lights.painted(Vfx.SOFT);

      for (Stroke s : this.strokes) {
         this.lights.ribbon(ink, s.points, s.half, t -> s.strength + (s.end - s.strength) * t, t -> s.phase + t * 0.2, this.light.tint(), false);
      }

      if (this.light.glow() > 0.0F) {
         class_4588 glow = this.lights.added(Vfx.GLOW);

         for (Stroke s : this.strokes) {
            if (s.glow > 0.0F) {
               this.lights.ribbon(glow, s.points, s.half * 5.0, t -> (s.strength + (s.end - s.strength) * t) * s.glow * this.light.glow(), t -> s.phase + t * 0.2, this.light.tint(), true);
            }
         }
      }

      this.strokes.clear();
   }

   /** A place on the arm, by t from the shoulder (0) to the hand (1). The beat lifts the hand later than the elbow. */
   private static double[] arm(double t, double beat, double late) {
      double at = Math.min(2.9999, t * 3.0);
      int i = (int)at;
      double f = at - i;
      double[] p = new double[2];

      for (int k = 0; k < 2; k++) {
         double a = ARM[i][k];
         double b = ARM[i + 1][k];
         double c = ARM[i + 2][k];
         double d = ARM[i + 3][k];
         p[k] = 0.5 * (2.0 * b + (c - a) * f + (2.0 * a - 5.0 * b + 4.0 * c - d) * f * f + (3.0 * b - a - 3.0 * c + d) * f * f * f);
      }

      p[1] += 0.10 * beat * t + 0.12 * late * t * t;
      return p;
   }

   /** Where a feather points, in degrees: straight down at the back, outwards at the hand. */
   private static double heading(double t, double late) {
      double hand = Math.max(0.0, (t - WRIST) / (1.0 - WRIST));
      return t < WRIST ? -100.0 + 26.0 * t / WRIST : -74.0 + (84.0 + 10.0 * late) * Math.pow(hand, 1.05);
   }

   private void feathers(double beat, double late) {
      List<Runnable> layers = new ArrayList<>();
      layers.add(() -> this.row(17, 0.03, 1.0, 1.0, 0.072, 0.0, beat, late, 0));
      layers.add(() -> this.row(15, 0.05, 0.93, 0.56, 0.066, 0.025, beat, late, 1));
      layers.add(() -> this.row(14, 0.04, 0.96, 0.33, 0.058, 0.045, beat, late, 2));
      layers.add(() -> this.row(13, 0.02, 0.98, 0.17, 0.050, 0.060, beat, late, 3));
      if (!this.behind) {
         Collections.reverse(layers);
      }

      layers.forEach(Runnable::run);
      List<Vector3f> bone = new ArrayList<>();

      for (int i = 0; i <= 24; i++) {
         double[] p = arm(i / 24.0, beat, late);
         bone.add(this.at(p[0], p[1], 0.07));
      }

      this.stroke(bone, 0.036, 1.0, 0.95, 0.0, 0.55);
   }

   private void row(int count, double from, double to, double length, double half, double lift, double beat, double late, int layer) {
      class_4588 fill = this.lights.painted(Vfx.WHITE);

      for (int n = 0; n < count; n++) {
         // From behind the outer ones lie on top, from the front the inner ones.
         int i = this.behind ? n : count - 1 - n;
         double t = from + (to - from) * i / (count - 1.0);
         double[] p = arm(t, beat, late);
         double hand = Math.max(0.0, (t - WRIST) / (1.0 - WRIST));
         double natural = t < WRIST ? 0.52 + 0.36 * t / WRIST : 0.88 + 0.34 * Math.sin(Math.min(1.0, hand * 1.15) * Math.PI * 0.62);
         double flutter = 1.6 * Math.sin(this.lights.now * 3.1 + i * 0.9 + layer);
         this.feather(fill, p[0], p[1], lift, heading(t, late) + flutter, natural * length, half, -16.0 - 8.0 * hand, t * 0.5 + layer * 0.06, 1.0, layer < 2, i % 2 == 0);
      }
   }

   /** One feather: two halves beside a shaft, light along the shaft and darker to its far edge, so each one stands out from the next. */
   private void feather(class_4588 fill, double a, double b, double c, double degrees, double length, double half, double bend, double phase, double alpha, boolean shaft, boolean glows) {
      double x = a;
      double y = b;
      double done = 0.0;
      Vector3f[] before = null;
      int[] beforeTint = null;
      List<Vector3f> middle = new ArrayList<>();

      for (double s : CUTS) {
         double angle = Math.toRadians(degrees + bend * s);
         x += Math.cos(angle) * (s - done) * length;
         y += Math.sin(angle) * (s - done) * length;
         done = s;
         double wide = half * Math.min(1.0, 0.45 + 2.6 * s) * Math.sqrt(Math.max(0.0, 1.0 - Math.pow(s, 5.0)));
         double nx = -Math.sin(angle) * wide;
         double ny = Math.cos(angle) * wide;
         Vector3f[] here = {this.at(x + nx * 0.8, y + ny * 0.8, c), this.at(x, y, c + 0.008), this.at(x - nx * 1.2, y - ny * 1.2, c - 0.004)};
         double barb = (middle.size() & 1) == 0 ? 0.0 : 0.07;
         int[] tint = {
            this.color(phase + s * 0.2, 0.86 + 0.10 * s, 0.35, alpha),
            this.color(phase + s * 0.2, 0.90 + 0.10 * s, 0.75, alpha),
            this.color(phase + s * 0.2, 0.52 + 0.14 * s + barb, 0.10, alpha * 0.96)
         };
         middle.add(here[1]);
         if (before != null) {
            this.lights.flat(fill, new Vector3f[]{before[0], here[0], here[1], before[1]}, PLAIN, new int[]{beforeTint[0], tint[0], tint[1], beforeTint[1]});
            this.lights.flat(fill, new Vector3f[]{before[1], here[1], here[2], before[2]}, PLAIN, new int[]{beforeTint[1], tint[1], tint[2], beforeTint[2]});
         }

         before = here;
         beforeTint = tint;
      }

      if (shaft) {
         this.stroke(middle, 0.0085, 0.95 * alpha, 0.35 * alpha, phase, glows ? 0.32 : 0.0);
      }
   }

   private void butterfly() {
      for (int n = 0; n < 2; n++) {
         boolean upper = this.behind == (n == 1);
         double low = upper ? -14.0 : -84.0;
         double high = upper ? 80.0 : -6.0;
         double lift = upper ? 0.015 : 0.0;
         double phase = upper ? 0.0 : 0.3;
         int parts = 40;
         double[] rings = {0.06, 0.30, 0.58, 0.80, 0.91, 1.0};
         double[] bright = {0.55, 0.78, 1.0, 0.62, 0.50, 1.0};
         double[] white = {0.0, 0.10, 0.62, 0.15, 0.0, 0.9};
         double[] alpha = {0.95, 0.80, 0.66, 0.84, 0.92, 0.98};
         class_4588 fill = this.lights.painted(Vfx.WHITE);
         List<Vector3f> edge = new ArrayList<>();
         List<Vector3f> inner = new ArrayList<>();

         for (int i = 0; i <= parts; i++) {
            double u = (double)i / parts;
            edge.add(this.petal(upper, low, high, u, 1.0, lift));
            inner.add(this.petal(upper, low, high, u, 0.58 + 0.04 * Math.sin(u * 28.0), lift));
            if (i == parts) {
               break;
            }

            double v = (i + 1.0) / parts;

            for (int k = 0; k + 1 < rings.length; k++) {
               Vector3f[] corners = {
                  this.petal(upper, low, high, u, rings[k], lift), this.petal(upper, low, high, v, rings[k], lift),
                  this.petal(upper, low, high, v, rings[k + 1], lift), this.petal(upper, low, high, u, rings[k + 1], lift)
               };
               int near = this.color(phase + rings[k] * 0.45, bright[k], white[k], alpha[k]);
               int far = this.color(phase + rings[k + 1] * 0.45, bright[k + 1], white[k + 1], alpha[k + 1]);
               this.lights.flat(fill, corners, PLAIN, new int[]{near, near, far, far});
            }
         }

         this.stroke(edge, 0.017, 1.0, 1.0, phase, 0.55);
         this.stroke(inner, 0.006, 0.7, 0.7, phase + 0.2, 0.25);
         int veins = 9;

         for (int i = 0; i < veins; i++) {
            double u = (i + 0.5) / veins;
            List<Vector3f> vein = new ArrayList<>();

            for (int k = 0; k <= 10; k++) {
               double r = k / 10.0;
               vein.add(this.petal(upper, low, high, 0.5 + (u - 0.5) * (0.62 + 0.38 * r), 0.04 + 0.94 * r, lift));
            }

            this.stroke(vein, 0.0075, 0.95, 0.55, phase + 0.1, 0.22);
         }

         // White spots along the dark rim, and an eye in the middle of the wing.
         class_4588 spots = this.lights.painted(Vfx.SOFT);

         for (int i = 1; i < veins; i++) {
            double u = (double)i / veins;
            float wide = (float)((0.030 + 0.018 * Math.sin(u * Math.PI)) * this.size);
            Vfx.billboard(spots, this.petal(upper, low, high, u, 0.865, lift + 0.004), wide, 0.0F, this.color(phase, 1.0, 0.95, 1.0));
         }

         for (int k = 0; k < 3; k++) {
            List<Vector3f> eye = new ArrayList<>();

            for (int i = 0; i <= 20; i++) {
               double turn = Math.PI * 2.0 * i / 20.0;
               double r = (0.085 - 0.028 * k) * (upper ? 1.0 : 0.8);
               eye.add(this.petal(upper, low, high, (upper ? 0.60 : 0.55) + Math.cos(turn) * r, 0.70 + Math.sin(turn) * r * 1.1, lift + 0.004));
            }

            this.stroke(eye, 0.008, 1.0, 1.0, phase + 0.12 * k, 0.4);
         }
      }
   }

   /** A place on a butterfly wing: u from its lower to its upper edge, r from the back to the rim. */
   private Vector3f petal(boolean upper, double low, double high, double u, double r, double c) {
      double angle = Math.toRadians(low + (high - low) * u);
      double round = Math.pow(Math.max(0.0, Math.sin(Math.PI * (0.06 + 0.88 * u))), 0.55);
      double reach = upper
         ? round * (0.92 + 0.62 * Math.exp(-Math.pow((u - 0.60) / 0.26, 2.0)))
         : round * 0.92 + 0.42 * Math.exp(-Math.pow((u - 0.24) / 0.075, 2.0));
      reach *= 1.0 + 0.022 * Math.cos(u * Math.PI * 18.0) * r;
      return this.at(Math.cos(angle) * reach * r, Math.sin(angle) * reach * r, c + 0.05 * Math.sin(r * Math.PI));
   }

   private void bones(double beat, double late) {
      double[] wrist = arm(WRIST, beat, late);
      double[] headings = {24.0 + 8.0 * late, -8.0 + 7.0 * late, -38.0 + 5.0 * late, -66.0 + 3.0 * late, -92.0};
      double[] lengths = {1.42, 1.40, 1.26, 1.10, 0.98};
      int parts = 12;
      double[][][] fingers = new double[headings.length + 1][parts + 1][];

      for (int i = 0; i < headings.length; i++) {
         double x = wrist[0];
         double y = wrist[1];

         for (int k = 0; k <= parts; k++) {
            fingers[i][k] = new double[]{x, y};
            // Bent at its knuckle, and curved to the tip.
            double angle = Math.toRadians(headings[i] - (k > parts / 3 ? 16.0 : 0.0) - 14.0 * k / parts);
            x += Math.cos(angle) * lengths[i] / parts;
            y += Math.sin(angle) * lengths[i] / parts;
         }
      }

      // The skin ends at the body, along a line from the wrist over the elbow to the hip.
      for (int k = 0; k <= parts; k++) {
         double t = (double)k / parts;
         double[] arm = arm(WRIST * Math.max(0.0, 1.0 - 2.0 * t), beat, late);
         double down = Math.max(0.0, 2.0 * t - 1.0);
         fingers[headings.length][k] = new double[]{arm[0] + 0.10 * down, arm[1] - 0.78 * down};
      }

      class_4588 fill = this.lights.painted(Vfx.WHITE);

      for (int i = 0; i < headings.length; i++) {
         double[][] a = fingers[i];
         double[][] b = fingers[i + 1];
         int across = 6;
         List<Vector3f> hem = new ArrayList<>();
         List<Vector3f> fold = new ArrayList<>();

         for (int j = 0; j <= across; j++) {
            hem.add(this.skin(a, b, parts, parts, (double)j / across));
         }

         for (int k = 0; k <= parts; k++) {
            fold.add(this.skin(a, b, k, parts, 0.5));
         }

         for (int k = 0; k < parts; k++) {
            for (int j = 0; j < across; j++) {
               double u = (double)j / across;
               double v = (j + 1.0) / across;
               Vector3f[] corners = {this.skin(a, b, k, parts, u), this.skin(a, b, k, parts, v), this.skin(a, b, k + 1, parts, v), this.skin(a, b, k + 1, parts, u)};
               this.lights.flat(fill, corners, PLAIN, new int[]{this.hide(i, k, u, parts), this.hide(i, k, v, parts), this.hide(i, k + 1, v, parts), this.hide(i, k + 1, u, parts)});
            }
         }

         this.stroke(hem, 0.011, 0.95, 0.95, i * 0.1, 0.45);
         this.stroke(fold, 0.006, 0.30, 0.65, i * 0.1, 0.12);

         for (int n = 0; n < 3; n++) {
            List<Vector3f> vein = new ArrayList<>();
            int start = 4 + 3 * n;

            for (int j = 0; j <= 4; j++) {
               vein.add(this.skin(a, b, Math.min(parts, start + (j + 1) / 2), parts, j / 8.0));
            }

            this.stroke(vein, 0.005, 0.6, 0.15, i * 0.1, 0.0);
         }
      }

      List<Vector3f> bone = new ArrayList<>();

      for (int i = 0; i <= 16; i++) {
         double[] p = arm(WRIST * i / 16.0, beat, late);
         bone.add(this.at(p[0], p[1], 0.02));
      }

      this.stroke(bone, 0.040, 1.0, 1.0, 0.0, 0.5);

      for (int i = 0; i < headings.length; i++) {
         List<Vector3f> finger = new ArrayList<>();

         for (double[] p : fingers[i]) {
            finger.add(this.at(p[0], p[1], 0.02));
         }

         this.stroke(finger, 0.021, 1.0, 0.85, i * 0.1, 0.5);
         this.stroke(finger.subList(0, parts / 2), 0.028, 1.0, 0.4, i * 0.1, 0.0);
      }

      List<Vector3f> claw = new ArrayList<>();

      for (int k = 0; k <= 8; k++) {
         double t = k / 8.0;
         claw.add(this.at(wrist[0] - 0.02 + 0.13 * Math.sin(t * 2.6), wrist[1] + 0.27 * t, 0.02));
      }

      this.stroke(claw, 0.022, 1.0, 0.5, 0.0, 0.5);
      class_4588 joints = this.lights.painted(Vfx.SOFT);
      Vfx.billboard(joints, this.at(wrist[0], wrist[1], 0.03), (float)(0.085 * this.size), 0.0F, this.color(0.0, 1.0, 0.8, 1.0));

      for (int i = 0; i < headings.length; i++) {
         double[] p = fingers[i][parts / 3 + 1];
         Vfx.billboard(joints, this.at(p[0], p[1], 0.03), (float)(0.055 * this.size), 0.0F, this.color(i * 0.1, 1.0, 0.8, 1.0));
      }
   }

   /** A place on the skin between two fingers. It hangs, and its hem is cut in a bow. */
   private Vector3f skin(double[][] a, double[][] b, int k, int parts, double u) {
      double bow = 1.0 - 0.24 * Math.sin(u * Math.PI) * k / parts;
      double at = k * bow;
      int i = Math.min(parts - 1, (int)at);
      double f = at - i;
      double ax = a[i][0] + (a[i + 1][0] - a[i][0]) * f;
      double ay = a[i][1] + (a[i + 1][1] - a[i][1]) * f;
      double bx = b[i][0] + (b[i + 1][0] - b[i][0]) * f;
      double by = b[i][1] + (b[i + 1][1] - b[i][1]) * f;
      return this.at(ax + (bx - ax) * u, ay + (by - ay) * u, -0.07 * Math.sin(u * Math.PI) * k / parts);
   }

   private int hide(int finger, int k, double u, int parts) {
      double t = (double)k / parts;
      double fold = Math.sin(u * Math.PI);
      return this.color(finger * 0.1 + t * 0.2, 0.92 - 0.38 * fold + 0.12 * t, 0.42 * (1.0 - fold), 0.88 - 0.30 * t);
   }

   /** What floats beside the player: sparks that rise, small feathers that fall, and streams of air from the tip of the wing. */
   private void around(int side, double time) {
      class_4588 fill = this.lights.painted(Vfx.WHITE);

      boolean feathered = this.light.style() == Light.Wing.Feather;

      for (int i = 0; i < (feathered ? 7 : 0); i++) {
         double life = time * (0.16 + 0.05 * Vfx.hash(i * 31L + side)) + Vfx.hash(i * 17L + side * 5L);
         double t = life - Math.floor(life);
         double seed = Vfx.hash((long)Math.floor(life) * 13L + i * 7L + side);
         double a = 0.35 + 1.75 * seed + 0.14 * Math.sin(t * 9.0 + i * 2.0);
         double alpha = Vfx.smooth(0.0, 0.12, t) * (1.0F - Vfx.smooth(0.70, 1.0, t));
         this.feather(fill, a, 0.55 - 1.75 * t, 0.05 + 0.25 * Math.sin(i * 2.4), -90.0 + 62.0 * Math.sin(t * 9.0 + i * 2.0), 0.17 + 0.07 * seed, 0.026, 22.0, i * 0.13, alpha, true, true);
      }

      for (int i = 0; i < 3; i++) {
         List<Vector3f> stream = new ArrayList<>();

         for (int k = 0; k <= 22; k++) {
            double t = k / 22.0;
            double wave = Math.sin(t * 6.0 - time * 2.4 + i * 1.9);
            stream.add(this.at(1.95 - 0.34 * i - 0.55 * t + 0.10 * wave, 0.55 - 0.18 * i - 1.45 * t, 0.10 + 0.22 * i + 0.16 * wave * t));
         }

         float strength = 0.32F + 0.14F * (float)Math.sin(time * 1.7 + i * 2.1);
         this.stroke(stream, 0.010, strength, 0.0, i * 0.2, 0.75);
      }

      this.ink();
      class_4588 glints = this.lights.added(Vfx.GLINT);

      for (int i = 0; i < (feathered ? 28 : 40); i++) {
         double life = time * (0.22 + 0.16 * Vfx.hash(i * 19L + side)) + Vfx.hash(i * 23L + side * 3L);
         double t = life - Math.floor(life);
         double seed = Vfx.hash((long)Math.floor(life) * 11L + i * 5L + side);
         double a = 0.15 + 2.15 * seed + 0.08 * Math.sin(time * 1.4 + i);
         double b = -1.15 + 2.2 * Vfx.hash(i * 41L + side) + 0.55 * t;
         double c = -0.25 + 0.75 * Vfx.hash(i * 43L + side);
         double twinkle = Math.sin(t * Math.PI) * (0.65 + 0.35 * Math.sin(this.lights.now * 6.0 + i * 1.7));
         float half = (float)((0.05 + 0.06 * Vfx.hash(i * 47L + side)) * this.size);
         Vfx.billboard(glints, this.at(a, b, c), half, 0.0F, Vfx.light(this.light.tint(), (float)twinkle, i * 0.11));
      }
   }
}
