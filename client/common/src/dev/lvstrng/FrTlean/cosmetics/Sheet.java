package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.class_2960;
import net.minecraft.class_332;
import net.minecraft.class_4588;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Takes what the effects would hand to the game and lays it flat on the menu. Everything arrives as seen from a camera; a body of six parts stands in the
 * middle, and each piece is drawn before or after those parts, by which of them it is behind.
 */
final class Sheet {
   private static final int PARTS = 6;
   /** Pieces belonging to no part, sorted in by themselves. */
   private static final int FREE = -1;
   /** Under everything else */
   static final int FLOOR = -2;
   private final Map<class_2960, Pen> pens = new HashMap<>();
   private final Map<class_2960, Run>[] layers = layers();
   private final float[] depths = new float[PARTS];
   private final float[] sorted = new float[PARTS];
   private float x;
   private float y;
   private float zoom;
   private int part = FREE;
   private int fixed = -1;

   @SuppressWarnings("unchecked")
   private static Map<class_2960, Run>[] layers() {
      Map<class_2960, Run>[] result = new Map[PARTS * 2 + 1];
      Arrays.setAll(result, i -> new LinkedHashMap<>());
      return result;
   }

   private static final class Run {
      private final boolean light;
      private float[] at = new float[256];
      private int[] tint = new int[64];
      private int count;

      private Run(boolean light) {
         this.light = light;
      }

      private void add(float x, float y, float u, float v, int argb) {
         if (this.count == this.tint.length) {
            this.tint = Arrays.copyOf(this.tint, this.count * 2);
            this.at = Arrays.copyOf(this.at, this.count * 8);
         }

         this.at[this.count * 4] = x;
         this.at[this.count * 4 + 1] = y;
         this.at[this.count * 4 + 2] = u;
         this.at[this.count * 4 + 3] = v;
         this.tint[this.count++] = argb;
      }
   }

   /** Collects corners the way the game's own buffers do, four to a piece. */
   private final class Pen implements class_4588 {
      private final class_2960 texture;
      private final boolean light;
      private final float[] at = new float[12];
      private final float[] uv = new float[8];
      private final int[] tint = new int[4];
      private int count;

      private Pen(class_2960 texture, boolean light) {
         this.texture = texture;
         this.light = light;
      }

      private void finish() {
         if (this.count == 4) {
            Sheet.this.piece(this.texture, this.light, this.at, this.uv, this.tint);
         }

         this.count = 0;
      }

      public class_4588 method_22912(float x, float y, float z) {
         if (this.count == 4) {
            this.finish();
         }

         this.at[this.count * 3] = x;
         this.at[this.count * 3 + 1] = y;
         this.at[this.count * 3 + 2] = z;
         this.tint[this.count++] = -1;
         return this;
      }

      public class_4588 method_1336(int red, int green, int blue, int alpha) {
         return this.method_39415(alpha << 24 | red << 16 | green << 8 | blue);
      }

      public class_4588 method_39415(int argb) {
         this.tint[this.count - 1] = argb;
         return this;
      }

      public class_4588 method_22913(float u, float v) {
         this.uv[this.count * 2 - 2] = u;
         this.uv[this.count * 2 - 1] = v;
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

   /** Starts a new picture: where the middle of the view is and how large something one block wide is from one block away. */
   void begin(float x, float y, float zoom, float[] partDepths) {
      this.x = x;
      this.y = y;
      this.zoom = zoom;
      System.arraycopy(partDepths, 0, this.depths, 0, PARTS);
      System.arraycopy(partDepths, 0, this.sorted, 0, PARTS);
      Arrays.sort(this.sorted);
      this.part = FREE;
      this.fixed = -1;

      for (Map<class_2960, Run> layer : this.layers) {
         layer.values().forEach(run -> run.count = 0);
      }
   }

   class_4588 pen(class_2960 texture, boolean light) {
      Pen pen = this.pens.computeIfAbsent(texture, id -> new Pen(id, light));
      pen.finish();
      return pen;
   }

   /** What comes next lies around this part of the body, is the floor, or, with null, stands on its own. */
   void around(Integer wanted) {
      this.pens.values().forEach(Pen::finish);
      this.part = wanted == null ? FREE : wanted;
      this.fixed = -1;
   }

   /** What comes next lies in this layer, from 0 at the back to 12 in front, wherever it stands. */
   void at(int layer) {
      this.pens.values().forEach(Pen::finish);
      this.fixed = layer;
   }

   private int rank(float depth) {
      int rank = 0;

      while (rank < PARTS && this.sorted[rank] < depth) {
         rank++;
      }

      return rank;
   }

   private Run run(int layer, class_2960 texture, boolean light) {
      return this.layers[layer].computeIfAbsent(texture, id -> new Run(light));
   }

   private void piece(class_2960 texture, boolean light, float[] at, float[] uv, int[] tint) {
      float near = Math.max(Math.max(at[2], at[5]), Math.max(at[8], at[11]));
      float far = Math.min(Math.min(at[2], at[5]), Math.min(at[8], at[11]));
      if (near > -0.2F) {
         return;
      }

      // Large ones that lead away from the viewer are cut up: a flat picture has no perspective of its own, and only part of them may be hidden.
      int cuts = Math.max(1, Math.min(8, 1 + (int)((far / near - 1.0F) * 10.0F)));

      // The game leaves away whatever runs the wrong way round, as it does with its own pictures.
      float turned = 0.0F;

      for (int i = 0; i < 4; i++) {
         int k = (i + 1) % 4 * 3;
         turned += at[i * 3] / at[i * 3 + 2] * at[k + 1] / at[k + 2] - at[k] / at[k + 2] * at[i * 3 + 1] / at[i * 3 + 2];
      }

      for (int i = 0; i < cuts; i++) {
         for (int j = 0; j < cuts; j++) {
            float a = (float)i / cuts;
            float b = (float)(i + 1) / cuts;
            float c = (float)j / cuts;
            float d = (float)(j + 1) / cuts;
            float depth = mix(at, 2, 3, (a + b) / 2.0F, (c + d) / 2.0F);
            int layer;
            if (this.fixed >= 0) {
               layer = this.fixed;
            } else if (this.part == FLOOR) {
               layer = 0;
            } else if (this.part >= 0) {
               layer = this.rank(this.depths[this.part]) * 2 + (depth > this.depths[this.part] ? 2 : 0);
            } else {
               layer = this.rank(depth) * 2;
            }

            Run run = this.run(layer, texture, light);
            this.corner(run, at, uv, tint, a, c);
            this.corner(run, at, uv, tint, turned > 0.0F ? b : a, turned > 0.0F ? c : d);
            this.corner(run, at, uv, tint, b, d);
            this.corner(run, at, uv, tint, turned > 0.0F ? a : b, turned > 0.0F ? d : c);
         }
      }
   }

   /** Between the four corners, which run around the piece. */
   private static float mix(float[] of, int offset, int step, float s, float t) {
      float low = of[offset] + (of[offset + step] - of[offset]) * s;
      float high = of[offset + step * 3] + (of[offset + step * 2] - of[offset + step * 3]) * s;
      return low + (high - low) * t;
   }

   private static int mix(int[] tint, float s, float t) {
      if (tint[0] == tint[1] && tint[1] == tint[2] && tint[2] == tint[3]) {
         return tint[0];
      }

      int result = 0;

      for (int shift = 0; shift <= 24; shift += 8) {
         float low = (tint[0] >>> shift & 0xFF) * (1.0F - s) + (tint[1] >>> shift & 0xFF) * s;
         float high = (tint[3] >>> shift & 0xFF) * (1.0F - s) + (tint[2] >>> shift & 0xFF) * s;
         result |= Math.round(low + (high - low) * t) << shift;
      }

      return result;
   }

   private void corner(Run run, float[] at, float[] uv, int[] tint, float s, float t) {
      float scale = this.zoom / -mix(at, 2, 3, s, t);
      run.add(this.x + mix(at, 0, 3, s, t) * scale, this.y - mix(at, 1, 3, s, t) * scale, mix(uv, 0, 2, s, t), mix(uv, 1, 2, s, t), mix(tint, s, t));
   }

   /** One side of a part of the body itself. */
   void skin(int part, class_2960 texture, Vector3f[] corners, float[] uv, int argb) {
      Run run = this.run(this.rank(this.depths[part]) * 2 + 1, texture, false);

      for (int i = 0; i < 4; i++) {
         float scale = this.zoom / Math.max(0.2F, -corners[i].z);
         run.add(this.x + corners[i].x * scale, this.y - corners[i].y * scale, uv[i * 2], uv[i * 2 + 1], argb);
      }
   }

   /** Loose corners, four to a piece, already in the order they cover each other; they go over everything else. */
   void over(class_2960 texture, float x, float y, float z, float u, float v, int argb) {
      float scale = this.zoom / Math.max(0.2F, -z);
      this.run(PARTS * 2, texture, false).add(this.x + x * scale, this.y - y * scale, u, v, argb);
   }

   void draw(class_332 context, Matrix4f matrix, float alpha) {
      this.around(null);

      for (Map<class_2960, Run> layer : this.layers) {
         layer.forEach((texture, run) -> {
            if (run.count == 0) {
               return;
            }

            if (alpha < 0.999F) {
               for (int i = 0; i < run.count; i++) {
                  int argb = run.tint[i];
                  int hidden = Math.round((argb >>> 24) * (run.light ? 1.0F : alpha)) << 24;
                  if (run.light) {
                     run.tint[i] = hidden | Math.round((argb >> 16 & 0xFF) * alpha) << 16 | Math.round((argb >> 8 & 0xFF) * alpha) << 8 | Math.round((argb & 0xFF) * alpha);
                  } else {
                     run.tint[i] = hidden | argb & 0xFFFFFF;
                  }
               }
            }

            Draw.corners(context, matrix, FrTlean.mc.method_1531().method_4619(texture), run.at, run.tint, run.count, run.light);
         });
      }
   }
}
