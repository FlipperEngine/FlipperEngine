package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Theme;
import flipperengine.eye.EyeMotion;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_332;
import org.joml.Matrix4f;

/** Draws the eye with game textures. They are read when first needed and given back after a while without use. */
public final class EyeView {
   private static final int FRAMES = 16;
   private static final float WIDTH = 768.0F;
   private static final float HEIGHT = 512.0F;
   private static final float LENS = 386.0F;
   /** The iris of the white eye is nearly black, and a color on black stays black. This one is painted brighter. */
   private static final String LIT = " lit";
   private static final Map<String, CompletableFuture<class_1011>> IMAGES = new HashMap<>();
   private static final Map<String, class_1043> TEXTURES = new HashMap<>();
   private static long lastUse;
   private static class_1043 shadow;

   private EyeView() {
   }

   /** Reads the large pictures ahead of time, so the eye is there from the first frame. */
   public static void prepare() {
      prepare(MenuStyle.current().eye);
   }

   public static boolean isReady() {
      prepare();
      return IMAGES.values().stream().allMatch(CompletableFuture::isDone);
   }

   private static void prepare(String set) {
      lastUse = System.currentTimeMillis();
      if (!IMAGES.containsKey(set + "ball") && !TEXTURES.containsKey(set + "ball")) {
         for (String name : new String[]{"ball", "lens", "pupil", "gloss"}) {
            read(set + name);
         }

         for (int i = 0; i < FRAMES; i++) {
            read(set + lid(i));
         }
      }
   }

   public static void releaseIfIdle() {
      if (isLoaded() && System.currentTimeMillis() - lastUse > 5000L) {
         release();
      }
   }

   public static void release() {
      TEXTURES.values().forEach(texture -> texture.close());
      TEXTURES.clear();
      IMAGES.values().forEach(image -> image.thenAccept(class_1011::close));
      IMAGES.clear();
   }

   public static boolean isLoaded() {
      return !TEXTURES.isEmpty() || !IMAGES.isEmpty();
   }

   private static String lid(int frame) {
      return "lids-" + (frame < 10 ? "0" : "") + frame;
   }

   private static void read(String name) {
      IMAGES.put(name, CompletableFuture.supplyAsync(() -> {
         if (name.endsWith(LIT)) {
            return Picture.lit("eye/" + name.substring(0, name.length() - LIT.length()) + ".png");
         }

         try (InputStream in = EyeView.class.getResourceAsStream("/assets/flipperv2/textures/eye/" + name + ".png")) {
            return class_1011.method_4309(in);
         } catch (IOException e) {
            throw new IllegalStateException(e);
         }
      }));
   }

   private static class_1043 texture(String name) {
      class_1043 texture = TEXTURES.get(name);
      CompletableFuture<class_1011> image = IMAGES.get(name);
      if (texture == null && image != null && image.isDone() && !image.isCompletedExceptionally()) {
         texture = Draw.texture("eye " + name, image.join(), true);
         TEXTURES.put(name, texture);
         IMAGES.remove(name);
      }

      return texture;
   }

   /**
    * Call between Draw.begin and Draw.end.
    *
    * @param eye which set of pictures, as in {@link MenuStyle#eye}
    * @param zoom 1 for the whole eye; larger values move into the pupil
    */
   public static void draw(class_332 context, EyeMotion motion, float centerX, float centerY, float height, float zoom, float alpha, String eye) {
      draw(context, motion, centerX, centerY, height, zoom, alpha, eye, null);
   }

   /** @param iris the colour the iris glows in; then the lids take of it too, and the ball and its shine take the second colour of the theme; null leaves the pictures as they are */
   static void draw(class_332 context, EyeMotion motion, float centerX, float centerY, float height, float zoom, float alpha, String eye, Color iris) {
      int glow = iris == null ? 0xFFFFFF : ClickGui.mix(iris, Color.WHITE, 0.14F).getRGB() & 0xFFFFFF;
      // The white eye is painted on paper, so all of it has to be as colored as the paper around it.
      boolean white = iris != null && eye.isEmpty();
      int skin = white ? ClickGui.mix(Color.WHITE, iris, MenuStyle.PAPER).getRGB() & 0xFFFFFF : 0xFFFFFF;
      int metal = iris == null ? 0xFFFFFF : white ? skin : ClickGui.mix(Color.WHITE, iris, 0.46F).getRGB() & 0xFFFFFF;
      // The second color lies in the white of the eye and in what shines on it.
      int ball = iris == null ? 0xFFFFFF : ClickGui.mix(Color.WHITE, Theme.other(), white ? 0.34F : 0.50F).getRGB() & 0xFFFFFF;
      int shine = iris == null ? 0xFFFFFF : ClickGui.mix(Color.WHITE, Theme.other(), 0.30F).getRGB() & 0xFFFFFF;
      // A small eye drawn from the large pictures would flicker.
      float scale = Draw.pose(context).method_23760().method_23761().m00();
      String set = (height * scale < 220.0F ? "small-" : "") + eye;
      prepare(set);
      if (white && !IMAGES.containsKey(set + "lens" + LIT) && !TEXTURES.containsKey(set + "lens" + LIT)) {
         read(set + "lens" + LIT);
      }

      double open = motion.open();
      float unit = height / HEIGHT * zoom;
      float irisX = (float)(motion.lookX() * 37.0);
      float irisY = 5.0F + (float)(motion.lookY() * 21.0);
      float follow = 1.0F - 1.0F / zoom;
      float x = centerX - irisX * follow * unit;
      float y = centerY - irisY * follow * unit;
      if (open > 0.03) {
         image(context, set + "ball", x, y, WIDTH * unit, HEIGHT * unit, alpha, ball);
         image(context, set + (white ? "lens" + LIT : "lens"), x + irisX * unit, y + irisY * unit, LENS * unit, LENS * unit, alpha, glow);
         float pupil = LENS * unit * (float)motion.pupil();
         image(context, set + "pupil", x + irisX * unit, y + irisY * unit, pupil, pupil, alpha, 0xFFFFFF);
         image(context, set + "gloss", x + (float)motion.lookX() * 11.0F * unit, y + (float)motion.lookY() * 6.0F * unit, WIDTH * unit, HEIGHT * unit, alpha, shine);
      }

      double at = open * (FRAMES - 1);
      int frame = (int)at;
      image(context, set + lid(frame), x, y, WIDTH * unit, HEIGHT * unit, alpha, metal);
      if (at - frame > 0.02) {
         image(context, set + lid(frame + 1), x, y, WIDTH * unit, HEIGHT * unit, alpha * (float)(at - frame), metal);
      }
   }

   private static void image(class_332 context, String name, float x, float y, float width, float height, float alpha, int tint) {
      class_1043 texture = texture(name);
      if (texture != null) {
         float left = x - width / 2.0F;
         float right = x + width / 2.0F;
         float top = y - height / 2.0F;
         float bottom = y + height / 2.0F;
         float[] quad = {left, bottom, 0.0F, 1.0F, right, bottom, 1.0F, 1.0F, right, top, 1.0F, 0.0F, left, top, 0.0F, 0.0F};
         Draw.quads(context, matrix(context), texture, quad, 1, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))) << 24 | tint);
      }
   }

   public static void room(class_332 context, Color paper, float alpha) {
      fill(context, paper, alpha);
   }

   /** Darkens the edge of the white room, so the game's white text stays readable there. */
   public static void shade(class_332 context, boolean top, float alpha) {
      float width = FrTlean.mc.method_22683().method_4489();
      float height = FrTlean.mc.method_22683().method_4506();
      float band = height * 0.17F;
      float outer = top ? 0.0F : height;
      float inner = top ? band : height - band;
      float[] quad = top
         ? new float[]{0.0F, inner, 0.0F, 1.0F, width, inner, 1.0F, 1.0F, width, outer, 1.0F, 0.0F, 0.0F, outer, 0.0F, 0.0F}
         : new float[]{0.0F, outer, 0.0F, 0.0F, width, outer, 1.0F, 0.0F, width, inner, 1.0F, 1.0F, 0.0F, inner, 0.0F, 1.0F};
      Draw.quads(context, matrix(context), shadow(), quad, 1, Math.round(255.0F * alpha) << 24 | 0xFFFFFF);
   }

   private static class_1043 shadow() {
      if (shadow == null) {
         class_1011 image = new class_1011(1, 64, true);

         for (int y = 0; y < 64; y++) {
            image.method_4305(0, y, Math.round(199.0F * (float)Math.pow(1.0F - (y + 0.5F) / 64.0F, 1.5)) << 24);
         }

         shadow = Draw.texture("eye shadow", image, true);
      }

      return shadow;
   }

   public static void cover(class_332 context, float alpha) {
      fill(context, Color.BLACK, alpha);
   }

   private static void fill(class_332 context, Color color, float alpha) {
      if (alpha > 0.004F) {
         float width = FrTlean.mc.method_22683().method_4489();
         float height = FrTlean.mc.method_22683().method_4506();
         float[] all = {0.0F, 0.0F, 0.0F, height, width, height, width, 0.0F};
         Draw.fan(matrix(context), all, 4, new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(255.0F * Math.min(1.0F, alpha))));
      }
   }

   private static Matrix4f matrix(class_332 context) {
      return Draw.pose(context).method_23760().method_23761();
   }
}
