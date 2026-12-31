package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_2960;
import net.minecraft.class_332;

/** A picture that is read in the background when it is first drawn. */
final class Picture {
   private final String name;
   private CompletableFuture<class_1011> image;
   private class_1043 texture;
   /** One of the game's own item pictures, from the resource pack that is on. */
   private final boolean item;

   Picture(String name) {
      this(name, false);
   }

   private Picture(String name, boolean item) {
      this.name = name;
      this.item = item;
   }

   /** The picture an item has in the hotbar, pixel for pixel. */
   static Picture item(String name) {
      return new Picture(name, true);
   }

   /** Reads it ahead of time. */
   void prepare() {
      this.texture();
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
      if (this.texture == null) {
         if (this.image == null) {
            this.image = CompletableFuture.supplyAsync(this::read);
         } else if (this.image.isDone() && !this.image.isCompletedExceptionally()) {
            this.texture = Draw.texture(this.item ? "item_" + this.name : this.name, this.image.join(), !this.item);
         }
      }

      return this.texture;
   }

   private InputStream open() throws IOException {
      return this.item
         ? FrTlean.mc.method_1478().method_14486(class_2960.method_60656("textures/item/" + this.name + ".png")).orElseThrow().method_14482()
         : Picture.class.getResourceAsStream("/assets/flipperv2/textures/" + this.name);
   }

   private class_1011 read() {
      try (InputStream in = this.open()) {
         BufferedImage source = ImageIO.read(in);
         if (this.item && source.getHeight() > source.getWidth()) {
            // An animated one: its first picture.
            source = source.getSubimage(0, 0, source.getWidth(), source.getWidth());
         }

         int width = source.getWidth();
         int height = source.getHeight();
         int[] argb = source.getRGB(0, 0, width, height, null, 0, width);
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
