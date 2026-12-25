package dev.lvstrng.FrTlean.cosmetics;

public final class CosmeticModels {
   private static Mesh korblox;
   private static Mesh crown;
   private static Mesh helm;
   private static Mesh stars;
   static final Mesh.Material PALE_GOLD = new Mesh.Material(-7706082, -995478, -2356, 18.0, 0.6, false);

   private CosmeticModels() {
   }

   public static synchronized Mesh korblox() {
      return korblox != null ? korblox : (korblox = buildKorblox());
   }

   public static synchronized Mesh crown() {
      return crown != null ? crown : (crown = buildCrown());
   }

   public static synchronized Mesh helm() {
      return helm != null ? helm : (helm = buildHelm());
   }

   public static synchronized Mesh stars() {
      return stars != null ? stars : (stars = buildStars());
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

   private static Mesh buildKorblox() {
      Mesh var0 = new Mesh();
      double[][] var1 = new double[][]{
         {-0.05, 0.0},
         {0.0, 1.55},
         {0.35, 1.85},
         {0.9, 1.75},
         {1.5, 1.35},
         {1.9, 1.02},
         {3.2, 0.9},
         {4.8, 0.8},
         {5.7, 0.82},
         {6.2, 1.02},
         {6.55, 1.06},
         {6.95, 0.86},
         {7.6, 0.72},
         {8.8, 0.64},
         {9.9, 0.56}
      };
      var0.lathe(0.0, 0.05, var1, 18, 1.0, 0.82, Mesh.BONE);
      double[][] var2 = new double[][]{{9.9, 0.56}, {10.6, 0.5}, {11.3, 0.36}, {11.9, 0.19}, {12.35, 0.06}, {12.5, 0.0}};
      var0.lathe(0.0, 0.05, var2, 18, 1.0, 0.82, Mesh.TEAL);
      glowBall(var0, Mesh.v(0.0, 11.6, 0.05), 1.25, 1882577120);
      glowBall(var0, Mesh.v(0.0, 10.6, 0.05), 0.9, 1077270752);
      return var0;
   }

   private static Mesh buildCrown() {
      Mesh var0 = new Mesh();
      double var1 = 4.62;
      double var3 = -8.15;
      byte var5 = 72;
      byte var6 = 14;
      double[][][] var7 = new double[var5][var6 + 1][];

      for (int var8 = 0; var8 < var5; var8++) {
         double var9 = (Math.PI * 2) * var8 / var5;
         double var11 = Math.cos(var9);
         double var13 = Math.sin(var9);

         for (int var15 = 0; var15 <= var6; var15++) {
            double var16 = (Math.PI * 2) * var15 / var6;
            double var18 = Math.cos(var16);
            double var20 = Math.sin(var16);
            double var22 = 0.45;
            double var24 = Math.signum(var18) * Math.pow(Math.abs(var18), var22) * 0.42;
            double var26 = Math.signum(var20) * Math.pow(Math.abs(var20), var22) * 1.15;
            var7[var8][var15] = Mesh.v(var11 * (var1 + var24), var3 + var26, var13 * (var1 + var24));
         }
      }

      double[][][] var40 = new double[var6 + 1][var5][];

      for (int var41 = 0; var41 <= var6; var41++) {
         for (int var10 = 0; var10 < var5; var10++) {
            var40[var41][var10] = var7[var10][var41];
         }
      }

      var0.grid(var40, true, Mesh.SATIN_BLACK);

      for (double var12 : new double[]{var3 - 1.15, var3 + 1.15}) {
         double[][] var14 = new double[var5 + 1][];
         double[] var52 = new double[var5 + 1];

         for (int var54 = 0; var54 <= var5; var54++) {
            double var17 = (Math.PI * 2) * var54 / var5;
            var14[var54] = Mesh.v(Math.cos(var17) * (var1 + 0.05), var12, Math.sin(var17) * (var1 + 0.05));
            var52[var54] = 0.2;
         }

         tube(var0, var14, var52, 8, Mesh.v(0.0, -1.0, 0.0), Mesh.GLOSS_BLACK);
      }

      for (int var43 = 0; var43 < 12; var43++) {
         double var46 = (Math.PI * 2) * var43 / 12.0 + (Math.PI / 12);
         if (!(Math.sin(var46) < -0.93)) {
            double[] var49 = Mesh.v(Math.cos(var46) * (var1 + 0.42), var3 + (var43 % 2 == 0 ? 0.0 : 0.15), Math.sin(var46) * (var1 + 0.42));
            double var50 = var43 % 2 == 0 ? 0.62 : 0.48;
            sphere(var0, var49, var50, var50, var50, 8, 12, Mesh.RED_GEM);
            glowBall(var0, var49, var50 * 1.35, 822026288);
         }
      }

      double var44 = -var1 - 0.55;
      double var48 = var3 - 0.4;
      double var51 = 11.5;
      double var53 = var48 - 3.0;
      byte var55 = 32;
      byte var56 = 22;
      double[][][] var19 = new double[var56 + 1][var55][];

      for (int var57 = 0; var57 <= var56; var57++) {
         double var21 = var48 + 1.6 - (var51 + 1.6) * var57 / var56;
         double var23;
         if (var21 >= var53) {
            double var25 = (var21 - var53) / (var48 + 1.6 - var53);
            var23 = Math.pow(1.0 - var25, 0.85);
         } else {
            double var67 = (var53 - var21) / (var53 - (var48 - var51));
            var23 = Math.pow(1.0 - var67, 1.15);
         }

         for (int var68 = 0; var68 < var55; var68++) {
            double var69 = (Math.PI * 2) * var68 / var55;
            double var28 = Math.cos(var69);
            double var30 = Math.sin(var69);
            double var32 = 0.62;
            double var34 = 2.25 * var23;
            double var36 = 1.05 * var23;
            double var38 = Math.pow(
               Math.pow(Math.abs(var28) / Math.max(1.0E-4, var34), var32) + Math.pow(Math.abs(var30) / Math.max(1.0E-4, var36), var32), -1.0 / var32
            );
            var19[var57][var68] = Mesh.v(var28 * var38, var21, var44 + var30 * var38);
         }
      }

      var0.grid(var19, true, Mesh.RED_CRYSTAL);
      flare(var0, Mesh.v(0.0, var53 - 0.3, var44 - 0.2), 3.2, -1056976688);
      glowBall(var0, Mesh.v(0.0, var53 - 0.5, var44), 2.6, 1895764000);
      glowBall(var0, Mesh.v(0.0, var53 - 4.0, var44), 1.8, 1358893088);
      double[] var58 = Mesh.v(0.0, var48 - var51 - 1.15, var44);
      pillow(var0, var58, Mesh.v(1.0, 0.0, 0.0), Mesh.v(0.0, -1.0, 0.0), starOutline(1.55, 0.66, 5, Math.PI / 2), 0.55, Mesh.GLOSS_BLACK);
      flare(var0, Mesh.v(-4.3, var48 - 6.5, var44 + 0.4), 1.2, -1057013696);

      for (double var65 : new double[]{-2.5707963267948966, -0.5707963267948966, 0.8207963267948966, 2.3207963267948966}) {
         double[] var70 = Mesh.v(Math.cos(var65) * (var1 + 0.25), var3 - 1.4, Math.sin(var65) * (var1 + 0.25));
         double[] var27 = Mesh.v(-Math.sin(var65), 0.0, Math.cos(var65));
         byte var73 = 18;
         double[][] var29 = new double[var73 + 1][];
         double[] var74 = new double[var73 + 1];
         double var31 = 1.35;

         for (int var33 = 0; var33 <= var73; var33++) {
            double var75 = (double)var33 / var73;
            double var76 = Math.PI * (0.15 + 0.7 * var75) + Math.PI;
            double[] var77 = Mesh.add(Mesh.mul(var27, Math.cos(var76) * var31), Mesh.v(0.0, -Math.sin(var76) * var31 - var31 * 0.95, 0.0));
            var29[var33] = Mesh.add(var70, var77);
            var74[var33] = 0.05 + 0.4 * Math.pow(Math.sin(Math.PI * var75), 0.8);
         }

         tube(var0, var29, var74, 10, Mesh.norm(Mesh.v(Math.cos(var65), 0.0, Math.sin(var65))), Mesh.GLOSS_BLACK);
      }

      for (double var66 : new double[]{-2.0707963267948966, -1.0707963267948966, 0.0, Math.PI, Math.PI / 2}) {
         double[] var71 = Mesh.v(Math.cos(var66) * (var1 + 0.35), var3 - 1.55, Math.sin(var66) * (var1 + 0.35));
         double[] var72 = Mesh.v(-Math.sin(var66), 0.0, Math.cos(var66));
         pillow(var0, var71, var72, Mesh.v(0.0, -1.0, 0.0), starOutline(0.95, 0.4, 5, Math.PI / 2), 0.32, Mesh.GLOSS_BLACK);
      }

      return var0;
   }

   private static Mesh buildHelm() {
      Mesh var0 = new Mesh();
      double var1 = -4.25;
      double var3 = 0.2;
      shell(var0, 5.15, 5.0, 5.15, var1, var3, Mesh.GOLD, false);
      shell(var0, 4.75, 4.65, 4.75, var1, var3, new Mesh.Material(-12966652, -8760304, -4617686, 6.0, 0.1, false), true);
      byte var5 = 26;
      double[][] var6 = new double[var5 + 1][];
      double[] var7 = new double[var5 + 1];

      for (int var8 = 0; var8 <= var5; var8++) {
         double var9 = -1.319468914507713 + 2.9845130209103035 * var8 / var5;
         var6[var8] = Mesh.v(0.0, var1 - Math.cos(var9) * 5.25, var3 + Math.sin(var9) * 5.25);
         var7[var8] = 0.55 * Math.pow(Math.sin(Math.PI * var8 / var5), 0.35) + 0.05;
      }

      tube(var0, var6, var7, 12, Mesh.v(1.0, 0.0, 0.0), Mesh.GOLD);
      byte var22 = 20;
      double[][] var23 = new double[var22 + 1][];
      double[] var10 = new double[var22 + 1];

      for (int var11 = 0; var11 <= var22; var11++) {
         double var12 = -3.9 + 7.8 * var11 / var22;
         double var14 = Math.pow(Math.max(0.0, 1.0 - Math.pow(Math.abs(var12) / 5.15, 5.2631578947368425)), 0.19) * 5.2;
         var23[var11] = Mesh.v(var12, -6.35, var3 - var14);
         var10[var11] = 0.42;
      }

      tube(var0, var23, var10, 10, Mesh.v(0.0, -1.0, 0.0), Mesh.GOLD);

      for (byte var24 = -1; var24 <= 1; var24 += 2) {
         double[] var26 = Mesh.v(var24 * 5.5, -2.15, -0.55);
         double[] var13 = Mesh.v(var24, 0.0, 0.0);
         double[][] var29 = new double[][]{
            {-0.55, 0.0}, {-0.55, 1.6}, {-0.48, 1.95}, {-0.3, 2.18}, {0.0, 2.25}, {0.3, 2.18}, {0.48, 1.95}, {0.55, 1.75}, {0.5, 1.55}, {0.42, 1.5}
         };
         latheAxis(var0, var26, var13, Mesh.v(0.0, 0.0, 1.0), var29, 40, Mesh.GOLD);
         double[][] var15 = new double[][]{{0.42, 1.5}, {0.5, 1.2}, {0.56, 0.8}, {0.6, 0.4}, {0.61, 0.0}};
         latheAxis(var0, var26, var13, Mesh.v(0.0, 0.0, 1.0), var15, 40, PALE_GOLD);
         double var16 = var26[0] + var24 * 0.55;
         double var18 = var26[1];
         double var20 = var26[2];
         emboss(var0, var16, var24, var18 - 1.05, var18 - 0.62, var20 - 0.95, var20 + 0.95);
         emboss(var0, var16, var24, var18 - 0.62, var18 + 1.0, var20 - 0.3, var20 + 0.3);
      }

      for (int var25 = 0; var25 < 3; var25++) {
         double[] var27 = Mesh.v(-5.4 - var25 * 0.25, -3.6 - var25 * 1.55, 2.3 + var25 * 0.55);
         double var28 = 0.45 + var25 * 0.22;
         double[] var30 = Mesh.norm(Mesh.v(0.0, -Math.sin(var28) * 0.25, Math.cos(var28)));
         double[] var31 = Mesh.norm(Mesh.v(-0.15, -Math.cos(var28), -Math.sin(var28) * 0.35));
         pillow(var0, var27, var30, var31, roundedRect(3.0, 1.25, 0.35, 5), 0.22, Mesh.GOLD);
      }

      return var0;
   }

   private static void shell(Mesh var0, double var1, double var3, double var5, double var7, double var9, Mesh.Material var11, boolean var12) {
      byte var13 = 30;
      byte var14 = 64;
      double var15 = 0.38;
      double[][][] var17 = new double[var13 + 1][var14 + 1][];

      for (int var18 = 0; var18 <= var13; var18++) {
         double var19 = (-Math.PI / 2) + 2.9530970943744053 * var18 / var13;

         for (int var21 = 0; var21 <= var14; var21++) {
            double var22 = (Math.PI * 2) * var21 / var14;
            double var24 = Math.cos(var19);
            double var26 = Math.sin(var19);
            double var28 = Math.signum(var24 * Math.cos(var22)) * Math.pow(Math.abs(var24 * Math.cos(var22)), var15) * var1;
            double var30 = Math.signum(var26) * Math.pow(Math.abs(var26), var15) * var3;
            double var32 = Math.signum(var24 * Math.sin(var22)) * Math.pow(Math.abs(var24 * Math.sin(var22)), var15) * var5;
            var17[var18][var21] = Mesh.v(var28, var7 + var30, var9 + var32);
         }
      }

      Mesh var34 = new Mesh();
      var34.grid(var17, false, var11);
      int var35 = var13 * var14;

      for (int var20 = 0; var20 < var34.pos.size(); var20++) {
         float[] var36 = var34.pos.get(var20);
         double var37 = (var36[0] + var36[3] + var36[6]) / 3.0;
         double var38 = (var36[1] + var36[4] + var36[7]) / 3.0;
         double var39 = (var36[2] + var36[5] + var36[8]) / 3.0;
         if (!(var39 < var9 - 1.7) || !(var38 > -6.2) || !(Math.abs(var37) < 3.75)) {
            var0.pos.add(var36);
            float[] var40 = var34.nrm.get(var20);
            if (var12) {
               var40 = new float[]{-var40[0], -var40[1], -var40[2], -var40[3], -var40[4], -var40[5], -var40[6], -var40[7], -var40[8]};
            }

            var0.nrm.add(var40);
            var0.col.add(var34.col.get(var20));
            var0.glow.add(false);
         }
      }
   }

   private static void emboss(Mesh var0, double var1, int var3, double var4, double var6, double var8, double var10) {
      double var12 = 0.38 * var3;
      double[][] var14 = new double[][]{
         Mesh.v(var1 + var12, var4, var8), Mesh.v(var1 + var12, var4, var10), Mesh.v(var1 + var12, var6, var10), Mesh.v(var1 + var12, var6, var8)
      };
      double[][] var15 = new double[][]{Mesh.v(var1, var4, var8), Mesh.v(var1, var4, var10), Mesh.v(var1, var6, var10), Mesh.v(var1, var6, var8)};
      var0.flat(var14[0], var14[1], var14[2], Mesh.GOLD);
      var0.flat(var14[0], var14[2], var14[3], Mesh.GOLD);

      for (int var16 = 0; var16 < 4; var16++) {
         int var17 = (var16 + 1) % 4;
         var0.flat(var15[var16], var15[var17], var14[var17], Mesh.GOLD);
         var0.flat(var15[var16], var14[var17], var14[var16], Mesh.GOLD);
      }
   }

   private static Mesh buildStars() {
      Mesh var0 = new Mesh();
      double var1 = 4.7;
      byte var3 = 10;

      for (int var4 = 0; var4 < var3; var4++) {
         double var5 = (Math.PI * 2) * var4 / var3 - (Math.PI / 2);
         double var7 = var4 % 2 == 0 ? 3.0 : 2.15;
         double[] var9 = Mesh.v(-Math.sin(var5), 0.0, Math.cos(var5));
         double var10 = 0.32;
         double[] var12 = Mesh.norm(Mesh.v(Math.cos(var5) * var10, -1.0, Math.sin(var5) * var10));
         double[] var13 = Mesh.v(Math.cos(var5) * var1, -8.3 - var7 * 0.42, Math.sin(var5) * var1);
         pillow(var0, var13, var9, var12, starOutline(var7, var7 * 0.44, 5, (Math.PI / 2) + var4 * 0.47 % 0.6 - 0.3), 0.85, Mesh.GLOSS_BLACK);
      }

      for (int var14 = 0; var14 < var3; var14++) {
         double var15 = (Math.PI * 2) * (var14 + 0.5) / var3 - (Math.PI / 2);
         double[] var16 = Mesh.v(-Math.sin(var15), 0.0, Math.cos(var15));
         double[] var8 = Mesh.norm(Mesh.v(Math.cos(var15) * 0.15, -1.0, Math.sin(var15) * 0.15));
         double[] var17 = Mesh.v(Math.cos(var15) * (var1 - 0.35), -8.85, Math.sin(var15) * (var1 - 0.35));
         pillow(var0, var17, var16, var8, starOutline(1.45, 0.62, 5, (Math.PI / 2) + var14 * 0.9), 0.6, Mesh.GLOSS_BLACK);
      }

      return var0;
   }
}
