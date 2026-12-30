package dev.lvstrng.FrTlean.cosmetics;

public final class CosmeticModels {

   private CosmeticModels() {
   }

   static void pillow(Mesh var0, double[] var1, double[] var2, double[] var3, double[][] var4, double var5, Mesh.Material var7) {
      double[] var8 = Mesh.norm(Mesh.cross(var2, var3));
      double[][] var9 = new double[][]{
         {0.0, 1.0}, {0.35, 0.95}, {0.65, 0.78}, {0.88, 0.45}, {1.0, 0.0}, {0.88, -0.45}, {0.65, -0.78}, {0.35, -0.95}, {0.0, -1.0}
      };
      double[][][] var10 = new double[var9.length][var4.length][];

      for (int var11 = 0; var11 < var9.length; var11++) {
         for (int var12 = 0; var12 < var4.length; var12++) {
            double var13 = var9[var11][0];
            double var15 = var9[var11][1] * var5;
            double var17 = var4[var12][0] * var13;
            double var19 = var4[var12][1] * var13;
            var10[var11][var12] = Mesh.add(Mesh.add(Mesh.add(var1, Mesh.mul(var2, var17)), Mesh.mul(var3, var19)), Mesh.mul(var8, var15));
         }
      }

      var0.grid(var10, true, var7);
   }

   static double[][] starOutline(double var0, double var2, int var4, double var5) {
      int var7 = var4 * 2;
      byte var8 = 3;
      double[][] var9 = new double[var7 * var8][];

      for (int var10 = 0; var10 < var7; var10++) {
         double var11 = var5 + Math.PI * var10 / var4;
         double var13 = var5 + Math.PI * (var10 + 1) / var4;
         double var15 = var10 % 2 == 0 ? var0 : var2;
         double var17 = var10 % 2 == 0 ? var2 : var0;
         double[] var19 = new double[]{Math.cos(var11) * var15, Math.sin(var11) * var15};
         double[] var20 = new double[]{Math.cos(var13) * var17, Math.sin(var13) * var17};

         for (int var21 = 0; var21 < var8; var21++) {
            double var22 = (double)var21 / var8;
            var9[var10 * var8 + var21] = new double[]{var19[0] + (var20[0] - var19[0]) * var22, var19[1] + (var20[1] - var19[1]) * var22};
         }
      }

      return var9;
   }

   static double[][] roundedRect(double var0, double var2, double var4, int var6) {
      double[][] var7 = new double[var6 * 4][];
      double[][] var8 = new double[][]{
         {var0 / 2.0 - var4, var2 / 2.0 - var4},
         {-var0 / 2.0 + var4, var2 / 2.0 - var4},
         {-var0 / 2.0 + var4, -var2 / 2.0 + var4},
         {var0 / 2.0 - var4, -var2 / 2.0 + var4}
      };

      for (int var9 = 0; var9 < 4; var9++) {
         for (int var10 = 0; var10 < var6; var10++) {
            double var11 = (Math.PI / 2) * var9 + (Math.PI / 2) * var10 / (var6 - 1);
            var7[var9 * var6 + var10] = new double[]{var8[var9][0] + Math.cos(var11) * var4, var8[var9][1] + Math.sin(var11) * var4};
         }
      }

      return var7;
   }

   static void tube(Mesh var0, double[][] var1, double[] var2, int var3, double[] var4, Mesh.Material var5) {
      double[][][] var6 = new double[var1.length][var3][];

      for (int var7 = 0; var7 < var1.length; var7++) {
         double[] var8 = Mesh.norm(Mesh.sub(var1[Math.min(var1.length - 1, var7 + 1)], var1[Math.max(0, var7 - 1)]));
         double[] var9 = Mesh.norm(Mesh.cross(var8, var4));
         double[] var10 = Mesh.norm(Mesh.cross(var8, var9));

         for (int var11 = 0; var11 < var3; var11++) {
            double var12 = (Math.PI * 2) * var11 / var3;
            var6[var7][var11] = Mesh.add(var1[var7], Mesh.add(Mesh.mul(var9, Math.cos(var12) * var2[var7]), Mesh.mul(var10, Math.sin(var12) * var2[var7])));
         }
      }

      var0.grid(var6, true, var5);
   }

   static void sphere(Mesh var0, double[] var1, double var2, double var4, double var6, int var8, int var9, Mesh.Material var10) {
      double[][][] var11 = new double[var8 + 1][var9][];

      for (int var12 = 0; var12 <= var8; var12++) {
         double var13 = (-Math.PI / 2) + Math.PI * var12 / var8;

         for (int var15 = 0; var15 < var9; var15++) {
            double var16 = (Math.PI * 2) * var15 / var9;
            var11[var12][var15] = Mesh.v(
               var1[0] + Math.cos(var13) * Math.cos(var16) * var2, var1[1] + Math.sin(var13) * var4, var1[2] + Math.cos(var13) * Math.sin(var16) * var6
            );
         }
      }

      var0.grid(var11, true, var10);
   }

   static void latheAxis(Mesh var0, double[] var1, double[] var2, double[] var3, double[][] var4, int var5, Mesh.Material var6) {
      double[] var7 = Mesh.norm(var2);
      double[] var8 = Mesh.norm(Mesh.cross(var7, var3));
      double[] var9 = Mesh.norm(Mesh.cross(var7, var8));
      double[][][] var10 = new double[var4.length][var5][];

      for (int var11 = 0; var11 < var4.length; var11++) {
         for (int var12 = 0; var12 < var5; var12++) {
            double var13 = (Math.PI * 2) * var12 / var5;
            double[] var15 = Mesh.add(Mesh.mul(var8, Math.cos(var13)), Mesh.mul(var9, Math.sin(var13)));
            var10[var11][var12] = Mesh.add(Mesh.add(var1, Mesh.mul(var7, var4[var11][0])), Mesh.mul(var15, var4[var11][1]));
         }
      }

      var0.grid(var10, true, var6);
   }

   static void latheAxis(Mesh var0, double[] var1, double[] var2, double[] var3, double[][] var4, int var5, Mesh.Material var6, double var7, double var9) {
      double[] var11 = Mesh.norm(var2);
      double[] var12 = Mesh.norm(Mesh.cross(var11, var3));
      double[] var13 = Mesh.norm(Mesh.cross(var11, var12));
      double[][][] var14 = new double[var4.length][var5][];

      for (int var15 = 0; var15 < var4.length; var15++) {
         for (int var16 = 0; var16 < var5; var16++) {
            double var17 = (Math.PI * 2) * var16 / var5;
            double[] var19 = Mesh.add(Mesh.mul(var12, Math.cos(var17) * var7), Mesh.mul(var13, Math.sin(var17) * var9));
            var14[var15][var16] = Mesh.add(Mesh.add(var1, Mesh.mul(var11, var4[var15][0])), Mesh.mul(var19, var4[var15][1]));
         }
      }

      var0.grid(var14, true, var6);
   }

   static void glowBall(Mesh var0, double[] var1, double var2, int var4) {
      byte var5 = 6;
      byte var6 = 10;
      int var7 = var4 & 16777215;

      for (int var8 = 0; var8 < var5; var8++) {
         double var9 = (-Math.PI / 2) + Math.PI * var8 / var5;
         double var11 = (-Math.PI / 2) + Math.PI * (var8 + 1) / var5;

         for (int var13 = 0; var13 < var6; var13++) {
            double var14 = (Math.PI * 2) * var13 / var6;
            double var16 = (Math.PI * 2) * (var13 + 1) / var6;
            double[] var18 = Mesh.v(
               var1[0] + Math.cos(var9) * Math.cos(var14) * var2, var1[1] + Math.sin(var9) * var2, var1[2] + Math.cos(var9) * Math.sin(var14) * var2
            );
            double[] var19 = Mesh.v(
               var1[0] + Math.cos(var9) * Math.cos(var16) * var2, var1[1] + Math.sin(var9) * var2, var1[2] + Math.cos(var9) * Math.sin(var16) * var2
            );
            double[] var20 = Mesh.v(
               var1[0] + Math.cos(var11) * Math.cos(var16) * var2, var1[1] + Math.sin(var11) * var2, var1[2] + Math.cos(var11) * Math.sin(var16) * var2
            );
            double[] var21 = Mesh.v(
               var1[0] + Math.cos(var11) * Math.cos(var14) * var2, var1[1] + Math.sin(var11) * var2, var1[2] + Math.cos(var11) * Math.sin(var14) * var2
            );
            int var22 = fade(var4, Math.cos(var9));
            int var23 = fade(var4, Math.cos(var11));
            var0.halo(var18, var19, var20, var22 | var7, var22 | var7, var23 | var7);
            var0.halo(var18, var20, var21, var22 | var7, var23 | var7, var23 | var7);
         }
      }
   }

   private static int fade(int var0, double var1) {
      int var3 = (int)((var0 >>> 24) * Math.max(0.0, var1) * 0.6);
      return var3 << 24;
   }

   static void flare(Mesh var0, double[] var1, double var2, int var4) {
      double[][] var5 = new double[][]{{1.0, 0.0, 0.0}, {0.0, 1.0, 0.0}, {0.0, 0.0, 1.0}};

      for (int var6 = 0; var6 < 3; var6++) {
         double[] var7 = var5[var6];
         double[] var8 = var5[(var6 + 1) % 3];
         double[] var9 = var5[(var6 + 2) % 3];
         double[] var10 = Mesh.add(var1, Mesh.mul(var7, var2));
         double[] var11 = Mesh.add(var1, Mesh.mul(var8, var2));
         double[] var12 = Mesh.add(var1, Mesh.mul(var7, -var2));
         double[] var13 = Mesh.add(var1, Mesh.mul(var8, -var2));
         double[] var14 = Mesh.add(var1, Mesh.add(Mesh.mul(var7, var2 * 0.12), Mesh.mul(var8, var2 * 0.12)));
         double[] var15 = Mesh.add(var1, Mesh.add(Mesh.mul(var7, -var2 * 0.12), Mesh.mul(var8, var2 * 0.12)));
         double[] var16 = Mesh.add(var1, Mesh.add(Mesh.mul(var7, -var2 * 0.12), Mesh.mul(var8, -var2 * 0.12)));
         double[] var17 = Mesh.add(var1, Mesh.add(Mesh.mul(var7, var2 * 0.12), Mesh.mul(var8, -var2 * 0.12)));
         int var18 = var4 & 16777215;
         var0.halo(var1, var10, var14, var4, var18, var4);
         var0.halo(var1, var14, var11, var4, var4, var18);
         var0.halo(var1, var11, var15, var4, var18, var4);
         var0.halo(var1, var15, var12, var4, var4, var18);
         var0.halo(var1, var12, var16, var4, var18, var4);
         var0.halo(var1, var16, var13, var4, var4, var18);
         var0.halo(var1, var13, var17, var4, var18, var4);
         var0.halo(var1, var17, var10, var4, var4, var18);
      }
   }

}
