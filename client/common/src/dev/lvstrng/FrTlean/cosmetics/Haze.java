package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.SoundCard;
import flipperv2.rt.Draw;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.class_243;
import net.minecraft.class_2960;
import net.minecraft.class_4588;
import org.joml.Vector3f;

/**
 * A band of soft light across the sky. Hundreds of large lights over each other make the graphics card paint the same spot again and again, so they are
 * painted into one picture first, and only that is drawn.
 */
final class Haze {
   private static final int WIDE = 512;
   private static final int HIGH = 128;
   private static final int ROWS = 8;
   private static float[] spot;
   private static int spotSize;
   private final class_2960 id;
   private final String name;
   private final double from;
   private final double to;
   private final double reach;
   private final int columns;
   private final boolean round;
   private String look;
   private float[] light;

   /** @param from,to where it runs along the sky, reach how far to both sides of its line */
   Haze(String name, double from, double to, double reach, int columns) {
      this.name = name;
      this.id = class_2960.method_60655("flipperv2", name);
      this.from = from;
      this.to = to;
      this.reach = reach;
      this.columns = columns;
      this.round = to - from > Math.PI * 1.99;
   }

   /** Paints it, if it does not look like this yet. */
   void bake(String look, Consumer<Haze> painter) {
      if (look.equals(this.look)) {
         return;
      }

      this.look = look;
      this.light = new float[WIDE * HIGH * 3];
      BufferedImage image = new BufferedImage(WIDE, HIGH, BufferedImage.TYPE_INT_ARGB);

      try {
         spot();
         painter.accept(this);
      } catch (IOException e) {
         System.err.println("[FlipperEngineV2] No haze in the sky: " + e);
      }

      for (int y = 0; y < HIGH; y++) {
         for (int x = 0; x < WIDE; x++) {
            // A little grain, or the soft slopes would show steps. The first and the last column of a full circle are the same place.
            int column = this.round && x == WIDE - 1 ? 0 : x;
            double grain = Vfx.hash(y * 4096L + column + 77L);
            int argb = 0xFF000000;

            for (int k = 0; k < 3; k++) {
               argb |= (int)Math.min(255.0, this.light[(y * WIDE + column) * 3 + k] + grain) << 16 - 8 * k;
            }

            image.setRGB(x, y, argb);
         }
      }

      this.light = null;
      FrTlean.mc.method_1531().method_4616(this.id, Draw.fine(this.name, SoundCard.image(image, false)));
   }

   /** How bright the client's own soft spot is, from 0 to 1. */
   private static void spot() throws IOException {
      if (spot != null) {
         return;
      }

      try (InputStream in = Haze.class.getResourceAsStream("/assets/flipperv2/textures/vfx/glow.png")) {
         BufferedImage image = ImageIO.read(in);
         spotSize = image.getWidth();
         float[] all = new float[spotSize * spotSize];

         for (int i = 0; i < all.length; i++) {
            all[i] = (image.getRGB(i % spotSize, i / spotSize) >> 8 & 0xFF) / 255.0F;
         }

         spot = all;
      }
   }

   /** One soft light; all in radians. */
   void dab(double along, double off, double half, int rgb) {
      double perColumn = (this.to - this.from) / (WIDE - 1);
      double perRow = this.reach * 2.0 / (HIGH - 1);
      double wide = half / Math.cos(off);
      int left = (int)Math.floor((along - wide - this.from) / perColumn);
      int right = (int)Math.ceil((along + wide - this.from) / perColumn);

      for (int y = Math.max(0, (int)((off - half + this.reach) / perRow)); y < HIGH; y++) {
         double v = ((y * perRow - this.reach - off) / half * 0.5 + 0.5) * spotSize;
         if (v >= spotSize) {
            break;
         }

         for (int x = left; x <= right; x++) {
            double u = ((x * perColumn + this.from - along) / wide * 0.5 + 0.5) * spotSize;
            int column = this.round ? Math.floorMod(x, WIDE - 1) : x;
            if (u < 0.0 || u >= spotSize || v < 0.0 || column < 0 || column >= WIDE) {
               continue;
            }

            float bright = spot[(int)v * spotSize + (int)u];
            int i = (y * WIDE + column) * 3;
            this.light[i] += (rgb >> 16 & 0xFF) * bright;
            this.light[i + 1] += (rgb >> 8 & 0xFF) * bright;
            this.light[i + 2] += (rgb & 0xFF) * bright;
         }
      }
   }

   void draw(Lights lights, class_243 middle, double turn, double far) {
      class_4588 out = lights.added(this.id);
      Vector3f[] before = null;
      int[] tint = {-1, -1, -1, -1};

      for (int i = 0; i <= this.columns; i++) {
         Vector3f[] here = new Vector3f[ROWS + 1];

         for (int k = 0; k <= ROWS; k++) {
            here[k] = lights.view(Sky.dome(middle, turn + this.from + (this.to - this.from) * i / this.columns, this.reach * (2.0 * k / ROWS - 1.0), far));
         }

         if (before != null) {
            float u = this.u(i - 1);
            float next = this.u(i);

            for (int k = 0; k < ROWS; k++) {
               float v = (0.5F + (HIGH - 1.0F) * k / ROWS) / HIGH;
               float over = (0.5F + (HIGH - 1.0F) * (k + 1) / ROWS) / HIGH;
               lights.flat(out, new Vector3f[]{before[k], here[k], here[k + 1], before[k + 1]}, new float[]{u, v, next, v, next, over, u, over}, tint);
            }
         }

         before = here;
      }
   }

   private float u(int column) {
      return (0.5F + (WIDE - 1.0F) * column / this.columns) / WIDE;
   }
}
