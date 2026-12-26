package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import java.awt.Color;
import java.util.List;
import net.minecraft.class_243;
import net.minecraft.class_4588;
import org.joml.Vector3f;

/** What hangs in the sky: the aurora with its stars, and the paper lanterns. */
final class Sky {
   private static final float[] PLAIN = {0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F};
   private static final double TURN = Math.PI * 2.0;
   /** Up one ray of the aurora: how high, how bright, and how far towards its second colour. Sharp below, long and soft above. */
   private static final double[] HIGH = {0.0, 0.05, 0.15, 0.32, 0.56, 0.80, 1.0};
   private static final double[] BRIGHT = {0.0, 1.0, 0.86, 0.56, 0.27, 0.09, 0.0};
   private static final double[] SECOND = {0.0, 0.0, 0.10, 0.38, 0.75, 1.0, 1.0};
   /** The curtains: how far to the side of you they run, and how high they hang. */
   private static final double[][] CURTAINS = {{-88.0, 34.0}, {-46.0, 46.0}, {34.0, 50.0}, {82.0, 36.0}};
   private static final int COLUMNS = 112;
   /** A lantern from its open mouth to its closed top: how wide, how high, how bright. */
   private static final double[][] PAPER = {{0.66, -1.0, 1.0}, {0.82, -0.55, 0.98}, {0.98, 0.10, 0.80}, {1.0, 0.55, 0.62}, {0.80, 0.92, 0.46}, {0.38, 1.08, 0.36}};
   private static final int SIDES = 8;

   private Sky() {
   }

   private static double noise(double at, long seed) {
      long i = (long)Math.floor(at);
      double f = at - i;
      f = f * f * (3.0 - 2.0 * f);
      double a = Vfx.hash(i * 7919L + seed);
      return a + (Vfx.hash((i + 1L) * 7919L + seed) - a) * f;
   }

   private static int mix(int a, int b, double t, double bright) {
      int all = 0xFF000000;

      for (int shift = 0; shift <= 16; shift += 8) {
         int from = a >> shift & 0xFF;
         all |= (int)Math.max(0.0, Math.min(255.0, (from + ((b >> shift & 0xFF) - from) * t) * bright)) << shift;
      }

      return all;
   }

   /** The colour the tops of the rays turn to: green goes to violet, the others to their neighbour. White stays white. */
   private static int second(Light.Tint tint, int rgb) {
      float[] hsb = Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
      return Color.HSBtoRGB(hsb[0] + (tint == Light.Tint.Green ? 0.36F : 0.14F), Math.min(1.0F, hsb[1] * 0.95F), 1.0F) & 0xFFFFFF;
   }

   /** Light over light turns pale, so the colour itself starts out strong. */
   private static int rich(int rgb) {
      float[] hsb = Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
      return hsb[1] < 0.04F ? rgb : Color.HSBtoRGB(hsb[0], Math.max(0.68F, hsb[1]), Math.max(0.92F, hsb[2])) & 0xFFFFFF;
   }

   static void aurora(Lights lights, Light light, class_243 middle, double scale) {
      double time = lights.now * light.time();
      if (light.flag()) {
         stars(lights, light, middle, scale);
      }

      class_4588 out = lights.added(Vfx.GLOW);

      for (int c = 0; c < CURTAINS.length; c++) {
         double heading = 0.55 + 0.16 * Math.sin(c * 2.3);
         double cos = Math.cos(heading);
         double sin = Math.sin(heading);
         Vector3f[] before = null;
         int[] beforeTint = null;

         for (int i = 0; i <= COLUMNS; i++) {
            double t = (double)i / COLUMNS;
            double sway = 13.0 * Math.sin(t * 5.2 + time * 0.09 + c * 1.9) + 6.0 * Math.sin(t * 13.0 - time * 0.15 + c) + 2.2 * Math.sin(t * 29.0 + time * 0.27 + c * 4.0);
            double along = (t - 0.5) * 230.0 + 5.0 * Math.cos(t * 13.0 - time * 0.15 + c);
            double side = CURTAINS[c][0] + sway;
            double x = middle.field_1352 + (cos * along - sin * side) * scale;
            double z = middle.field_1350 + (sin * along + cos * side) * scale;
            double low = CURTAINS[c][1] + 4.0 * Math.sin(t * 7.0 + time * 0.12 + c);
            // Large patches wander, fine rays stand in them, and both decide how tall it is here.
            double patch = Vfx.smooth(0.22, 0.75, noise(t * 5.0 + time * 0.045 + c * 9.0, 11L));
            double rays = 0.55 * noise(t * 46.0 + time * 0.16, 23L + c) + 0.45 * noise(t * 104.0 - time * 0.22, 37L + c);
            double tall = 30.0 + 26.0 * noise(t * 17.0 - time * 0.08, 41L + c) + 16.0 * rays;
            double ends = Vfx.smooth(0.0, 0.16, t) * (1.0F - Vfx.smooth(0.84, 1.0, t));
            double bright = 1.0 * light.size() * ends * (0.10 + 0.90 * patch) * (0.22 + 1.05 * rays * rays);
            int first = rich(light.tint().at(t * 0.6 + c * 0.17 + time * 0.01));
            int last = second(light.tint(), first);
            Vector3f[] here = new Vector3f[HIGH.length];
            int[] tint = new int[HIGH.length];

            for (int k = 0; k < HIGH.length; k++) {
               // The tops lean a little, so the rays do not stand like a fence.
               double lean = 7.0 * HIGH[k];
               here[k] = lights.view(x - sin * lean * scale, middle.field_1351 + (low + tall * HIGH[k]) * scale, z + cos * lean * scale);
               tint[k] = mix(first, last, SECOND[k], Math.min(1.0, bright * BRIGHT[k]));
            }

            if (before != null) {
               for (int k = 0; k + 1 < HIGH.length; k++) {
                  lights.flat(out, new Vector3f[]{before[k], here[k], here[k + 1], before[k + 1]}, PLAIN, new int[]{beforeTint[k], tint[k], tint[k + 1], beforeTint[k + 1]});
               }
            }

            before = here;
            beforeTint = tint;
         }
      }
   }

   /** More stars that twinkle, a pale band of haze between them, and a shooting star now and then. */
   private static void stars(Lights lights, Light light, class_243 middle, double scale) {
      class_4588 haze = lights.added(Vfx.GLOW);

      for (int i = 0; i < 26; i++) {
         double t = (i + 0.5) / 26.0;
         double off = 0.16 * (Vfx.hash(i * 3L + 5L) - 0.5);
         class_243 at = dome(middle, t * Math.PI, off, 104.0 * scale);
         int rgb = mix(0x9FB4FF, light.tint().at(t), 0.45, 0.07 + 0.07 * Vfx.hash(i * 5L + 2L));
         Vfx.billboard(haze, lights.view(at), (float)((16.0 + 15.0 * Vfx.hash(i * 7L + 1L)) * scale), 0.0F, rgb);
      }

      class_4588 out = lights.added(Vfx.GLINT);

      for (int i = 0; i < 240; i++) {
         // Half of them keep to the band.
         double off = (Vfx.hash(i * 11L + 3L) - 0.5) * (i % 2 == 0 ? 0.5 : 2.6);
         class_243 at = dome(middle, (0.03 + 0.94 * Vfx.hash(i * 13L + 7L)) * Math.PI, off, 106.0 * scale);
         if (at.field_1351 < middle.field_1351 + 6.0 * scale) {
            continue;
         }

         double twinkle = 0.55 + 0.45 * Math.sin(lights.now * (0.8 + 1.8 * Vfx.hash(i + 90L)) + i * 2.1);
         double big = Vfx.hash(i * 17L + 9L);
         float half = (float)((0.62 + 1.5 * big * big * big) * scale);
         Vfx.billboard(out, lights.view(at), half, 0.0F, mix(0xFFFFFF, light.tint().at(big), 0.35, twinkle * (0.45 + 0.55 * big)));
      }

      double life = lights.now / 5.5;
      long shot = (long)Math.floor(life);
      double t = (life - shot) * 5.5;
      if (t < 0.9) {
         double from = 0.25 + 0.5 * Vfx.hash(shot * 3L + 1L);
         double off = 0.8 * (Vfx.hash(shot * 5L + 2L) - 0.5);
         double way = Vfx.hash(shot * 7L + 3L) < 0.5 ? 1.0 : -1.0;
         List<Vector3f> tail = new java.util.ArrayList<>();

         for (int k = 0; k <= 10; k++) {
            double at = t * 0.62 - 0.026 * k;
            tail.add(lights.view(dome(middle, (from + way * at * 0.42) * Math.PI, off + at * 0.35, 102.0 * scale)));
         }

         float strength = Vfx.smooth(0.0, 0.12, t) * (1.0F - Vfx.smooth(0.5, 0.9, t));
         lights.ribbon(lights.added(Vfx.SOFT), tail, 0.42 * scale, k -> strength * (1.0 - k), k -> 0.3, Light.Tint.White, true);
         Vfx.billboard(lights.added(Vfx.GLINT), tail.get(0), (float)(2.6 * scale), 0.0F, Vfx.light(strength));
      }
   }

   /** A place on the dome: "along" runs from one horizon over your head to the other, "off" leans to the side. */
   private static class_243 dome(class_243 middle, double along, double off, double far) {
      double flat = Math.cos(off);
      double x = Math.cos(along) * flat;
      double y = Math.sin(along) * flat;
      double z = Math.sin(off);
      // The band crosses the sky at a slant.
      return middle.method_1031((x * 0.80 - z * 0.60) * far, (y * 0.94 + z * 0.12) * far, (x * 0.60 + z * 0.80 - y * 0.30) * far);
   }

   static void lanterns(Lights lights, Light light, class_243 middle, double room, double scale) {
      double time = lights.now * light.time();
      double tall = room * (scale < 1.0 ? 1.0 : 0.55);
      double under = scale < 1.0 ? tall / 2.0 : 5.0;

      for (int i = 0; i < Math.round(light.size()); i++) {
         double dx = wrap(Vfx.hash(i * 7L + 1L) * room + (1.6 * Math.sin(time * 0.21 + i) + time * 0.16) * scale - middle.field_1352, room);
         double rise = Vfx.hash(i * 7L + 2L) * tall + time * 0.55 * scale * (0.7 + 0.6 * Vfx.hash(i + 40L)) - middle.field_1351;
         // From a little below the eye upwards: what is under the ground would never be seen.
         double part = rise / tall - Math.floor(rise / tall);
         double dy = part * tall - under;
         double dz = wrap(Vfx.hash(i * 7L + 3L) * room + 1.6 * scale * Math.cos(time * 0.18 + i * 1.7) - middle.field_1350, room);
         double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
         float near = Vfx.smooth(room * 0.05, room * 0.10, far) * (1.0F - Vfx.smooth(room * 0.40, room * 0.5, far)) * Vfx.smooth(0.0, 0.10, part) * (1.0F - Vfx.smooth(0.86, 1.0, part));
         if (near < 0.04F) {
            continue;
         }

         lantern(lights, light, middle.method_1031(dx, dy, dz), i, near, time, 0.44 * scale * (0.75 + 0.6 * Vfx.hash(i + 80L)));
      }
   }

   private static double wrap(double at, double room) {
      return at - Math.floor(at / room + 0.5) * room;
   }

   private static void lantern(Lights lights, Light light, class_243 at, int i, float near, double time, double wide) {
      double turn = time * 0.15 + i;
      double lean = 0.13 * Math.sin(time * 0.6 + i * 2.3);
      double leanZ = 0.13 * Math.cos(time * 0.5 + i * 1.1);
      double flicker = 0.88 + 0.08 * Math.sin(lights.now * 9.0 + i * 2.7) + 0.04 * Math.sin(lights.now * 23.0 + i);
      double shade = i * 0.13;
      int rgb = light.tint().at(shade);
      Vector3f[][] body = new Vector3f[PAPER.length][SIDES];

      for (int k = 0; k < PAPER.length; k++) {
         for (int s = 0; s < SIDES; s++) {
            double a = turn + TURN * s / SIDES;
            double y = PAPER[k][1] * 1.12 * wide;
            body[k][s] = lights.view(at.method_1031(Math.cos(a) * PAPER[k][0] * wide * 0.86 + lean * y, y, Math.sin(a) * PAPER[k][0] * wide * 0.86 + leanZ * y));
         }
      }

      class_4588 out = lights.painted(Vfx.WHITE);

      // First the far half, whose inside glows through, then the near one.
      for (int pass = 0; pass < 2; pass++) {
         for (int s = 0; s < SIDES; s++) {
            int n = (s + 1) % SIDES;
            Vector3f normal = new Vector3f(body[2][n]).sub(body[2][s]).cross(new Vector3f(body[3][s]).sub(body[2][s]));
            boolean faces = normal.dot(body[2][s]) > 0.0F;
            if (faces != (pass == 1)) {
               continue;
            }

            // Every other panel is a little darker, like folded paper.
            double fold = s % 2 == 0 ? 1.0 : 0.88;

            for (int k = 0; k + 1 < PAPER.length; k++) {
               int low = paper(rgb, PAPER[k][2] * fold * flicker, near);
               int high = paper(rgb, PAPER[k + 1][2] * fold * flicker, near);
               lights.flat(out, new Vector3f[]{body[k][s], body[k][n], body[k + 1][n], body[k + 1][s]}, PLAIN, new int[]{low, low, high, high});
            }
         }
      }

      // The ribs, the hoop at the mouth and the flame in it.
      class_4588 ink = lights.painted(Vfx.SOFT);

      for (int s = 0; s < SIDES; s += 2) {
         Vector3f[] rib = new Vector3f[PAPER.length];

         for (int k = 0; k < rib.length; k++) {
            rib[k] = body[k][s];
         }

         lights.ribbon(ink, List.of(rib), wide * 0.022, t -> near * 0.55, t -> shade + 0.5, light.tint(), false);
      }

      Vector3f[] hoop = new Vector3f[SIDES + 1];

      for (int s = 0; s <= SIDES; s++) {
         hoop[s] = body[0][s % SIDES];
      }

      lights.ribbon(ink, List.of(hoop), wide * 0.05, t -> near, t -> shade + 0.5, light.tint(), false);
      Vector3f flame = lights.view(at.method_1031(-lean * wide * 0.9, -0.86 * wide, -leanZ * wide * 0.9));
      class_4588 glow = lights.added(Vfx.GLOW);
      Vfx.billboard(glow, flame, (float)(wide * 0.75 * flicker), 0.0F, Vfx.light((float)(near * 0.85 * flicker)));
      if (light.glow() > 0.0F) {
         Vfx.billboard(glow, lights.view(at.method_1031(0.0, -0.2 * wide, 0.0)), (float)(wide * 3.6), 0.0F, Vfx.light(light.tint(), (float)(near * flicker * light.glow() * 0.55), shade));
         Vfx.billboard(glow, lights.view(at), (float)(wide * 8.0), 0.0F, Vfx.light(light.tint(), (float)(near * flicker * light.glow() * 0.12), shade));
      }
   }

   /** Paper lit from inside: nearly white by the flame, its own colour in the middle, deeper at the top. */
   private static int paper(int rgb, double lit, float alpha) {
      int all = Math.round(242.0F * alpha) << 24;

      for (int shift = 0; shift <= 16; shift += 8) {
         double own = (rgb >> shift & 0xFF) / 255.0;
         double value = Math.pow(own, 1.0 + 1.9 * (1.0 - lit)) * (0.52 + 0.48 * lit);
         value += (1.0 - value) * 0.55 * Math.max(0.0, (lit - 0.72) / 0.28);
         all |= (int)Math.max(0.0, Math.min(255.0, value * 255.0)) << shift;
      }

      return all;
   }
}
