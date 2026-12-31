package dev.lvstrng.FrTlean.gui;

import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_332;

/** Sparks and ash in the air of the menu. All of them are drawn at once. */
final class Embers {
   private static final int MOST = 96;
   /** Place, speed, size, age and length of life of each, and whether it is ash */
   private final float[][] all = new float[MOST][8];
   private int count;
   private float owed;

   void clear() {
      this.count = 0;
      this.owed = 0.0F;
   }

   static float any(double from, double to) {
      return (float)ThreadLocalRandom.current().nextDouble(from, to);
   }

   void add(float x, float y, float vx, float vy, float size, float life, boolean ash) {
      if (this.count < MOST && !ClickGui.still()) {
         float[] one = this.all[this.count++];
         one[0] = x;
         one[1] = y;
         one[2] = vx;
         one[3] = vy;
         one[4] = size;
         one[5] = 0.0F;
         one[6] = life;
         one[7] = ash ? 1.0F : 0.0F;
      }
   }

   void burst(float x, float y, float wide, float tall, int many, float force, boolean ash) {
      for (int i = 0; i < many; i++) {
         double angle = any(0.0, 2.0 * Math.PI);
         float fast = force * any(0.25, 1.0);
         this.add(x + any(-0.5, 0.5) * wide, y + any(-0.5, 0.5) * tall, (float)Math.cos(angle) * fast, (float)Math.sin(angle) * fast - force * 0.3F, any(1.3, ash ? 3.4 : 2.8), any(0.6, 1.9), ash);
      }
   }

   /** So many a second come up along a line. */
   void rise(float x, float y, float wide, float many, float delta) {
      this.owed += many * delta;

      while (this.owed >= 1.0F) {
         this.owed--;
         this.add(x + any(-0.5, 0.5) * wide, y, any(-10.0, 10.0), any(-46.0, -16.0), any(0.9, 2.3), any(2.4, 5.5), false);
      }
   }

   void draw(class_332 context, Lids lids, Color spark, Color ash, float delta, float alpha) {
      for (int i = this.count - 1; i >= 0; i--) {
         float[] one = this.all[i];
         one[5] += delta;
         if (one[5] >= one[6]) {
            float[] last = this.all[--this.count];
            this.all[this.count] = one;
            this.all[i] = last;
            continue;
         }

         // The air turns them this way and that.
         one[2] += (float)Math.sin(one[1] / 37.0F + one[5] * 1.9F + one[4] * 9.0F) * 34.0F * delta;
         one[2] *= 1.0F - 0.9F * delta;
         one[3] += (one[7] > 0.0F ? 30.0F : -9.0F) * delta;
         one[3] *= 1.0F - 0.7F * delta;
         one[0] += one[2] * delta;
         one[1] += one[3] * delta;
         float t = one[5] / one[6];
         float seen = Math.min(1.0F, t * 7.0F) * (1.0F - t) * alpha;
         if (one[7] > 0.0F) {
            lids.spark(one[0], one[1], one[4] * 1.7F, ClickGui.fade(ash, 0.6F * seen).getRGB());
         } else {
            float flicker = 0.65F + 0.35F * (float)Math.sin(one[5] * 17.0F + one[4] * 40.0F);
            lids.spark(one[0], one[1], one[4] * 5.0F, ClickGui.fade(spark, 0.30F * seen * flicker).getRGB());
            lids.spark(one[0], one[1], one[4] * 1.6F, ClickGui.fade(ClickGui.mix(spark, Color.WHITE, 0.45F), seen * flicker).getRGB());
         }
      }

      lids.sparks(context);
   }
}
