package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.modules.client.Christmas;
import flipperengine.eye.EyeMotion;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.Random;
import net.minecraft.class_332;

/** What Christmas adds to a look: falling snow, a string of lights along the top, and the hat on the eye. */
final class Festive {
   private static final int FLAKES = 150;
   private static final int[] BULBS = {0xFF4A3C, 0xFFC45A, 0x48D27C, 0x5AB4FF};
   private static final int STEPS = 14;
   private static final Picture DOT = new Picture("gui/dot.png");
   private static final Picture GLOW = new Picture("gui/halo.png");
   private static final Picture HAT = new Picture("christmas/hat.png");
   private static final Picture HAT_SMALL = new Picture("christmas/hat-small.png");
   /** x and y from 0 to 1, nearness, phase */
   private final float[][] flakes = new float[FLAKES][];
   private final float[] quads = new float[FLAKES * 16];
   private final int[] colors = new int[FLAKES];
   private float time;

   Festive() {
      Random random = new Random(24);

      for (int i = 0; i < FLAKES; i++) {
         float near = random.nextFloat();
         this.flakes[i] = new float[]{random.nextFloat(), random.nextFloat(), near * near, random.nextFloat() * 6.28F};
      }
   }

   private static boolean dressed() {
      return MenuStyle.current() == MenuStyle.CHRISTMAS;
   }

   static boolean hat() {
      return dressed() || Christmas.dresses();
   }

   /**
    * Call between Draw.begin and Draw.end, after the room and before the eye.
    *
    * @param look moves the snow a little, from -1 to 1
    */
   void draw(class_332 context, float width, float height, float delta, float look, boolean dark, float alpha) {
      this.time += delta;
      float unit = height / 810.0F;
      if (dressed() || Christmas.snows()) {
         this.snow(context, width, height, unit, delta, look, dark, alpha);
      }

      if (dressed() || Christmas.shines()) {
         this.lights(context, width, unit, dark, alpha);
      }
   }

   private void snow(class_332 context, float width, float height, float unit, float delta, float look, boolean dark, float alpha) {
      int white = dark ? 0xF4F9FF : 0x8FA6BC;

      for (int i = 0; i < FLAKES; i++) {
         float[] flake = this.flakes[i];
         float near = flake[2];
         flake[1] += (0.030F + 0.075F * near) * delta;
         flake[0] += (0.006F + 0.012F * near) * (float)Math.sin(this.time * (0.5F + 0.4F * near) + flake[3]) * delta;
         // Beyond the edges, so that no flake appears or vanishes in sight
         flake[0] -= (float)Math.floor(flake[0]);
         flake[1] -= (float)Math.floor(flake[1]);
         float size = (2.2F + 6.5F * near) * unit;
         float x = flake[0] * (width + 60.0F * unit) - 30.0F * unit - look * 14.0F * near * unit;
         float y = flake[1] * (height + 24.0F * unit) - 12.0F * unit;
         // The nearest ones are out of focus.
         float light = 0.80F - 0.38F * near;
         Picture.quad(this.quads, i, x - size / 2.0F, y - size / 2.0F, x + size / 2.0F, y + size / 2.0F);
         this.colors[i] = Math.round(255.0F * light * alpha) << 24 | white;
      }

      DOT.many(context, this.quads, this.colors);
   }

   private void lights(class_332 context, float width, float unit, boolean dark, float alpha) {
      int swags = Math.max(2, Math.round(width / (330.0F * unit)));
      int bulbs = swags * 6;
      float swag = width / swags;
      float[] wire = new float[(swags * STEPS + 1) * 4];

      for (int i = 0; i <= swags * STEPS; i++) {
         float x = swag * i / STEPS;
         float y = this.hang(x / swag, unit);
         wire[i * 4] = x;
         wire[i * 4 + 1] = y - 0.9F * unit;
         wire[i * 4 + 2] = x;
         wire[i * 4 + 3] = y + 0.9F * unit;
      }

      Color cord = dark ? new Color(0x2C4A40) : new Color(0x2F5344);
      Draw.strip(
         Draw.pose(context).method_23760().method_23761(), wire, wire.length / 2, new Color(cord.getRed(), cord.getGreen(), cord.getBlue(), Math.round(255.0F * alpha))
      );
      float[] glows = new float[bulbs * 16];
      float[] caps = new float[bulbs * 16];
      float[] shapes = new float[bulbs * 16];
      float[] shines = new float[bulbs * 16];
      int[] glow = new int[bulbs];
      int[] cap = new int[bulbs];
      int[] shape = new int[bulbs];
      int[] shine = new int[bulbs];

      for (int i = 0; i < bulbs; i++) {
         float x = width * (i + 0.5F) / bulbs;
         float y = this.hang(x / swag, unit) + 8.0F * unit;
         // Every colour breathes on its own.
         float on = 0.72F + 0.28F * (float)Math.sin(this.time * 1.7F + i % BULBS.length * 1.57F);
         int color = BULBS[i % BULBS.length];
         float halo = 27.0F * unit;
         Picture.quad(glows, i, x - halo, y - halo, x + halo, y + halo);
         glow[i] = Math.round(255.0F * (dark ? 0.50F : 0.34F) * on * alpha) << 24 | color;
         Picture.quad(caps, i, x - 2.7F * unit, y - 9.5F * unit, x + 2.7F * unit, y - 3.0F * unit);
         cap[i] = Math.round(255.0F * alpha) << 24 | cord.getRGB() & 0xFFFFFF;
         Picture.quad(shapes, i, x - 4.6F * unit, y - 6.4F * unit, x + 4.6F * unit, y + 6.4F * unit);
         shape[i] = Math.round(255.0F * (0.80F + 0.20F * on) * alpha) << 24 | color;
         Picture.quad(shines, i, x - 2.6F * unit, y - 3.6F * unit, x + 2.6F * unit, y + 3.6F * unit);
         shine[i] = Math.round(255.0F * 0.62F * on * alpha) << 24 | 0xFFF6E4;
      }

      GLOW.many(context, glows, glow);
      DOT.many(context, caps, cap);
      DOT.many(context, shapes, shape);
      DOT.many(context, shines, shine);
   }

   /** How far down the cord is, so many swags from the left. */
   private float hang(float swags, float unit) {
      float part = swags - (float)Math.floor(swags);
      return (2.0F + 4.0F * part * (1.0F - part) * (21.0F + 1.4F * (float)Math.sin(this.time * 0.8F + Math.floor(swags)))) * unit;
   }

   /**
    * Puts the hat on an eye.
    *
    * @param unit how large one pixel of the eye's pictures is
    * @param small whether the eye is drawn from its small pictures
    */
   static void wear(class_332 context, EyeMotion motion, float x, float y, float unit, float alpha, String eye, boolean small) {
      boolean chrome = eye.startsWith("chrome-");
      // The chrome eye keeps its shape when it shuts. The brow of the others comes down with the lid.
      float shut = chrome ? 0.0F : 1.0F - (float)Math.max(0.0, Math.min(1.0, motion.open()));
      float wide = 310.0F * unit;
      float tall = wide * 0.75F;
      float tilt = -11.0F + (float)motion.lookX() * 3.0F;
      double angle = Math.toRadians(tilt);
      // It turns around the middle of its fur, which is not the middle of the picture.
      float right = 0.104F * wide;
      float up = -0.36F * tall;
      float cx = x + ((float)motion.lookX() * 5.0F - 40.0F) * unit + right * (float)Math.cos(angle) - up * (float)Math.sin(angle);
      float cy = y + ((chrome ? -172.0F : -150.0F) + 62.0F * shut + (float)motion.lookY() * 4.0F) * unit + right * (float)Math.sin(angle) + up * (float)Math.cos(angle);
      (small ? HAT_SMALL : HAT).draw(context, cx - wide / 2.0F, cy - tall / 2.0F, wide, tall, 0.0F, 0.0F, 1.0F, 1.0F, tilt, alpha);
   }
}
