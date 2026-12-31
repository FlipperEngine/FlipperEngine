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
   /** A large picture that is brought to the size it is shown at once, with every pixel counted; the graphics card would skip most of them. */
   private final boolean fits;
   private final Picture.Layer layer;
   // Only for a picture that fits: the size it was made for, and the one it is wanted in
   private int madeWidth;
   private int madeHeight;
   private int width;
   private int height;

   Picture(String name) {
      this(name, false, Picture.Layer.WHOLE);
   }

   Picture(String name, boolean fits, Picture.Layer layer) {
      this.name = name;
      this.fits = fits;
      this.layer = layer;
   }

   /** The whole picture, for one that fits; scale is how many pixels of the window one unit has. */
   boolean draw(class_332 context, float x, float y, float width, float height, float scale, float alpha) {
      return this.draw(context, x, y, width, height, scale, tint(0xFFFFFF, alpha));
   }

   static int tint(int rgb, float alpha) {
      return Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))) << 24 | rgb & 0xFFFFFF;
   }

   boolean draw(class_332 context, float x, float y, float width, float height, float scale, int tint) {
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

            this.texture = Draw.texture(this.name + this.layer, this.image.join(), true);
            this.madeWidth = wide;
            this.madeHeight = tall;
         }
      }

      return this.texture != null && this.draw(context, x, y, width, height, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, tint);
   }

   /** Many pieces of this picture at once, with one colour each; every corner is x, y, u, v. */
   void batch(class_332 context, float[] xyuv, int[] argb) {
      class_1043 texture = this.texture();
      if (texture != null) {
         Draw.quads(context, Draw.pose(context).method_23760().method_23761(), texture, xyuv, argb);
      }
   }

   /** Pieces of this picture with a colour for every corner; as light they are added to what is behind them. */
   void corners(class_332 context, float[] xyuv, int[] argb, int corners, boolean light) {
      class_1043 texture = this.texture();
      if (texture != null) {
         Draw.corners(context, Draw.pose(context).method_23760().method_23761(), texture, xyuv, argb, corners, light);
      }
   }

   private class_1043 texture() {
      if (this.texture == null && !this.fits) {
         if (this.image == null) {
            this.image = CompletableFuture.supplyAsync(() -> this.read(0, 0));
         } else if (this.image.isDone() && !this.image.isCompletedExceptionally()) {
            this.texture = Draw.texture(this.name + this.layer, this.image.join(), true);
         }
      }

      return this.texture;
   }

   /** What of a picture is kept: all of it, only how bright it is, or only how much colour it has, which is then drawn over the brightness in any colour. */
   enum Layer { WHOLE, GRAY, COLOR }

   static class_1011 lit(String name) {
      return read(name, 0, 0, c -> {
         int v = Math.min(255, 14 + Math.max(c >> 16 & 0xFF, Math.max(c >> 8 & 0xFF, c & 0xFF)) * 4);
         return c & 0xFF000000 | v << 16 | v << 8 | v;
      });
   }

   /** How much colour a pixel has. The pictures without any get theirs in the half-tones, where a coloured light would show. */
   private int layer(int c) {
      if (this.layer == Picture.Layer.WHOLE) {
         return c;
      }

      int high = Math.max(c >> 16 & 0xFF, Math.max(c >> 8 & 0xFF, c & 0xFF));
      int low = Math.min(c >> 16 & 0xFF, Math.min(c >> 8 & 0xFF, c & 0xFF));
      if (this.layer == Picture.Layer.GRAY) {
         return c & 0xFF000000 | high << 16 | high << 8 | high;
      }

      float v = high / 255.0F;
      float pure = high == 0 ? 0.0F : (float)(high - low) / high;
      if (this.name.contains("behind-glass")) {
         pure = 0.26F + 0.62F * 4.0F * v * (1.0F - v);
      } else if (this.name.contains("lily")) {
         pure = 0.14F + 0.62F * 4.0F * v * (1.0F - v);
      } else if (this.name.contains("late-night")) {
         pure = Math.min(1.0F, pure * 1.7F);
      } else {
         pure = Math.min(1.0F, pure * 1.25F);
      }

      int alpha = Math.round((c >>> 24) * pure);
      return alpha << 24 | high << 16 | high << 8 | high;
   }

   private class_1011 read(int wide, int tall) {
      return read(this.name, wide, tall, this::layer);
   }

   private static class_1011 read(String name, int wide, int tall, java.util.function.IntUnaryOperator change) {
      try (InputStream in = Picture.class.getResourceAsStream("/assets/flipperv2/textures/" + name)) {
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
            int c = change.applyAsInt(argb[i]);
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
