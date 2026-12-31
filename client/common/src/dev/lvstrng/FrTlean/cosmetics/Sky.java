package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.module.modules.client.Colors;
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

   private static final int NIGHT_HIGH = 0x05060F;
   private static final int NIGHT_LOW = 0x141B34;

   private static final Haze GALAXY_HAZE = new Haze("galaxy_haze", 0.0, TURN, 0.66, 72);
   private static final Haze AURORA_HAZE = new Haze("aurora_haze", -0.32, Math.PI + 0.32, 0.38, 40);
   /** The ground of the moon only changes with its look, so it is painted once. */
   private static String moonLook = "";
   private static int[][] moonTints;

   private Sky() {
   }

   private static final Light.Kind[] KINDS = {Light.Kind.GALAXY, Light.Kind.AURORA, Light.Kind.MOON, Light.Kind.METEORS};

   static boolean wanted() {
      return Light.on(Light.Kind.SKY) != null || Light.on(KINDS[0]) != null || Light.on(KINDS[1]) != null || Light.on(KINDS[2]) != null || Light.on(KINDS[3]) != null;
   }

   private static boolean dark() {
      for (Light.Kind kind : KINDS) {
         Light light = Light.on(kind);
         if (light != null && light.isNight()) {
            return true;
         }
      }

      return false;
   }

   /** Everything that shines in the sky and moves slowly, from the back to the front. */
   static void lights(Lights lights) {
      class_243 eye = lights.eye();
      Light galaxy = Light.on(Light.Kind.GALAXY);
      if (galaxy != null) {
         galaxy(lights, galaxy, eye, 1.0);
      }

      Light aurora = Light.on(Light.Kind.AURORA);
      if (aurora != null) {
         aurora(lights, aurora, eye, 1.0);
      }

      Light moon = Light.on(Light.Kind.MOON);
      if (moon != null) {
         lights.barrier();
         lights.strict(true);
         moon(lights, moon, eye.method_1031(-58.0, 62.0, -52.0), 24.0 * moon.size());
         lights.strict(false);
      }
   }

   /** What moves too fast to be drawn only now and then. */
   static void quick(Lights lights) {
      class_243 eye = lights.eye();
      Light aurora = Light.on(Light.Kind.AURORA);
      if (aurora != null && aurora.flag()) {
         shot(lights, eye, 1.0);
      }

      Light meteors = Light.on(Light.Kind.METEORS);
      if (meteors != null) {
         meteors(lights, meteors, eye, 1.0);
      }
   }

   /** The two colours of the sky right now: over the head and at the horizon. Null while the game keeps its own. */
   private static int[] colors(Light sky, boolean dark, double now) {
      if (sky == null) {
         return dark ? new int[]{NIGHT_HIGH, NIGHT_LOW} : null;
      }

      int[] both = switch ((Light.Paint)sky.style()) {
         case Fade -> new int[]{sky.high(), sky.low()};
         case Plain -> new int[]{sky.high(), sky.high()};
         case My_Colors -> new int[]{Colors.colors.get(3), Colors.colors.get(0)};
         case Rainbow -> new int[]{Color.HSBtoRGB((float)(now * 0.02 % 1.0), 0.62F, 0.62F) & 0xFFFFFF, Color.HSBtoRGB((float)((now * 0.02 + 0.18) % 1.0), 0.50F, 1.0F) & 0xFFFFFF};
      };
      if (dark) {
         // The colour stays, but dark enough for the lights in front of it.
         for (int i = 0; i < 2; i++) {
            float[] hsb = Color.RGBtoHSB(both[i] >> 16 & 0xFF, both[i] >> 8 & 0xFF, both[i] & 0xFF, null);
            both[i] = Color.HSBtoRGB(hsb[0], hsb[1], Math.min(hsb[2], i == 0 ? 0.22F : 0.45F)) & 0xFFFFFF;
         }
      }

      return both;
   }

   /** What the game's own haze far away has to look like, so that it does not stand out against the new sky. -1 = as the game wants. */
   static int haze(double now) {
      Light sky = Light.on(Light.Kind.SKY);
      int[] both = colors(sky, dark(), now);
      return both == null || sky != null && sky.size() < 0.999F ? -1 : both[1];
   }

   static void dome(Lights lights, class_243 middle, double scale) {
      Light sky = Light.on(Light.Kind.SKY);
      int[] both = colors(sky, dark(), lights.now);
      if (both != null) {
         dome(lights, sky, both, middle, scale);
      }
   }

   /** A ball of colour around the viewer. */
   static void dome(Lights lights, Light sky, int[] both, class_243 middle, double scale) {
      if (both == null) {
         both = colors(sky, false, lights.now);
      }

      float alpha = sky == null ? 1.0F : Math.max(0.1F, sky.size());
      class_4588 out = lights.painted(Vfx.WHITE);
      int around = 24;
      double[] rows = {-90.0, -30.0, -4.0, 3.0, 8.0, 14.0, 21.0, 30.0, 42.0, 58.0, 90.0};
      Vector3f[] before = null;
      int beforeTint = 0;

      for (double row : rows) {
         double up = Math.toRadians(row);
         Vector3f[] here = new Vector3f[around + 1];
         // Quickly away from the horizon and slowly towards the top, as real skies are.
         double t = row <= 0.0 ? 0.0 : 1.0 - Math.pow(1.0 - row / 90.0, 2.4);
         int tint = mix(both[1], both[0], t, 1.0) & 0xFFFFFF | Math.round(255.0F * alpha) << 24;

         for (int i = 0; i <= around; i++) {
            double a = TURN * i / around;
            here[i] = lights.view(middle.method_1031(Math.cos(a) * Math.cos(up) * 100.0 * scale, Math.sin(up) * 100.0 * scale, Math.sin(a) * Math.cos(up) * 100.0 * scale));
         }

         if (before != null) {
            for (int i = 0; i < around; i++) {
               lights.flat(out, new Vector3f[]{before[i], before[i + 1], here[i + 1], here[i]}, PLAIN, new int[]{beforeTint, beforeTint, tint, tint});
            }
         }

         before = here;
         beforeTint = tint;
      }
   }

   private static double gauss(long seed) {
      return (Vfx.hash(seed) + Vfx.hash(seed * 31L + 7L) + Vfx.hash(seed * 57L + 13L) - 1.5) * 0.9;
   }

   /** A band of haze with a bright heart and dark lanes, and its stars. All of it turns around one axis. */
   static void galaxy(Lights lights, Light light, class_243 middle, double scale) {
      double turn = lights.now * light.time() * 0.006;
      float strength = light.size();
      GALAXY_HAZE.bake(light.tint() + " " + strength, paper -> {
         for (int i = 0; i < 330; i++) {
            double along = TURN * (i + Vfx.hash(i * 3L + 1L)) / 330.0;
            // The heart of it is wider and brighter than the rest.
            double heart = Math.pow(0.5 + 0.5 * Math.cos(along - Math.PI * 0.5), 3.0);
            double off = gauss(i * 5L + 2L) * (0.10 + 0.16 * heart);
            double lane = Math.abs(off + 0.03 * Math.sin(along * 7.0)) < 0.022 ? 0.25 : 1.0;
            double bright = (0.13 + 0.17 * heart) * (0.5 + Vfx.hash(i * 7L + 3L)) * lane * strength;
            int rgb = mix(rich(light.tint().at(Vfx.hash(i * 11L + 4L))), 0xFFE9CF, 0.55 * heart, Math.min(1.0, bright));
            paper.dab(along, off, (9.0 + 15.0 * Vfx.hash(i * 13L + 5L)) / 104.0, rgb);
         }
      });
      GALAXY_HAZE.draw(lights, middle, turn, 104.0 * scale);
      class_4588 out = lights.added(Vfx.GLINT);

      for (int i = 0; i < 1100; i++) {
         double along = turn + TURN * Vfx.hash(i * 13L + 71L);
         double heart = Math.pow(0.5 + 0.5 * Math.cos(along - turn - Math.PI * 0.5), 2.0);
         double off = i % 4 == 0 ? Math.asin(2.0 * Vfx.hash(i * 17L + 9L) - 1.0) : gauss(i * 19L + 3L) * (0.16 + 0.24 * heart);
         double big = Vfx.hash(i * 23L + 1L);
         double twinkle = 0.65 + 0.35 * Math.sin(lights.now * (0.6 + 2.0 * Vfx.hash(i + 500L)) + i);
         float half = (float)((0.55 + 2.0 * Math.pow(big, 9.0)) * scale);
         int rgb = mix(0xFFFFFF, light.tint().at(big * 3.0), 0.4, Math.min(1.0, twinkle * (0.55 + 0.45 * big) * strength));
         Vfx.billboard(out, lights.view(dome(middle, along, off, 106.0 * scale)), half, 0.0F, rgb);
      }
   }

   /** Every shooting star has its own time, its own way down and a tail that thins out. */
   static void meteors(Lights lights, Light light, class_243 middle, double scale) {
      double time = lights.now * light.time();
      class_4588 tails = lights.added(Vfx.SOFT);

      for (int pass = 0; pass < 2; pass++) {
         class_4588 heads = pass == 0 ? null : lights.added(Vfx.GLINT);

         for (int i = 0; i < Math.round(light.size()); i++) {
            double beat = time / (2.2 + 1.8 * Vfx.hash(i * 3L + 1L)) + Vfx.hash(i * 5L + 2L);
            long round = (long)Math.floor(beat);
            double t = beat - round;
            long seed = round * 131L + i * 17L;
            double a = TURN * Vfx.hash(seed + 1L);
            double high = 0.55 + 0.75 * Vfx.hash(seed + 2L);
            double way = 0.35 + 0.35 * Vfx.hash(seed + 3L);
            float shine = Vfx.smooth(0.0, 0.10, t) * (1.0F - Vfx.smooth(0.45, 0.8, t)) * (0.5F + 0.5F * (float)Vfx.hash(seed + 4L));
            if (shine < 0.02F) {
               continue;
            }

            java.util.ArrayList<Vector3f> tail = new java.util.ArrayList<>();

            for (int k = 0; k <= 12; k++) {
               double s = t * 0.9 - 0.022 * k;
               double up = high - s * way * 0.8;
               double round2 = a + s * way;
               tail.add(lights.view(middle.method_1031(Math.cos(round2) * Math.cos(up) * 101.0 * scale, Math.sin(up) * 101.0 * scale, Math.sin(round2) * Math.cos(up) * 101.0 * scale)));
            }

            double phase = i * 0.23;
            if (pass == 0) {
               lights.ribbon(tails, tail, 0.42 * scale, k -> shine * (1.0 - k) * (1.0 - k), k -> phase, light.tint(), true);
            } else {
               Vfx.billboard(heads, tail.get(0), (float)((1.5 + 1.6 * light.glow()) * scale), 0.0F, Vfx.light(light.tint(), shine, phase));
            }
         }
      }
   }

   /** A ball that turns the same face to the viewer, with seas and craters, lit from the side. */
   static void moon(Lights lights, Light light, class_243 at, double wide) {
      Light.Moon style = light.style();
      Vector3f centre = lights.view(at);
      Vector3f back = new Vector3f(centre).normalize();
      // Upright in the sky and not on the screen, or it would roll with the head.
      Vector3f pole = lights.view(at.method_1031(0.0, 1.0, 0.0)).sub(centre);
      Vector3f right = new Vector3f(back).cross(pole).normalize();
      Vector3f up = new Vector3f(right).cross(back).normalize();
      int own = light.tint().at(0.2);
      class_4588 glow = lights.added(Vfx.GLOW);
      boolean eclipse = style == Light.Moon.Eclipse;
      double halo = light.glow() * (style == Light.Moon.Crescent ? 0.5 : eclipse ? 1.3 : 0.8);
      if (halo > 0.0) {
         Vfx.billboard(glow, centre, (float)(wide * 4.4), 0.0F, mix(own, own, 0.0, Math.min(1.0, halo * 0.35)));
         Vfx.billboard(glow, centre, (float)(wide * 2.3), 0.0F, mix(own, 0xFFFFFF, 0.3, Math.min(1.0, halo * 0.8)));
      }

      if (style == Light.Moon.Ringed) {
         ring(lights, light, centre, right, up, back, wide, true);
      }

      int rings = 18;
      int around = 48;
      Vector3f[][] places = new Vector3f[rings + 1][around + 1];
      String look = style + " " + own;
      boolean known = look.equals(moonLook);
      int[][] tints = known ? moonTints : new int[rings + 1][around + 1];
      moonTints = tints;
      moonLook = look;

      for (int k = 0; k <= rings; k++) {
         double r = Math.sin(Math.PI / 2.0 * k / rings);

         for (int i = 0; i <= around; i++) {
            double a = TURN * i / around;
            double x = Math.cos(a) * r;
            double y = Math.sin(a) * r;
            double z = Math.sqrt(Math.max(0.0, 1.0 - r * r));
            places[k][i] = new Vector3f(centre).add(new Vector3f(right).mul((float)(x * wide))).add(new Vector3f(up).mul((float)(y * wide)));
            if (known) {
               continue;
            }

            double lit;
            float alpha = 1.0F;
            if (eclipse) {
               lit = 0.02;
            } else if (style == Light.Moon.Crescent) {
               double sun = x * 0.86 + y * 0.30 - z * 0.62;
               lit = Vfx.smooth(-0.04, 0.24, sun);
               alpha = 0.22F + 0.78F * (float)lit;
               lit = 0.05 + 0.95 * lit;
            } else {
               lit = 0.72 + 0.30 * (x * 0.45 + y * 0.45 + z * 0.55);
            }

            tints[k][i] = mix(0, mix(own, 0xFFFFFF, 0.45, 1.0), 1.0, lit * ground(x, y)) & 0xFFFFFF | Math.round(255.0F * alpha) << 24;
         }
      }

      class_4588 out = lights.painted(Vfx.WHITE);

      for (int k = 0; k < rings; k++) {
         for (int i = 0; i < around; i++) {
            lights.flat(out, new Vector3f[]{places[k][i], places[k][i + 1], places[k + 1][i + 1], places[k + 1][i]}, PLAIN, new int[]{tints[k][i], tints[k][i + 1], tints[k + 1][i + 1], tints[k + 1][i]});
         }
      }

      if (style == Light.Moon.Ringed) {
         ring(lights, light, centre, right, up, back, wide, false);
      } else if (eclipse) {
         java.util.ArrayList<Vector3f> edge = new java.util.ArrayList<>();

         for (int i = 0; i <= 72; i++) {
            double a = TURN * i / 72.0;
            edge.add(new Vector3f(centre).add(new Vector3f(right).mul((float)(Math.cos(a) * wide * 1.01))).add(new Vector3f(up).mul((float)(Math.sin(a) * wide * 1.01))));
         }

         lights.ribbon(lights.added(Vfx.SOFT), edge, wide * 0.05, t -> 0.55 + 0.45 * Math.sin(t * TURN * 3.0 + lights.now * 0.6) * Math.sin(t * TURN * 5.0 - lights.now * 0.4), t -> 0.2, light.tint(), true);
         Vector3f pearl = new Vector3f(centre).add(new Vector3f(right).mul((float)(wide * 0.72))).add(new Vector3f(up).mul((float)(wide * 0.72)));
         Vfx.billboard(lights.added(Vfx.GLINT), pearl, (float)(wide * 0.62), 0.0F, Vfx.light(1.0F));
      }
   }

   /** How bright the ground of the moon is: large dark seas, and craters with a bright rim. */
   private static double ground(double x, double y) {
      double sea = 0.0;
      double value = 1.0;

      for (int i = 0; i < 26; i++) {
         double cx = 1.7 * Vfx.hash(i * 7L + 101L) - 0.85;
         double cy = 1.7 * Vfx.hash(i * 7L + 102L) - 0.85;
         double size = i < 7 ? 0.22 + 0.22 * Vfx.hash(i * 7L + 103L) : 0.07 + 0.09 * Vfx.hash(i * 7L + 103L);
         double d = Math.hypot(x - cx, y - cy) / size;
         if (i < 7) {
            sea = Math.max(sea, 1.0 - Vfx.smooth(0.45, 1.1, d));
         } else if (d < 1.4) {
            value *= 1.0 - 0.16 * (1.0 - Vfx.smooth(0.5, 0.95, d)) + 0.10 * Math.max(0.0, 1.0 - Math.abs(d - 1.05) * 5.0);
         }
      }

      return Math.min(1.15, value * (1.0 - 0.26 * sea));
   }

   private static void ring(Lights lights, Light light, Vector3f centre, Vector3f right, Vector3f up, Vector3f back, double wide, boolean behind) {
      class_4588 out = lights.painted(Vfx.SOFT);

      for (int band = 0; band < 3; band++) {
         java.util.ArrayList<Vector3f> points = new java.util.ArrayList<>();
         double r = wide * (1.45 + 0.24 * band);

         // One step more at both ends, unseen, so that the halves meet in the same direction.
         for (int i = -1; i <= 61; i++) {
            double a = Math.PI * i / 60.0 + (behind ? 0.0 : Math.PI);
            double x = Math.cos(a) * r;
            double y = Math.sin(a) * r * 0.24;
            // Tilted
            double tx = x * 0.94 - y * 0.34;
            double ty = x * 0.34 + y * 0.94;
            points.add(new Vector3f(centre).add(new Vector3f(right).mul((float)tx)).add(new Vector3f(up).mul((float)ty)).add(new Vector3f(back).mul(behind ? 0.4F : -0.4F)));
         }

         float strength = band == 1 ? 0.95F : 0.6F;
         double phase = band * 0.2;
         lights.ribbon(out, points, wide * 0.10, t -> t < 0.008 || t > 0.992 ? 0.0 : strength, t -> phase, light.tint(), false);
      }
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
         if (scale < 1.0) {
            shot(lights, middle, scale);
         }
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
      AURORA_HAZE.bake(light.tint().toString(), paper -> {
         for (int i = 0; i < 26; i++) {
            double t = (i + 0.5) / 26.0;
            double off = 0.16 * (Vfx.hash(i * 3L + 5L) - 0.5);
            int rgb = mix(0x9FB4FF, light.tint().at(t), 0.45, 0.07 + 0.07 * Vfx.hash(i * 5L + 2L));
            paper.dab(t * Math.PI, off, (16.0 + 15.0 * Vfx.hash(i * 7L + 1L)) / 104.0, rgb);
         }
      });
      AURORA_HAZE.draw(lights, middle, 0.0, 104.0 * scale);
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

   }

   private static void shot(Lights lights, class_243 middle, double scale) {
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
   static class_243 dome(class_243 middle, double along, double off, double far) {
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
