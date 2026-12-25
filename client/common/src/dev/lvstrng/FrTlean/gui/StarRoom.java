package dev.lvstrng.FrTlean.gui;

import java.util.Random;
import net.minecraft.class_332;

/** Star dust behind the dark looks. Near stars are larger and move further when the eye looks around or the ring turns. */
final class StarRoom {
   private static final int STARS = 130;
   private final Picture dot = new Picture("gui/dot.png");
   /** x and y from 0 to 1, nearness, phase */
   private final float[][] stars = new float[STARS][];
   private float time;

   StarRoom() {
      Random random = new Random(21);

      for (int i = 0; i < STARS; i++) {
         float near = random.nextFloat();
         this.stars[i] = new float[]{random.nextFloat(), random.nextFloat(), near * near * near, random.nextFloat() * 6.28F};
      }
   }

   /** Call between Draw.begin and Draw.end. */
   void draw(class_332 context, float width, float height, float delta, float lookX, float lookY, float turn, float alpha) {
      this.time += delta;
      float unit = height / 810.0F;

      for (float[] star : this.stars) {
         float near = 0.25F + 0.75F * star[2];
         float x = star[0] - (lookX * 0.010F + turn * 0.030F + this.time * 0.0012F) * near;
         float y = star[1] - lookY * 0.010F * near;
         x -= (float)Math.floor(x);
         float size = (1.7F + 2.6F * star[2]) * unit;
         float light = (0.20F + 0.62F * star[2]) * (0.72F + 0.28F * (float)Math.sin(this.time * (0.6F + star[2]) + star[3]));
         this.dot.draw(context, x * width - size / 2.0F, y * height - size / 2.0F, size, size, light * alpha);
      }
   }
}
