package dev.lvstrng.FrTlean.cosmetics;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class FxModels {
   static final Mesh.Material STORM = new Mesh.Material(-15066078, -12828340, -8748916, 4.0, 0.1, false);
   static final Mesh.Material ROCKET_WHITE = new Mesh.Material(-8485748, -1775380, -1, 26.0, 0.7, false);
   static final Mesh.Material ROCKET_RED = new Mesh.Material(-10876402, -2744280, -25958, 26.0, 0.7, false);
   static final Mesh.Material WINDOW = new Mesh.Material(-15848892, -12939312, -2559745, 40.0, 1.0, false);
   static final Mesh.Material ABYSS = new Mesh.Material(-16777216, -16448248, -14015424, 30.0, 0.5, false);
   static final Mesh.Material ICE = new Mesh.Material(-11628616, -5709057, -1, 36.0, 1.0, false);
   static final Mesh.Material STONE = new Mesh.Material(-12960446, -7696490, -2959653, 8.0, 0.2, false);
   static final Mesh.Material DIRT = new Mesh.Material(-13754862, -9811410, -6260142, 4.0, 0.1, false);
   static final Mesh.Material GHOST = new Mesh.Material(-5258026, -1116417, -1, 12.0, 0.4, true);
   static final Mesh.Material IRON = new Mesh.Material(-14802908, -11183777, -4669754, 30.0, 0.8, false);
   static final Mesh.Material[] BALLOON = new Mesh.Material[]{
      new Mesh.Material(-9830384, -1562564, -19266, 40.0, 1.0, false),
      new Mesh.Material(-16110998, -13730576, -4137729, 40.0, 1.0, false),
      new Mesh.Material(-9809408, -11746, -2368, 40.0, 1.0, false),
      new Mesh.Material(-16098782, -13709206, -4128812, 40.0, 1.0, false),
      new Mesh.Material(-11924886, -5227280, -1391361, 40.0, 1.0, false)
   };
   static final Mesh.Material[] CONFETTI = new Mesh.Material[]{
      new Mesh.Material(-7730662, -53168, -16180, 10.0, 0.3, true),
      new Mesh.Material(-16106870, -12940033, -4137729, 10.0, 0.3, true),
      new Mesh.Material(-7706112, -10182, -2368, 10.0, 0.3, true),
      new Mesh.Material(-16094678, -13180806, -4128808, 10.0, 0.3, true),
      new Mesh.Material(-9827702, -3645185, -995073, 10.0, 0.3, true)
   };
   private static final Map<String, Mesh> CACHE = new HashMap<>();

   private FxModels() {
   }

   static synchronized Mesh get(String var0, Supplier<Mesh> var1) {
      return CACHE.computeIfAbsent(var0, var1x -> (Mesh)var1.get());
   }

   public static Mesh stormCloud() {
      return get(
         "storm",
         () -> {
            Mesh var0 = new Mesh();
            double[][] var1 = new double[][]{
               {0.0, 0.0, 0.0, 3.2},
               {3.4, 0.6, 0.8, 2.6},
               {-3.3, 0.5, -0.4, 2.7},
               {1.2, -1.6, 0.4, 2.4},
               {-1.4, -1.3, 1.6, 2.2},
               {0.6, 0.9, -2.4, 2.3},
               {-0.8, 0.8, 2.4, 2.1}
            };

            for (double[] var5 : var1) {
               CosmeticModels.sphere(var0, Mesh.v(var5[0], var5[1], var5[2]), var5[3], var5[3] * 0.72, var5[3], 8, 14, STORM);
            }

            return var0;
         }
      );
   }

   public static Mesh ash() {
      return get("ash", () -> {
         Mesh var0 = new Mesh();
         CosmeticModels.sphere(var0, Mesh.v(0.0, 0.0, 0.0), 1.0, 0.85, 1.0, 6, 10, STORM);
         CosmeticModels.sphere(var0, Mesh.v(0.55, -0.3, 0.2), 0.6, 0.55, 0.6, 5, 8, STORM);
         return var0;
      });
   }

   public static Mesh rocket() {
      return get(
         "rocket",
         () -> {
            Mesh var0 = new Mesh();
            double[][] var1 = new double[][]{{2.6, 0.0}, {0.0, 2.8}, {-1.0, 3.2}, {-6.0, 3.4}, {-14.0, 3.4}, {-20.0, 3.2}};
            var0.lathe(0.0, 0.0, flipProfile(var1), 28, 1.0, 1.0, ROCKET_WHITE);
            double[][] var2 = new double[][]{{-20.0, 3.2}, {-23.0, 2.9}, {-25.5, 2.2}, {-27.5, 1.3}, {-28.8, 0.45}, {-29.3, 0.0}};
            var0.lathe(0.0, 0.0, flipProfile(var2), 28, 1.0, 1.0, ROCKET_RED);
            double[][] var3 = new double[][]{{-8.6, 3.45}, {-8.6, 3.55}, {-10.6, 3.55}, {-10.6, 3.45}};
            var0.lathe(0.0, 0.0, flipProfile(var3), 28, 1.0, 1.0, ROCKET_RED);
            double[][] var4 = new double[][]{{2.6, 0.0}, {2.6, 1.7}, {4.6, 2.6}, {4.6, 2.2}, {2.9, 1.3}, {2.9, 0.0}};
            var0.lathe(0.0, 0.0, flipProfile(var4), 22, 1.0, 1.0, Mesh.CHROME_DARK);
            CosmeticModels.latheAxis(
               var0,
               Mesh.v(0.0, -15.5, -3.35),
               Mesh.v(0.0, 0.0, -1.0),
               Mesh.v(0.0, 1.0, 0.0),
               new double[][]{{0.0, 1.9}, {0.18, 1.85}, {0.3, 1.5}, {0.34, 0.0}},
               24,
               WINDOW
            );
            CosmeticModels.latheAxis(
               var0,
               Mesh.v(0.0, -15.5, -3.3),
               Mesh.v(0.0, 0.0, -1.0),
               Mesh.v(0.0, 1.0, 0.0),
               new double[][]{{-0.1, 2.25}, {0.12, 2.25}, {0.2, 1.95}, {0.0, 1.9}},
               24,
               Mesh.CHROME_DARK
            );

            for (int var5 = 0; var5 < 3; var5++) {
               double var6 = (Math.PI * 2) * var5 / 3.0 + (Math.PI / 2);
               double[] var8 = Mesh.v(Math.cos(var6), 0.0, Math.sin(var6));
               double[] var9 = Mesh.v(-Math.sin(var6), 0.0, Math.cos(var6));
               double[][] var10 = new double[][]{{0.0, 0.0}, {5.2, 2.4}, {5.6, 0.0}, {3.4, -5.0}, {0.0, -7.5}};
               double[][] var11 = new double[var10.length][];

               for (int var12 = 0; var12 < var10.length; var12++) {
                  var11[var12] = var10[var12];
               }

               double[] var13 = Mesh.v(Math.cos(var6) * 3.2, -2.2, Math.sin(var6) * 3.2);
               CosmeticModels.pillow(var0, var13, var8, Mesh.v(0.0, -1.0, 0.0), centered(var11), 0.38, ROCKET_RED);
            }

            return var0;
         }
      );
   }

   private static double[][] flipProfile(double[][] var0) {
      return var0;
   }

   private static double[][] centered(double[][] var0) {
      double var1 = 0.0;
      double var3 = 0.0;

      for (double[] var8 : var0) {
         var1 += var8[0];
         var3 += var8[1];
      }

      var1 /= var0.length;
      var3 /= var0.length;
      double[][] var11 = new double[var0.length][];

      for (int var12 = 0; var12 < var0.length; var12++) {
         var11[var12] = new double[]{var0[var12][0] - var1, var0[var12][1] - var3};
      }

      return var11;
   }

   public static Mesh blackHole() {
      return get("hole", () -> {
         Mesh var0 = new Mesh();
         CosmeticModels.sphere(var0, Mesh.v(0.0, 0.0, 0.0), 4.0, 4.0, 4.0, 14, 24, ABYSS);
         byte var1 = 64;

         for (int var2 = 0; var2 < 5; var2++) {
            double var3 = 4.4 + var2 * 1.5;
            double var5 = var3 + 1.5;
            int var7 = var2 == 0 ? -251662081 : (var2 == 1 ? -1059028737 : (var2 == 2 ? -1867497217 : (var2 == 3 ? 1627355696 : 822038544)));
            int var8 = var2 == 4 ? 16732176 : (var2 == 3 ? 822038544 : (var2 == 2 ? 1627355696 : (var2 == 1 ? -1867497217 : -1059028737)));

            for (int var9 = 0; var9 < var1; var9++) {
               double var10 = (Math.PI * 2) * var9 / var1;
               double var12 = (Math.PI * 2) * (var9 + 1) / var1;
               double[] var14 = Mesh.v(Math.cos(var10) * var3, 0.0, Math.sin(var10) * var3);
               double[] var15 = Mesh.v(Math.cos(var12) * var3, 0.0, Math.sin(var12) * var3);
               double[] var16 = Mesh.v(Math.cos(var10) * var5, 0.0, Math.sin(var10) * var5);
               double[] var17 = Mesh.v(Math.cos(var12) * var5, 0.0, Math.sin(var12) * var5);
               var0.halo(var14, var15, var17, var7, var7, var8);
               var0.halo(var14, var17, var16, var7, var8, var8);
            }
         }

         CosmeticModels.glowBall(var0, Mesh.v(0.0, 0.0, 0.0), 6.0, 1621115135);
         return var0;
      });
   }

   public static Mesh iceBlock() {
      return get(
         "ice",
         () -> {
            Mesh var0 = new Mesh();
            double var1 = 9.5;
            double var3 = -34.0;
            double[][] var5 = new double[][]{
               Mesh.v(-var1, 0.0, -var1),
               Mesh.v(var1, 0.0, -var1),
               Mesh.v(var1, 0.0, var1),
               Mesh.v(-var1, 0.0, var1),
               Mesh.v(-var1, var3, -var1),
               Mesh.v(var1, var3, -var1),
               Mesh.v(var1, var3, var1),
               Mesh.v(-var1, var3, var1)
            };
            int[][] var6 = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

            for (int[] var10 : var6) {
               CosmeticModels.tube(
                  var0,
                  new double[][]{var5[var10[0]], var5[var10[1]]},
                  new double[]{0.55, 0.55},
                  8,
                  Math.abs(var5[var10[0]][1] - var5[var10[1]][1]) > 1.0 ? Mesh.v(1.0, 0.0, 0.0) : Mesh.v(0.0, -1.0, 0.0),
                  ICE
               );
            }

            int[][] var13 = new int[][]{{0, 1, 5, 4}, {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}, {4, 5, 6, 7}};

            for (int[] var11 : var13) {
               var0.halo(var5[var11[0]], var5[var11[1]], var5[var11[2]], 679004415, 679004415, 1219029247);
               var0.halo(var5[var11[0]], var5[var11[2]], var5[var11[3]], 679004415, 1219029247, 1219029247);
            }

            for (int var15 = 0; var15 < 6; var15++) {
               double var17 = -var1 + 2.5 + var15 * 2.6;
               double var19 = -4.0 - var15 * 4.5;
               var0.halo(
                  Mesh.v(var17, var19, -var1 - 0.05),
                  Mesh.v(var17 + 3.2, var19 - 6.0, -var1 - 0.05),
                  Mesh.v(var17 + 2.2, var19 - 6.0, -var1 - 0.05),
                  1358954495,
                  16777215,
                  822083583
               );
            }

            return var0;
         }
      );
   }

   public static Mesh shard() {
      return get("shard", () -> {
         Mesh var0 = new Mesh();
         double[][] var1 = new double[][]{{0.0, -1.0}, {0.35, -0.2}, {0.25, 0.6}, {-0.1, 1.0}, {-0.4, 0.1}};
         CosmeticModels.pillow(var0, Mesh.v(0.0, 0.0, 0.0), Mesh.v(1.0, 0.0, 0.0), Mesh.v(0.0, -1.0, 0.0), var1, 0.22, ICE);
         return var0;
      });
   }

   public static Mesh balloon(int var0) {
      return get(
         "balloon" + var0,
         () -> {
            Mesh var1 = new Mesh();
            double[][] var2 = new double[][]{
               {0.0, 0.0}, {-0.3, 0.6}, {-1.2, 2.4}, {-3.0, 4.1}, {-5.4, 4.9}, {-7.8, 4.7}, {-9.8, 3.8}, {-11.2, 2.4}, {-11.9, 1.0}, {-12.0, 0.0}
            };
            var1.lathe(0.0, 0.0, var2, 26, 1.0, 1.0, BALLOON[var0 % BALLOON.length]);
            var1.lathe(0.0, 0.0, new double[][]{{0.9, 0.0}, {0.8, 0.45}, {0.2, 0.55}, {-0.2, 0.3}, {-0.3, 0.0}}, 12, 1.0, 1.0, BALLOON[var0 % BALLOON.length]);
            CosmeticModels.flare(var1, Mesh.v(-1.8, -8.4, -3.6), 1.3, -1862270977);
            return var1;
         }
      );
   }

   public static Mesh confetti(int var0) {
      return get(
         "confetti" + var0,
         () -> {
            Mesh var1 = new Mesh();
            CosmeticModels.pillow(
               var1,
               Mesh.v(0.0, 0.0, 0.0),
               Mesh.v(1.0, 0.0, 0.0),
               Mesh.v(0.0, -1.0, 0.0),
               CosmeticModels.roundedRect(1.6, 0.9, 0.2, 3),
               0.08,
               CONFETTI[var0 % CONFETTI.length]
            );
            return var1;
         }
      );
   }

   public static Mesh tombstone() {
      return get(
         "tomb",
         () -> {
            Mesh var0 = new Mesh();
            double[][] var1 = new double[22][];

            for (int var2 = 0; var2 < 12; var2++) {
               double var3 = Math.PI * var2 / 11.0;
               var1[var2] = new double[]{Math.cos(var3) * 6.0, -4.0 - Math.sin(var3) * 6.0};
            }

            var1[12] = new double[]{-6.0, 9.0};
            var1[13] = new double[]{-3.0, 9.6};
            var1[14] = new double[]{0.0, 9.8};
            var1[15] = new double[]{3.0, 9.6};
            var1[16] = new double[]{6.0, 9.0};
            var1[17] = new double[]{6.1, 6.0};
            var1[18] = new double[]{6.1, 3.0};
            var1[19] = new double[]{6.1, 0.0};
            var1[20] = new double[]{6.05, -2.0};
            var1[21] = new double[]{6.0, -3.5};
            double[][] var5 = new double[22][];

            for (int var6 = 0; var6 < 22; var6++) {
               var5[(var6 + 11) % 22] = var1[var6];
            }

            CosmeticModels.pillow(var0, Mesh.v(0.0, -10.0, 0.0), Mesh.v(1.0, 0.0, 0.0), Mesh.v(0.0, 1.0, 0.0), var5, 1.6, STONE);
            CosmeticModels.pillow(
               var0, Mesh.v(0.0, -15.0, -1.7), Mesh.v(1.0, 0.0, 0.0), Mesh.v(0.0, 1.0, 0.0), CosmeticModels.roundedRect(1.4, 8.0, 0.3, 3), 0.35, STONE
            );
            CosmeticModels.pillow(
               var0, Mesh.v(0.0, -16.5, -1.7), Mesh.v(1.0, 0.0, 0.0), Mesh.v(0.0, 1.0, 0.0), CosmeticModels.roundedRect(5.4, 1.4, 0.3, 3), 0.35, STONE
            );
            return var0;
         }
      );
   }

   public static Mesh mound() {
      return get("mound", () -> {
         Mesh var0 = new Mesh();
         CosmeticModels.sphere(var0, Mesh.v(0.0, 0.5, 0.0), 7.5, 2.6, 13.0, 8, 20, DIRT);
         return var0;
      });
   }

   public static Mesh ghost() {
      return get("ghost", () -> {
         Mesh var0 = new Mesh();
         double[][] var1 = new double[][]{{-20.0, 0.0}, {-19.6, 2.4}, {-18.4, 4.4}, {-16.4, 5.6}, {-13.0, 6.0}, {-8.0, 6.0}, {-3.0, 6.3}, {0.0, 6.6}};
         var0.lathe(0.0, 0.0, var1, 26, 1.0, 0.85, GHOST);
         Mesh.Material var2 = new Mesh.Material(-16777216, -16119280, -12566448, 20.0, 0.5, false);
         CosmeticModels.sphere(var0, Mesh.v(-2.2, -14.5, -5.0), 1.0, 1.5, 0.6, 6, 10, var2);
         CosmeticModels.sphere(var0, Mesh.v(2.2, -14.5, -5.0), 1.0, 1.5, 0.6, 6, 10, var2);
         CosmeticModels.glowBall(var0, Mesh.v(0.0, -10.0, 0.0), 9.0, 1086908671);
         return var0;
      });
   }

   public static Mesh anvil() {
      return get(
         "anvil",
         () -> {
            Mesh var0 = new Mesh();
            box(var0, -6.0, -2.5, -5.0, 6.0, 0.0, 5.0, IRON);
            box(var0, -3.5, -6.5, -3.0, 3.5, -2.5, 3.0, IRON);
            box(var0, -10.0, -10.5, -4.2, 10.0, -6.5, 4.2, IRON);
            CosmeticModels.latheAxis(
               var0,
               Mesh.v(-10.0, -8.5, 0.0),
               Mesh.v(-1.0, 0.0, 0.0),
               Mesh.v(0.0, 1.0, 0.0),
               new double[][]{{0.0, 2.0}, {2.5, 1.6}, {4.5, 0.9}, {6.0, 0.0}},
               14,
               IRON
            );
            return var0;
         }
      );
   }

   static void box(Mesh var0, double var1, double var3, double var5, double var7, double var9, double var11, Mesh.Material var13) {
      double[][] var14 = new double[][]{
         Mesh.v(var1, var3, var5),
         Mesh.v(var7, var3, var5),
         Mesh.v(var7, var9, var5),
         Mesh.v(var1, var9, var5),
         Mesh.v(var1, var3, var11),
         Mesh.v(var7, var3, var11),
         Mesh.v(var7, var9, var11),
         Mesh.v(var1, var9, var11)
      };
      int[][] var15 = new int[][]{{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {4, 5, 1, 0}, {3, 2, 6, 7}};

      for (int[] var19 : var15) {
         var0.flat(var14[var19[0]], var14[var19[1]], var14[var19[2]], var13);
         var0.flat(var14[var19[0]], var14[var19[2]], var14[var19[3]], var13);
      }
   }
}
