package dev.lvstrng.FrTlean.cosmetics;

import flipperv2.rt.Draw;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import org.joml.Matrix4f;

/**
 * Collects the pieces of many effects and hands them to the game sorted by their picture. The game starts a new drawing order whenever the picture changes,
 * and those are what costs frames; a hundred lights that change between two pictures become two orders instead of two hundred.
 */
final class Canvas {
   private static final int LIT = 15728880;
   private final List<Pen> pens = new ArrayList<>();
   private int used;
   private int start;
   private boolean strict;
   /** Whether what lies behind the viewer may be seen later on, because this is kept while the viewer turns. */
   private final boolean kept;

   Canvas(boolean kept) {
      this.kept = kept;
   }

   /** Four corners to a piece, as the game's own buffers take them. */
   static final class Pen implements class_4588 {
      private class_2960 texture;
      private boolean light;
      private boolean kept;
      private float[] at = new float[640];
      private int[] tint = new int[128];
      private int count;

      /** A corner with everything the effects need of it. */
      void add(float x, float y, float z, float u, float v, int argb) {
         if (this.count == this.tint.length) {
            this.tint = java.util.Arrays.copyOf(this.tint, this.count * 2);
            this.at = java.util.Arrays.copyOf(this.at, this.count * 10);
         }

         int i = this.count * 5;
         this.at[i] = x;
         this.at[i + 1] = y;
         this.at[i + 2] = z;
         this.at[i + 3] = u;
         this.at[i + 4] = v;
         this.tint[this.count++] = argb;
         if ((this.count & 3) == 0) {
            this.check();
         }
      }

      /** A piece nobody can see is forgotten again: added light that is black, paint that is clear, and what lies behind the viewer. */
      private void check() {
         int all = 0;
         boolean front = this.kept;

         for (int i = this.count - 4; i < this.count; i++) {
            all |= this.light ? this.tint[i] & 0xFFFFFF : this.tint[i] >>> 24;
            front |= this.at[i * 5 + 2] < 0.0F;
         }

         if (all == 0 || !front) {
            this.count -= 4;
         }
      }

      public class_4588 method_22912(float x, float y, float z) {
         throw new UnsupportedOperationException();
      }

      public class_4588 method_1336(int red, int green, int blue, int alpha) {
         return this;
      }

      public class_4588 method_39415(int argb) {
         return this;
      }

      public class_4588 method_22913(float u, float v) {
         return this;
      }

      public class_4588 method_60796(int u, int v) {
         return this;
      }

      public class_4588 method_22921(int u, int v) {
         return this;
      }

      public class_4588 method_22914(float x, float y, float z) {
         return this;
      }

      // Only asked for by the newer game
      public class_4588 method_75298(float width) {
         return this;
      }
   }

   void clear() {
      this.used = 0;
      this.start = 0;
      this.strict = false;
   }

   /** What comes next lies over everything so far. */
   void barrier() {
      this.start = this.used;
   }

   /** While strict, every piece lies over the one before it, whatever its picture. Otherwise paint comes first and light goes over it. */
   void strict(boolean on) {
      this.strict = on;
      this.barrier();
   }

   Pen pen(class_2960 texture, boolean light) {
      for (int i = this.strict ? Math.max(this.start, this.used - 1) : this.start; i < this.used; i++) {
         Pen pen = this.pens.get(i);
         if (pen.light == light && pen.texture == texture) {
            return pen;
         }
      }

      if (this.used == this.pens.size()) {
         this.pens.add(new Pen());
      }

      Pen pen = this.pens.get(this.used++);
      pen.texture = texture;
      pen.light = light;
      pen.kept = this.kept;
      pen.count = 0;
      if (!this.strict && !light) {
         // Paint goes before the light of its own stretch.
         int to = this.used - 1;

         while (to > this.start && this.pens.get(to - 1).light) {
            this.pens.set(to, this.pens.get(to - 1));
            to--;
         }

         this.pens.set(to, pen);
      }

      return pen;
   }

   /** @param turn from where the camera looked when this was made to where it looks now, or null while it is the same */
   void draw(class_4597 buffers, Matrix4f turn) {
      for (int k = 0; k < this.used; k++) {
         Pen pen = this.pens.get(k);
         if (pen.count == 0) {
            continue;
         }

         class_1921 layer = pen.light ? Draw.glowLayer(pen.texture) : Draw.glassLayer(pen.texture);
         class_4588 out = Draw.buffer(buffers, layer);
         float[] at = pen.at;

         for (int i = 0, n = pen.count & ~3; i < n; i++) {
            int j = i * 5;
            float x = at[j];
            float y = at[j + 1];
            float z = at[j + 2];
            if (turn != null) {
               float nx = turn.m00() * x + turn.m10() * y + turn.m20() * z;
               float ny = turn.m01() * x + turn.m11() * y + turn.m21() * z;
               z = turn.m02() * x + turn.m12() * y + turn.m22() * z;
               x = nx;
               y = ny;
            }

            out.method_23919(x, y, z, pen.tint[i], at[j + 3], at[j + 4], class_4608.field_21444, LIT, 0.0F, 1.0F, 0.0F);
         }
      }
   }
}
