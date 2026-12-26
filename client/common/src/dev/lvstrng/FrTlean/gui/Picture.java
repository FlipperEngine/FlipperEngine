package dev.lvstrng.FrTlean.gui;

import flipperv2.rt.Draw;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_332;

/** A picture that is read in the background when it is first drawn. */
final class Picture {
   private final String name;
   private CompletableFuture<class_1011> image;
   private class_1043 texture;
   private final boolean fits;
   // Only for a picture that fits: the size it was made for, and the one it is wanted in
   private int madeWidth;
   private int madeHeight;
   private int width;
   private int height;

   Picture(String name) {
      this(name, false);
   }

   private Picture(String name, boolean fits) {
      this.name = name;
      this.fits = fits;
   }

   /** A large picture that is brought to the size it is shown at once, with every pixel counted; the graphics card would skip most of them. */
   static Picture fitted(String name) {
      return new Picture(name, true);
   }

   /** The whole picture, for one that fits; scale is how many pixels of the window one unit has. */
   boolean draw(class_332 context, float x, float y, float width, float height, float scale, float alpha) {
      int wide = Math.round(width * scale);
      int tall = Math.round(height * scale);
      if (wide != this.madeWidth || tall != this.madeHeight) {
         if (this.image == null || this.image.isDone() && (this.width != wide || this.height != tall)) {
            // The old one stays until this one is there.
            this.width = wide;
            this.height = tall;
            this.image = CompletableFuture.supplyAsync(() -> this.read(wide, tall));
         } else if (this.image.isDone() && !this.image.isCompletedExceptionally()) {
            if (this.texture != null) {
               this.texture.close();
            }

            this.texture = Draw.texture(this.name, this.image.join(), true);
            this.madeWidth = wide;
            this.madeHeight = tall;
         }
      }

      return this.texture != null && this.draw(context, x, y, width, height, alpha);
   }

   private class_1043 texture() {
      if (this.texture == null && !this.fits) {
         if (this.image == null) {
            this.image = CompletableFuture.supplyAsync(() -> this.read(0, 0));
         } else if (this.image.isDone() && !this.image.isCompletedExceptionally()) {
            this.texture = Draw.texture(this.name, this.image.join(), true);
         }
      }

      return this.texture;
   }

   private class_1011 read(int wide, int tall) {
      try (InputStream in = Picture.class.getResourceAsStream("/assets/flipperv2/textures/" + this.name)) {
         BufferedImage source = ImageIO.read(in);
         int width = source.getWidth();
         int height = source.getHeight();
         int[] argb = source.getRGB(0, 0, width, height, null, 0, width);
         if (wide > 0 && wide < width && tall < height) {
            argb = shrink(shrink(argb, width, height, wide), height, wide, tall);
            width = wide;
            height = tall;
         }

         class_1011 result = new class_1011(width, height, true);

         for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            result.method_4305(i % width, i / width, c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16);
         }

         return result;
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   /** Makes every row shorter and stands the result on its side, so that doing it twice does both directions. */
   private static int[] shrink(int[] argb, int width, int height, int wide) {
      int[] out = new int[wide * height];
      double step = (double)width / wide;
      // Three waves of the usual window to each side, wide enough that no pixel is left out
      double reach = 3.0 * step;
      int many = (int)Math.ceil(reach) * 2 + 1;
      int[] first = new int[wide];
      float[][] weights = new float[wide][many];

      for (int i = 0; i < wide; i++) {
         double middle = (i + 0.5) * step - 0.5;
         first[i] = (int)Math.floor(middle) - many / 2 + 1;
         double sum = 0.0;

         for (int j = 0; j < many; j++) {
            double at = Math.PI * (first[i] + j - middle) / step;
            double weight = Math.abs(at) < 1.0E-6 ? 1.0 : Math.abs(at) >= Math.PI * 3.0 ? 0.0 : Math.sin(at) * Math.sin(at / 3.0) * 3.0 / (at * at);
            weights[i][j] = (float)weight;
            sum += weight;
         }

         for (int j = 0; j < many; j++) {
            weights[i][j] /= (float)sum;
         }
      }

      IntStream.range(0, height).parallel().forEach(y -> {
         for (int i = 0; i < wide; i++) {
            float r = 0.0F;
            float g = 0.0F;
            float b = 0.0F;

            for (int j = 0; j < many; j++) {
               int c = argb[y * width + Math.max(0, Math.min(width - 1, first[i] + j))];
               float weight = weights[i][j];
               r += (c >> 16 & 0xFF) * weight;
               g += (c >> 8 & 0xFF) * weight;
               b += (c & 0xFF) * weight;
            }

            out[i * height + y] = 0xFF000000 | level(r) << 16 | level(g) << 8 | level(b);
         }
      });

      return out;
   }

   private static int level(float value) {
      return Math.max(0, Math.min(255, Math.round(value)));
   }

   boolean draw(class_332 context, float x, float y, float width, float height, float alpha) {
      return this.draw(context, x, y, width, height, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, alpha);
   }

   /** Part of the picture around its middle, turned by an angle in degrees. */
   boolean draw(class_332 context, float x, float y, float width, float height, float u, float v, float u2, float v2, float angle, float alpha) {
      return this.draw(context, x, y, width, height, u, v, u2, v2, angle, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))) << 24 | 0xFFFFFF);
   }

   /** The whole picture, tinted from one colour on the left into another on the right. */
   boolean blend(class_332 context, float x, float y, float width, float height, int left, int right) {
      return this.corners(context, x, y, width, height, left, right, right, left);
   }

   /** The whole picture with a colour for each corner: top left, top right, bottom right, bottom left. */
   boolean corners(class_332 context, float x, float y, float width, float height, int a, int b, int c, int d) {
      class_1043 texture = this.texture();
      if (texture == null) {
         return false;
      }

      float[] quad = {x, y + height, 0.0F, 1.0F, x + width, y + height, 1.0F, 1.0F, x + width, y, 1.0F, 0.0F, x, y, 0.0F, 0.0F};
      Draw.corners(context, Draw.pose(context).method_23760().method_23761(), texture, quad, new int[]{d, c, b, a}, 4, false);
      return true;
   }

   boolean draw(class_332 context, float x, float y, float width, float height, float u, float v, float u2, float v2, float angle, int tint) {
      class_1043 texture = this.texture();
      if (texture == null) {
         return false;
      }

      float cos = (float)Math.cos(Math.toRadians(angle)) * 0.5F;
      float sin = (float)Math.sin(Math.toRadians(angle)) * 0.5F;
      float ax = width * cos;
      float ay = width * sin;
      float bx = -height * sin;
      float by = height * cos;
      float cx = x + width / 2.0F;
      float cy = y + height / 2.0F;
      float[] quad = {
         cx - ax + bx, cy - ay + by, u, v2, cx + ax + bx, cy + ay + by, u2, v2, cx + ax - bx, cy + ay - by, u2, v, cx - ax - bx, cy - ay - by, u, v
      };
      Draw.quads(context, Draw.pose(context).method_23760().method_23761(), texture, quad, 1, tint);
      return true;
   }
}
