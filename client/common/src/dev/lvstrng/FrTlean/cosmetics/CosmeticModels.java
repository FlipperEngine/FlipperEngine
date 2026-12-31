package dev.lvstrng.FrTlean.cosmetics;

public final class CosmeticModels {

   private CosmeticModels() {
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
