package dev.lvstrng.FrTlean.cosmetics;

import java.util.ArrayList;
import java.util.List;

public final class Mesh {
   public final List<float[]> pos = new ArrayList<>();
   public final List<float[]> nrm = new ArrayList<>();
   public final List<int[]> col = new ArrayList<>();
   public final List<Boolean> glow = new ArrayList<>();
   public final List<float[]> haloPos = new ArrayList<>();
   public final List<int[]> haloCol = new ArrayList<>();
   /** Closed all around, so its far side is never seen. */
   boolean solid;
   private Packed packed;

   /** The faces in one row, four corners to each. */
   static final class Packed {
      final int faces;
      final float[] at;
      final float[] facing;
      final int[] tint;
      final boolean[] lit;

      Packed(Mesh mesh) {
         this.faces = mesh.pos.size();
         this.at = new float[this.faces * 12];
         this.facing = new float[this.faces * 12];
         this.tint = new int[this.faces * 4];
         this.lit = new boolean[this.faces];

         for (int f = 0; f < this.faces; f++) {
            float[] pos = mesh.pos.get(f);
            float[] nrm = mesh.nrm.get(f);
            int[] color = mesh.col.get(f);
            this.lit[f] = mesh.glow.get(f);

            for (int i = 0; i < 4; i++) {
               // Of a face with three corners the last one counts twice
               int k = Math.min(i, color.length - 1);
               this.tint[f * 4 + i] = color[k];
               System.arraycopy(pos, k * 3, this.at, f * 12 + i * 3, 3);
               System.arraycopy(nrm, k * 3, this.facing, f * 12 + i * 3, 3);
            }
         }
      }
   }

   Packed packed() {
      if (this.packed == null || this.packed.faces != this.pos.size()) {
         this.packed = new Packed(this);
      }

      return this.packed;
   }

   public static final Mesh.Material GOLD = new Mesh.Material(-9747194, -2712030, -4704, 22.0, 0.75, false);
   public static final Mesh.Material GLOSS_BLACK = new Mesh.Material(-16316663, -15066593, -7566182, 26.0, 0.65, false);
   public static final Mesh.Material SATIN_BLACK = new Mesh.Material(-16119284, -15132387, -11908524, 10.0, 0.25, false);
   public static final Mesh.Material RED_CRYSTAL = new Mesh.Material(-9830394, -1896418, -25958, 14.0, 0.55, true);
   public static final Mesh.Material RED_GEM = new Mesh.Material(-10878968, -3141604, -34176, 30.0, 0.9, true);
   public static final Mesh.Material BONE = new Mesh.Material(-16248812, -15257030, -10575958, 12.0, 0.35, false);
   public static final Mesh.Material TEAL = new Mesh.Material(-15836574, -13646641, -4785153, 16.0, 0.6, true);

   public void tri(double[] var1, double[] var2, double[] var3, double[] var4, double[] var5, double[] var6, Mesh.Material var7) {
      this.pos
         .add(
            new float[]{
               (float)var1[0], (float)var1[1], (float)var1[2], (float)var2[0], (float)var2[1], (float)var2[2], (float)var3[0], (float)var3[1], (float)var3[2]
            }
         );
      this.nrm
         .add(
            new float[]{
               (float)var4[0], (float)var4[1], (float)var4[2], (float)var5[0], (float)var5[1], (float)var5[2], (float)var6[0], (float)var6[1], (float)var6[2]
            }
         );
      this.col.add(new int[]{var7.shade(var4), var7.shade(var5), var7.shade(var6)});
      this.glow.add(var7.emissive);
   }

   public void flat(double[] var1, double[] var2, double[] var3, Mesh.Material var4) {
      double[] var5 = norm(cross(sub(var2, var1), sub(var3, var1)));
      this.tri(var1, var2, var3, var5, var5, var5, var4);
   }

   public void halo(double[] var1, double[] var2, double[] var3, int var4, int var5, int var6) {
      this.haloPos
         .add(
            new float[]{
               (float)var1[0], (float)var1[1], (float)var1[2], (float)var2[0], (float)var2[1], (float)var2[2], (float)var3[0], (float)var3[1], (float)var3[2]
            }
         );
      this.haloCol.add(new int[]{var4, var5, var6});
   }

   public void grid(double[][][] var1, boolean var2, Mesh.Material var3) {
      int var4 = var1.length;
      int var5 = var1[0].length;
      double[][][] var6 = new double[var4][var5][];

      for (int var7 = 0; var7 < var4; var7++) {
         for (int var8 = 0; var8 < var5; var8++) {
            double[] var9 = sub(
               var1[var7][var2 ? (var8 + 1) % var5 : Math.min(var5 - 1, var8 + 1)], var1[var7][var2 ? (var8 - 1 + var5) % var5 : Math.max(0, var8 - 1)]
            );
            double[] var10 = sub(var1[Math.min(var4 - 1, var7 + 1)][var8], var1[Math.max(0, var7 - 1)][var8]);
            double[] var11 = cross(var9, var10);
            if (len(var11) < 1.0E-9) {
               int var12 = var7 == 0 ? 1 : var4 - 2;
               var11 = cross(
                  sub(
                     var1[var12][var2 ? (var8 + 1) % var5 : Math.min(var5 - 1, var8 + 1)], var1[var12][var2 ? (var8 - 1 + var5) % var5 : Math.max(0, var8 - 1)]
                  ),
                  var10
               );
            }

            var6[var7][var8] = norm(var11);
         }
      }

      int var13 = var2 ? var5 : var5 - 1;

      for (int var14 = 0; var14 < var4 - 1; var14++) {
         for (int var15 = 0; var15 < var13; var15++) {
            int var16 = (var15 + 1) % var5;
            this.tri(var1[var14][var15], var1[var14][var16], var1[var14 + 1][var16], var6[var14][var15], var6[var14][var16], var6[var14 + 1][var16], var3);
            this.tri(
               var1[var14][var15], var1[var14 + 1][var16], var1[var14 + 1][var15], var6[var14][var15], var6[var14 + 1][var16], var6[var14 + 1][var15], var3
            );
         }
      }
   }

   public void lathe(double var1, double var3, double[][] var5, int var6, double var7, double var9, Mesh.Material var11) {
      double[][][] var12 = new double[var5.length][var6][];

      for (int var13 = 0; var13 < var5.length; var13++) {
         for (int var14 = 0; var14 < var6; var14++) {
            double var15 = (Math.PI * 2) * var14 / var6;
            var12[var13][var14] = new double[]{var1 + Math.cos(var15) * var5[var13][1] * var7, var5[var13][0], var3 + Math.sin(var15) * var5[var13][1] * var9};
         }
      }

      this.grid(var12, true, var11);
   }

   static double[] v(double var0, double var2, double var4) {
      return new double[]{var0, var2, var4};
   }

   static double[] add(double[] var0, double[] var1) {
      return new double[]{var0[0] + var1[0], var0[1] + var1[1], var0[2] + var1[2]};
   }

   static double[] sub(double[] var0, double[] var1) {
      return new double[]{var0[0] - var1[0], var0[1] - var1[1], var0[2] - var1[2]};
   }

   static double[] mul(double[] var0, double var1) {
      return new double[]{var0[0] * var1, var0[1] * var1, var0[2] * var1};
   }

   static double dot(double[] var0, double[] var1) {
      return var0[0] * var1[0] + var0[1] * var1[1] + var0[2] * var1[2];
   }

   static double[] cross(double[] var0, double[] var1) {
      return new double[]{var0[1] * var1[2] - var0[2] * var1[1], var0[2] * var1[0] - var0[0] * var1[2], var0[0] * var1[1] - var0[1] * var1[0]};
   }

   static double len(double[] var0) {
      return Math.sqrt(dot(var0, var0));
   }

   static double[] norm(double[] var0) {
      double var1 = len(var0);
      return var1 < 1.0E-12 ? new double[]{0.0, -1.0, 0.0} : new double[]{var0[0] / var1, var0[1] / var1, var0[2] / var1};
   }

   static int blend(int var0, int var1, double var2) {
      var2 = Math.max(0.0, Math.min(1.0, var2));
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      int var6 = var0 & 0xFF;
      int var7 = var1 >> 16 & 0xFF;
      int var8 = var1 >> 8 & 0xFF;
      int var9 = var1 & 0xFF;
      return 0xFF000000
         | (int)Math.round(var4 + (var7 - var4) * var2) << 16
         | (int)Math.round(var5 + (var8 - var5) * var2) << 8
         | (int)Math.round(var6 + (var9 - var6) * var2);
   }

   public static final class Material {
      final int dark;
      final int mid;
      final int bright;
      final double shiny;
      final double spec;
      final boolean emissive;
      private static final double[] KEY = Mesh.norm(new double[]{-0.35, -0.85, -0.45});
      private static final double[] HALF = Mesh.norm(new double[]{-0.175, -0.525, -1.15});

      Material(int var1, int var2, int var3, double var4, double var6, boolean var8) {
         this.dark = var1;
         this.mid = var2;
         this.bright = var3;
         this.shiny = var4;
         this.spec = var6;
         this.emissive = var8;
      }

      int shade(double[] var1) {
         double var2 = Math.max(0.0, Math.min(1.0, -var1[1] * 0.5 + 0.5));
         double var4 = Math.max(0.0, Mesh.dot(var1, KEY));
         int var6 = var2 < 0.5 ? Mesh.blend(this.dark, this.mid, var2 * 2.0) : Mesh.blend(this.mid, this.bright, Math.pow((var2 - 0.5) * 2.0, 1.6));
         var6 = Mesh.blend(var6, this.mid, 0.35 * (1.0 - var4));
         double var7 = Math.pow(Math.max(0.0, Mesh.dot(var1, HALF)), this.shiny) * this.spec;
         return Mesh.blend(var6, -1, Math.min(1.0, var7));
      }
   }
}
