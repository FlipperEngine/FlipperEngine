package dev.lvstrng.FrTlean.cosmetics;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** The doll's shape, and the work of bending it to a pose. Made by tools/doll. */
public final class DollMesh {
   public static final int TWO_SIDED = 1;
   public static final int GLOSS = 2;
   public static final int METAL = 4;
   public static final int LID = 8;
   public static final int RIGHT_ARM = 16;
   public static final int LEFT_ARM = 32;
   /** Everything but the head and the hair, for looking out of her own eyes. */
   public static final int HEADLESS = 256;
   private static final int TURNED = 64;
   /** One-sided, but open somewhere, so its inner side can be seen. */
   private static final int OPEN = 128;
   /** The middles of the two shine pictures on the texture, and how far they reach. */
   private static final float SHINE = 0.0586F;

   /** Takes four corners after each other. */
   public interface Pen {
      void corner(float x, float y, float z, int color, float u, float v, float nx, float ny, float nz);
   }

   public final float[] pivots;
   public final int[] parents;
   public final int places;
   public final int faces;
   private final float[] position;
   private final float[] normal;
   private final float[] uv;
   private final int[] color;
   private final byte[] bone;
   private final float[] weight;
   private final char[] corners;
   private final byte[] flags;
   private final float[] at;
   private final float[] facing;
   private final float[] merged;
   /** The first place an arm uses and the one after the last. */
   private int armFrom;
   private int armTo;
   private final boolean[] head;

   public DollMesh(InputStream stream) throws IOException {
      byte[] all = new DataInputStream(stream).readAllBytes();
      ByteBuffer in = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
      if (in.getInt() != 0x4C4C4F44) {
         throw new IOException("Not a doll");
      }

      int bones = in.getShort();
      this.places = in.getShort() & 0xFFFF;
      this.faces = in.getInt();
      this.pivots = new float[bones * 3];
      this.parents = new int[bones];
      int n = this.places;

      for (int i = 0; i < bones * 3; i++) {
         this.pivots[i] = in.getFloat();
      }

      for (int i = 0; i < bones; i++) {
         this.parents[i] = in.get();
      }

      this.position = new float[n * 3];
      this.normal = new float[n * 3];
      this.uv = new float[n * 2];
      this.color = new int[n];
      this.bone = new byte[n * 4];
      this.weight = new float[n * 4];

      for (int i = 0; i < n * 3; i++) {
         this.position[i] = in.getShort() / 1024.0F;
      }

      for (int i = 0; i < n * 3; i += 3) {
         float x = in.get() / 127.0F;
         // Turned up a little: cloth and skin let light through, and the game would leave every upright side dull
         float y = in.get() / 127.0F - 0.50F;
         float z = in.get() / 127.0F;
         float length = (float)Math.sqrt(x * x + y * y + z * z);
         length = length < 1.0E-4F ? 1.0F : length;
         this.normal[i] = x / length;
         this.normal[i + 1] = y / length;
         this.normal[i + 2] = z / length;
      }

      for (int i = 0; i < n * 2; i++) {
         this.uv[i] = (in.getShort() & 0xFFFF) / 65535.0F;
      }

      for (int i = 0; i < n; i++) {
         this.color[i] = 0xFF000000 | (in.get() & 0xFF) << 16 | (in.get() & 0xFF) << 8 | in.get() & 0xFF;
      }

      in.get(this.bone);

      for (int i = 0; i < n * 4; i++) {
         this.weight[i] = (in.get() & 0xFF) / 255.0F;
      }

      this.corners = new char[this.faces * 4];

      for (int i = 0; i < this.corners.length; i++) {
         this.corners[i] = in.getChar();
      }

      this.flags = new byte[this.faces];
      in.get(this.flags);
      this.head = new boolean[this.faces];

      for (int i = 0; i < this.faces; i++) {
         this.head[i] = DollPose.onHead(this.bone[this.corners[i * 4] * 4]);
      }

      this.armFrom = n;

      for (int i = 0; i < this.corners.length; i++) {
         if ((this.flags[i / 4] & (RIGHT_ARM | LEFT_ARM)) != 0) {
            this.armFrom = Math.min(this.armFrom, this.corners[i]);
            this.armTo = Math.max(this.armTo, this.corners[i] + 1);
         }
      }

      this.at = new float[n * 3];
      this.facing = new float[n * 3];
      this.merged = new float[bones * 12];
   }

   /**
    * Bends the model and hands every face to the pen.
    *
    * @param bones a matrix for every bone, from DollPose
    * @param view the matrix, by rows, from the model's sixteenths to where the game draws
    * @param level whether the look goes straight ahead, as in the inventory, instead of out from one point
    * @param wanted the faces to draw: those with one of these flags, HEADLESS, or all of them for 0
    */
   public void draw(float[] bones, float[] view, boolean level, boolean blink, int wanted, Pen pen) {
      boolean headless = wanted == HEADLESS;
      int only = headless ? 0 : wanted;
      float[] m = this.merged;
      int count = m.length / 12;

      for (int b = 0; b < count; b++) {
         for (int row = 0; row < 3; row++) {
            float x = view[row * 4];
            float y = view[row * 4 + 1];
            float z = view[row * 4 + 2];

            for (int column = 0; column < 4; column++) {
               m[b * 12 + row * 4 + column] = x * bones[b * 12 + column] + y * bones[b * 12 + 4 + column] + z * bones[b * 12 + 8 + column] + (column == 3 ? view[row * 4 + 3] : 0.0F);
            }
         }
      }

      float size = (float)Math.sqrt(view[0] * view[0] + view[4] * view[4] + view[8] * view[8]);
      this.bend(m, 1.0F / size, only == 0 ? 0 : this.armFrom, only == 0 ? this.places : this.armTo);
      float[] at = this.at;
      float[] facing = this.facing;

      boolean mirrored = mirrored(view);

      for (int f = 0; f < this.faces; f++) {
         int flag = this.flags[f];
         if ((flag & LID) != 0 != blink && (flag & LID) != 0 || only != 0 && (flag & only) == 0 || headless && this.head[f]) {
            continue;
         }

         int a = this.corners[f * 4] * 3;
         int b = this.corners[f * 4 + 1] * 3;
         int c = this.corners[f * 4 + 2] * 3;
         int d = this.corners[f * 4 + 3] * 3;
         float lit = 1.0F;
         boolean two = (flag & TWO_SIDED) != 0;
         if (two || only == 0 && (flag & OPEN) == 0) {
            float x1 = at[c] - at[a];
            float y1 = at[c + 1] - at[a + 1];
            float z1 = at[c + 2] - at[a + 2];
            float x2 = at[d] - at[b];
            float y2 = at[d + 1] - at[b + 1];
            float z2 = at[d + 2] - at[b + 2];
            float nx = y1 * z2 - z1 * y2;
            float ny = z1 * x2 - x1 * z2;
            float nz = x1 * y2 - y1 * x2;
            // A mirrored view turns the order of the corners round
            float seen = level ? -nz : nx * at[a] + ny * at[a + 1] + nz * at[a + 2];
            boolean flipped = (flag & TURNED) != 0 ^ mirrored;
            if (seen > 0.0F != flipped) {
               // The inner side of something closed is never seen, and drawing it would only cost time
               if (!two) {
                  continue;
               }

               // Seen from behind, cloth is lit from behind
               lit = -1.0F;
            }
         }

         if ((flag & (GLOSS | METAL)) != 0) {
            this.shine(a, b, c, d, level, (flag & METAL) != 0, pen);
            continue;
         }

         for (int k = 0; k < 4; k++) {
            int i = k == 0 ? a : k == 1 ? b : k == 2 ? c : d;
            int place = i / 3;
            int tint = this.color[place];
            if (lit < 0.0F) {
               tint = 0xFF000000 | (tint >> 16 & 0xFF) * 205 / 255 << 16 | (tint >> 8 & 0xFF) * 200 / 255 << 8 | (tint & 0xFF) * 210 / 255;
            }

            pen.corner(at[i], at[i + 1], at[i + 2], tint, this.uv[place * 2], this.uv[place * 2 + 1], facing[i] * lit, facing[i + 1] * lit, facing[i + 2] * lit);
         }
      }
   }

   private static boolean mirrored(float[] v) {
      return v[0] * (v[5] * v[10] - v[6] * v[9]) - v[1] * (v[4] * v[10] - v[6] * v[8]) + v[2] * (v[4] * v[9] - v[5] * v[8]) < 0.0F;
   }

   /** Polished leather and metal: what they show depends on where they face, seen from the eye. */
   private void shine(int a, int b, int c, int d, boolean level, boolean metal, Pen pen) {
      float[] at = this.at;
      float dx = level ? 0.0F : at[a];
      float dy = level ? 0.0F : at[a + 1];
      float dz = level ? -1.0F : at[a + 2];
      float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz) + 1.0E-6F;
      dx /= length;
      dy /= length;
      dz /= length;
      float flat = (float)Math.sqrt(dx * dx + dz * dz) + 1.0E-5F;
      float rx = -dz / flat;
      float rz = dx / flat;
      float ux = -rz * dy;
      float uy = rz * dx - rx * dz;
      float uz = rx * dy;
      // In the inventory the picture runs down, in the world up
      float up = level ? -1.0F : 1.0F;

      for (int k = 0; k < 4; k++) {
         int i = k == 0 ? a : k == 1 ? b : k == 2 ? c : d;
         float nx = this.facing[i];
         float ny = this.facing[i + 1];
         float nz = this.facing[i + 2];
         float u = nx * rx + nz * rz;
         float v = (nx * ux + ny * uy + nz * uz) * up;
         pen.corner(at[i], at[i + 1], at[i + 2], this.color[i / 3], (metal ? 0.9375F : 0.8125F) + u * SHINE, 0.6875F - v * SHINE, nx, ny, nz);
      }
   }

   private void bend(float[] m, float shrink, int from, int to) {
      float[] p = this.position;
      float[] n = this.normal;
      float[] at = this.at;
      float[] facing = this.facing;

      for (int i = from, k = from * 3, w = from * 4; i < to; i++, k += 3, w += 4) {
         float x = p[k];
         float y = p[k + 1];
         float z = p[k + 2];
         float a = n[k];
         float b = n[k + 1];
         float c = n[k + 2];
         float px = 0.0F;
         float py = 0.0F;
         float pz = 0.0F;
         float nx = 0.0F;
         float ny = 0.0F;
         float nz = 0.0F;

         for (int j = w; j < w + 4; j++) {
            float much = this.weight[j];
            if (much == 0.0F) {
               break;
            }

            int o = this.bone[j] * 12;
            px += much * (m[o] * x + m[o + 1] * y + m[o + 2] * z + m[o + 3]);
            py += much * (m[o + 4] * x + m[o + 5] * y + m[o + 6] * z + m[o + 7]);
            pz += much * (m[o + 8] * x + m[o + 9] * y + m[o + 10] * z + m[o + 11]);
            nx += much * (m[o] * a + m[o + 1] * b + m[o + 2] * c);
            ny += much * (m[o + 4] * a + m[o + 5] * b + m[o + 6] * c);
            nz += much * (m[o + 8] * a + m[o + 9] * b + m[o + 10] * c);
         }

         at[k] = px;
         at[k + 1] = py;
         at[k + 2] = pz;
         facing[k] = nx * shrink;
         facing[k + 1] = ny * shrink;
         facing[k + 2] = nz * shrink;
      }
   }
}
