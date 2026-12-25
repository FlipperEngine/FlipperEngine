package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Boosts;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;

/**
 * An item is a front, a back and up to a hundred tiny side faces, and the camera can see at most half of them. The game
 * hands all of them to the graphics card, which throws the hidden half away. Here they are left out before that.
 * Far away the side faces of a flat item are thinner than half a pixel, so they are left out as well.
 */
public final class ItemQuads {
   private static final int KEPT = 4096;
   private static final int SIDES = 0b001111;
   private static final Reference2ObjectOpenHashMap<Object, Cut> CUTS = new Reference2ObjectOpenHashMap<>();
   /** Screen pixels one block covers at a distance of one block. */
   private static float pixels;
   private static float zoom;
   private static boolean usable;
   private static boolean thin;
   private static float eyeX;
   private static float eyeY;
   private static float eyeZ;

   private ItemQuads() {
   }

   /** How much the camera zooms, as the projection says. */
   public static void lens(Matrix4f projection) {
      zoom = Math.abs(projection.m11());
   }

   static void frame() {
      pixels = zoom * FrTlean.mc.method_22683().method_4506() * 0.5F;
      usable = false;
   }

   public static void clear() {
      CUTS.clear();
      CUTS.trim();
   }

   /** Where the camera is, seen from the item that is about to be drawn. */
   public static void look(Matrix4f m) {
      usable = false;
      if (!Boost.items || !Boost.world) {
         return;
      }

      // The cross products of the axes give the inverse of the matrix, which moves the camera into the item's space.
      float ax = m.m11() * m.m22() - m.m12() * m.m21();
      float ay = m.m12() * m.m20() - m.m10() * m.m22();
      float az = m.m10() * m.m21() - m.m11() * m.m20();
      float size = m.m00() * ax + m.m01() * ay + m.m02() * az;
      if (!(size > 1.0E-9F)) {
         // Flattened or mirrored: which side faces the camera is not what it seems.
         return;
      }

      float bx = m.m21() * m.m02() - m.m22() * m.m01();
      float by = m.m22() * m.m00() - m.m20() * m.m02();
      float bz = m.m20() * m.m01() - m.m21() * m.m00();
      float cx = m.m01() * m.m12() - m.m02() * m.m11();
      float cy = m.m02() * m.m10() - m.m00() * m.m12();
      float cz = m.m00() * m.m11() - m.m01() * m.m10();
      float tx = -m.m30() / size;
      float ty = -m.m31() / size;
      float tz = -m.m32() / size;
      eyeX = tx * ax + ty * ay + tz * az;
      eyeY = tx * bx + ty * by + tz * bz;
      eyeZ = tx * cx + ty * cy + tz * cz;
      float depth = m.m20() * m.m20() + m.m21() * m.m21() + m.m22() * m.m22();
      float dx = m.m30() + (m.m00() + m.m10() + m.m20()) * 0.5F;
      float dy = m.m31() + (m.m01() + m.m11() + m.m21()) * 0.5F;
      float dz = m.m32() + (m.m02() + m.m12() + m.m22()) * 0.5F;
      float seen = pixels / 16.0F;
      float ex = eyeX - 0.5F;
      float ey = eyeY - 0.5F;
      float ez = eyeZ - 0.5F;
      // Seen from the edge an item is nothing but side faces, so there they stay.
      thin = depth * seen * seen < 0.25F * (dx * dx + dy * dy + dz * dz) && ez * ez > 0.1F * (ex * ex + ey * ey + ez * ez);
      usable = true;
   }

   /** The faces of this list that can be seen, in their old order. */
   public static List<?> cut(List<?> quads) {
      if (!usable || quads.isEmpty()) {
         return quads;
      }

      try {
         Object first = quads.get(0);
         Cut cut = CUTS.get(first);
         if (cut == null || !cut.same(quads)) {
            if (cut != null && ++cut.misses > 20) {
               // Several lists start with this face. Not worth rebuilding all the time.
               return quads;
            }

            if (CUTS.size() >= KEPT) {
               CUTS.clear();
            }

            int misses = cut == null ? 0 : cut.misses;
            cut = new Cut(quads);
            cut.misses = misses;
            CUTS.put(first, cut);
         }

         return cut.pick(quads);
      } catch (RuntimeException error) {
         usable = false;
         Boost.failed("items", error);
         return quads;
      }
   }

   private static final class Cut {
      private final Object[] quads;
      /** -x +x -y +y -z +z, or 6 for a slanted face that is always kept. */
      private final byte[] side;
      private final float[] edge = {-1.0E9F, 1.0E9F, -1.0E9F, 1.0E9F, -1.0E9F, 1.0E9F};
      private final List<?>[] made = new List<?>[64];
      private final int has;
      private final boolean flat;
      private int misses;

      Cut(List<?> from) {
         this.quads = from.toArray();
         this.side = new byte[this.quads.length];
         float[] p = new float[12];
         float near = 1.0E9F;
         float far = -1.0E9F;
         int has = 0;
         for (int i = 0; i < this.quads.length; i++) {
            Boosts.corners(this.quads[i], p);
            for (int k = 2; k < 12; k += 3) {
               near = Math.min(near, p[k]);
               far = Math.max(far, p[k]);
            }

            int side = side(p);
            this.side[i] = (byte)side;
            if (side < 6) {
               float at = p[side / 2];
               this.edge[side] = (side & 1) == 0 ? Math.max(this.edge[side], at) : Math.min(this.edge[side], at);
               has |= 1 << side;
            }
         }

         this.has = has;
         this.flat = far - near < 0.0626F + 1.0E-4F;
      }

      /** Which way a face looks, judged by its corners. What the model says about it is not always right. */
      private static int side(float[] p) {
         for (int axis = 0; axis < 3; axis++) {
            float at = p[axis];
            if (Math.abs(p[axis + 3] - at) < 1.0E-5F && Math.abs(p[axis + 6] - at) < 1.0E-5F && Math.abs(p[axis + 9] - at) < 1.0E-5F) {
               int u = (axis + 1) % 3;
               int v = (axis + 2) % 3;
               float turn = (p[6 + u] - p[u]) * (p[9 + v] - p[3 + v]) - (p[6 + v] - p[v]) * (p[9 + u] - p[3 + u]);
               return Math.abs(turn) < 1.0E-9F ? 6 : axis * 2 + (turn > 0.0F ? 1 : 0);
            }
         }

         return 6;
      }

      boolean same(List<?> other) {
         int size = other.size();
         if (size != this.quads.length) {
            return false;
         }

         for (int i = 0; i < size; i++) {
            if (other.get(i) != this.quads[i]) {
               return false;
            }
         }

         return true;
      }

      List<?> pick(List<?> all) {
         int hide = 0;
         if (eyeX >= this.edge[0] + 1.0E-3F) hide |= 1;
         if (eyeX <= this.edge[1] - 1.0E-3F) hide |= 2;
         if (eyeY >= this.edge[2] + 1.0E-3F) hide |= 4;
         if (eyeY <= this.edge[3] - 1.0E-3F) hide |= 8;
         if (eyeZ >= this.edge[4] + 1.0E-3F) hide |= 16;
         if (eyeZ <= this.edge[5] - 1.0E-3F) hide |= 32;
         if (thin && this.flat) hide |= SIDES;
         hide &= this.has;
         if (hide == 0) {
            return all;
         }

         List<?> made = this.made[hide];
         if (made == null) {
            List<Object> kept = new ArrayList<>();
            for (int i = 0; i < this.quads.length; i++) {
               if (this.side[i] == 6 || (hide >> this.side[i] & 1) == 0) {
                  kept.add(this.quads[i]);
               }
            }

            ((ArrayList<Object>)kept).trimToSize();
            made = kept;
            this.made[hide] = made;
         }

         return made;
      }
   }
}
