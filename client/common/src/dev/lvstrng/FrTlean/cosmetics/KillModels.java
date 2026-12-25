package dev.lvstrng.FrTlean.cosmetics;

public final class KillModels {
   public static final Mesh.Material ENAMEL = new Mesh.Material(-7695716, -1643794, -1, 22.0, 0.6, false);
   public static final Mesh.Material CHROME = new Mesh.Material(-14276048, -5656134, -1, 46.0, 1.0, false);
   public static final Mesh.Material PANEL = new Mesh.Material(-11643812, -5327684, -1117708, 10.0, 0.3, false);
   public static final Mesh.Material DRUM = new Mesh.Material(-15855340, -13749189, -8484974, 14.0, 0.5, false);
   public static final Mesh.Material RUBBER = new Mesh.Material(-16119028, -14539736, -11184034, 6.0, 0.15, false);
   public static final Mesh.Material DISPLAY = new Mesh.Material(-16102886, -13703062, -3604520, 6.0, 0.2, true);
   public static final Mesh.Material BUBBLE = new Mesh.Material(-7421724, -1903361, -1, 34.0, 1.0, false);
   public static final Mesh.Material CLOUD = new Mesh.Material(-4932926, -854793, -1, 4.0, 0.1, false);
   public static final Mesh.Material TOON_STAR = new Mesh.Material(-4163072, -11730, -1072, 18.0, 0.7, true);
   public static final double[] HINGE = new double[]{-5.45, -7.4, -6.75};
   public static final double[] DOOR_CENTER = new double[]{0.0, -7.4, -6.75};
   private static Mesh body;
   private static Mesh door;
   private static Mesh bubble;
   private static Mesh cloud;
   private static Mesh star;
   private static Mesh ring;
   private static Mesh drum;

   private KillModels() {
   }

   public static synchronized Mesh body() {
      return body != null ? body : (body = buildBody());
   }

   public static synchronized Mesh door() {
      return door != null ? door : (door = buildDoor());
   }

   public static synchronized Mesh bubble() {
      if (bubble == null) {
         bubble = new Mesh();
         CosmeticModels.sphere(bubble, Mesh.v(0.0, 0.0, 0.0), 1.0, 1.0, 1.0, 8, 12, BUBBLE);
         CosmeticModels.flare(bubble, Mesh.v(-0.35, -0.35, -0.75), 0.45, -1593835521);
      }

      return bubble;
   }

   public static synchronized Mesh cloud() {
      if (cloud == null) {
         cloud = new Mesh();
         CosmeticModels.sphere(cloud, Mesh.v(0.0, 0.0, 0.0), 1.0, 0.9, 1.0, 8, 12, CLOUD);
         CosmeticModels.sphere(cloud, Mesh.v(0.7, -0.35, 0.2), 0.65, 0.6, 0.65, 6, 10, CLOUD);
         CosmeticModels.sphere(cloud, Mesh.v(-0.65, -0.25, -0.3), 0.6, 0.55, 0.6, 6, 10, CLOUD);
         CosmeticModels.sphere(cloud, Mesh.v(0.1, -0.7, -0.5), 0.55, 0.5, 0.55, 6, 10, CLOUD);
      }

      return cloud;
   }

   public static synchronized Mesh star() {
      if (star == null) {
         star = new Mesh();
         CosmeticModels.pillow(
            star, Mesh.v(0.0, 0.0, 0.0), Mesh.v(1.0, 0.0, 0.0), Mesh.v(0.0, -1.0, 0.0), CosmeticModels.starOutline(1.0, 0.48, 5, Math.PI / 2), 0.38, TOON_STAR
         );
      }

      return star;
   }

   public static synchronized Mesh ring() {
      if (ring == null) {
         ring = new Mesh();
         byte var0 = 48;

         for (int var1 = 0; var1 < var0; var1++) {
            double var2 = (Math.PI * 2) * var1 / var0;
            double var4 = (Math.PI * 2) * (var1 + 1) / var0;
            double[] var6 = Mesh.v(Math.cos(var2), 0.0, Math.sin(var2));
            double[] var7 = Mesh.v(Math.cos(var4), 0.0, Math.sin(var4));
            double[] var8 = Mesh.v(Math.cos(var2) * 0.86, 0.0, Math.sin(var2) * 0.86);
            double[] var9 = Mesh.v(Math.cos(var4) * 0.86, 0.0, Math.sin(var4) * 0.86);
            double[] var10 = Mesh.v(Math.cos(var2) * 0.7, 0.0, Math.sin(var2) * 0.7);
            double[] var11 = Mesh.v(Math.cos(var4) * 0.7, 0.0, Math.sin(var4) * 0.7);
            int var12 = -1061164801;
            int var13 = 12577023;
            ring.halo(var6, var7, var9, var13, var13, var12);
            ring.halo(var6, var9, var8, var13, var12, var12);
            ring.halo(var8, var9, var11, var12, var12, var13);
            ring.halo(var8, var11, var10, var12, var13, var13);
         }
      }

      return ring;
   }

   private static Mesh buildBody() {
      Mesh var0 = new Mesh();
      byte var1 = 26;
      byte var2 = 52;
      double var3 = 0.16;
      double var5 = 0.0;
      double var7 = -8.5;
      double var9 = 0.0;
      double var11 = 7.0;
      double var13 = 8.5;
      double var15 = 6.6;
      double[][][] var17 = new double[var1 + 1][var2][];

      for (int var18 = 0; var18 <= var1; var18++) {
         double var19 = (-Math.PI / 2) + Math.PI * var18 / var1;

         for (int var21 = 0; var21 < var2; var21++) {
            double var22 = (Math.PI * 2) * var21 / var2 + Math.PI / var2;
            double var24 = Math.cos(var19);
            double var26 = Math.sin(var19);
            double var28 = Math.signum(var24 * Math.cos(var22)) * Math.pow(Math.abs(var24 * Math.cos(var22)), var3) * var11;
            double var30 = Math.signum(var26) * Math.pow(Math.abs(var26), var3) * var13;
            double var32 = Math.signum(var24 * Math.sin(var22)) * Math.pow(Math.abs(var24 * Math.sin(var22)), var3) * var15;
            var17[var18][var21] = Mesh.v(var5 + var28, var7 + var30, var9 + var32);
         }
      }

      var0.grid(var17, true, ENAMEL);
      double var34 = -6.62;
      quad(
         var0, Mesh.v(-6.3, -16.4, var34 - 0.02), Mesh.v(6.3, -16.4, var34 - 0.02), Mesh.v(6.3, -14.0, var34 - 0.02), Mesh.v(-6.3, -14.0, var34 - 0.02), PANEL
      );
      quad(
         var0,
         Mesh.v(-0.6, -15.75, var34 - 0.06),
         Mesh.v(2.4, -15.75, var34 - 0.06),
         Mesh.v(2.4, -14.65, var34 - 0.06),
         Mesh.v(-0.6, -14.65, var34 - 0.06),
         DISPLAY
      );
      CosmeticModels.flare(var0, Mesh.v(0.9, -15.2, var34 - 0.2), 1.1, 1346436992);
      double[][] var20 = new double[][]{{0.0, 1.15}, {-0.25, 1.15}, {-0.55, 1.05}, {-0.75, 0.85}, {-0.8, 0.0}};
      CosmeticModels.latheAxis(var0, Mesh.v(4.3, -15.2, var34), Mesh.v(0.0, 0.0, 1.0), Mesh.v(0.0, 1.0, 0.0), var20, 24, CHROME);

      for (int var35 = 0; var35 < 3; var35++) {
         double var37 = -5.2 + var35 * 1.45;
         CosmeticModels.pillow(
            var0,
            Mesh.v(var37, -15.2, var34 - 0.12),
            Mesh.v(1.0, 0.0, 0.0),
            Mesh.v(0.0, -1.0, 0.0),
            CosmeticModels.roundedRect(1.0, 0.75, 0.25, 4),
            0.18,
            var35 == 0 ? CHROME : PANEL
         );
      }

      byte var36 = 56;
      double[][] var38 = new double[var36 + 1][];
      double[] var23 = new double[var36 + 1];

      for (int var39 = 0; var39 <= var36; var39++) {
         double var25 = (Math.PI * 2) * var39 / var36;
         var38[var39] = Mesh.v(DOOR_CENTER[0] + Math.cos(var25) * 4.15, DOOR_CENTER[1] + Math.sin(var25) * 4.15, var34 - 0.05);
         var23[var39] = 0.32;
      }

      CosmeticModels.tube(var0, var38, var23, 8, Mesh.v(0.0, 0.0, -1.0), CHROME);

      for (byte var40 = -1; var40 <= 1; var40 += 2) {
         for (byte var41 = -1; var41 <= 1; var41 += 2) {
            double[][] var42 = new double[][]{{0.0, 0.0}, {0.0, 0.9}, {0.6, 0.95}, {0.9, 0.7}, {0.9, 0.0}};
            CosmeticModels.latheAxis(var0, Mesh.v(var40 * 5.6, -0.6, var41 * 5.0), Mesh.v(0.0, 1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), var42, 14, RUBBER);
         }
      }

      return var0;
   }

   public static synchronized Mesh drum() {
      return drum != null ? drum : (drum = buildDrum());
   }

   private static Mesh buildDrum() {
      Mesh var0 = new Mesh();
      double[][] var1 = new double[][]{{0.0, 4.0}, {-0.02, 3.2}, {-0.05, 1.6}, {-0.06, 0.0}};
      CosmeticModels.latheAxis(var0, Mesh.v(0.0, 0.0, 0.0), Mesh.v(0.0, 0.0, -1.0), Mesh.v(0.0, 1.0, 0.0), var1, 40, DRUM);

      for (int var2 = 1; var2 <= 3; var2++) {
         int var3 = var2 * 7;

         for (int var4 = 0; var4 < var3; var4++) {
            double var5 = (Math.PI * 2) * var4 / var3 + var2 * 0.3;
            double var7 = var2 * 1.05;
            CosmeticModels.sphere(var0, Mesh.v(Math.cos(var5) * var7, Math.sin(var5) * var7, -0.1), 0.13, 0.13, 0.05, 3, 6, RUBBER);
         }
      }

      for (int var9 = 0; var9 < 3; var9++) {
         double var10 = (Math.PI * 2) * var9 / 3.0;
         CosmeticModels.sphere(var0, Mesh.v(Math.cos(var10) * 3.0, Math.sin(var10) * 3.0, -0.28), 0.5, 0.5, 0.32, 6, 10, CHROME);
      }

      return var0;
   }

   private static Mesh buildDoor() {
      Mesh var0 = new Mesh();
      double var1 = DOOR_CENTER[0] - HINGE[0];
      byte var3 = 56;
      byte var4 = 14;
      double var5 = 4.55;
      double var7 = 0.78;
      double[][][] var9 = new double[var4 + 1][var3][];

      for (int var10 = 0; var10 <= var4; var10++) {
         double var11 = (Math.PI * 2) * var10 / var4;

         for (int var13 = 0; var13 < var3; var13++) {
            double var14 = (Math.PI * 2) * var13 / var3;
            double var16 = var5 + Math.cos(var11) * var7;
            var9[var10][var13] = Mesh.v(var1 + Math.cos(var14) * var16, Math.sin(var14) * var16, Math.sin(var11) * var7 * 0.75 - 0.25);
         }
      }

      var0.grid(var9, true, CHROME);
      double[][][] var25 = new double[9][var3][];

      for (int var26 = 0; var26 <= 8; var26++) {
         double var12 = (Math.PI * 2) * var26 / 8.0;

         for (int var29 = 0; var29 < var3; var29++) {
            double var15 = (Math.PI * 2) * var29 / var3;
            double var17 = var5 - 0.85 + Math.cos(var12) * 0.22;
            var25[var26][var29] = Mesh.v(var1 + Math.cos(var15) * var17, Math.sin(var15) * var17, Math.sin(var12) * 0.22 + 0.05);
         }
      }

      var0.grid(var25, true, RUBBER);
      CosmeticModels.pillow(
         var0,
         Mesh.v(var1 + var5 + 0.55, 0.0, -0.75),
         Mesh.v(0.0, -1.0, 0.0),
         Mesh.v(0.0, 0.0, 1.0),
         CosmeticModels.roundedRect(2.2, 0.8, 0.35, 4),
         0.35,
         CHROME
      );
      byte var27 = 40;
      double var28 = var5 - 0.9;

      for (int var30 = 0; var30 < var27; var30++) {
         double var32 = (Math.PI * 2) * var30 / var27;
         double var34 = (Math.PI * 2) * (var30 + 1) / var27;
         var0.halo(
            Mesh.v(var1, 0.0, -0.35),
            Mesh.v(var1 + Math.cos(var32) * var28, Math.sin(var32) * var28, 0.1),
            Mesh.v(var1 + Math.cos(var34) * var28, Math.sin(var34) * var28, 0.1),
            542809288,
            944409792,
            944409792
         );
      }

      for (int var31 = 0; var31 < 12; var31++) {
         double var33 = Math.PI * (1.05 + 0.04 * var31);
         double var35 = Math.PI * (1.05 + 0.04 * (var31 + 1));
         double var19 = var28 * 0.72;
         double var21 = var28 * 0.86;
         int var23 = 1627389951;
         int var24 = 16777215;
         var0.halo(
            Mesh.v(var1 + Math.cos(var33) * var19, Math.sin(var33) * var19, -0.38),
            Mesh.v(var1 + Math.cos(var35) * var19, Math.sin(var35) * var19, -0.38),
            Mesh.v(var1 + Math.cos(var35) * var21, Math.sin(var35) * var21, -0.38),
            var24,
            var24,
            var23
         );
         var0.halo(
            Mesh.v(var1 + Math.cos(var33) * var19, Math.sin(var33) * var19, -0.38),
            Mesh.v(var1 + Math.cos(var35) * var21, Math.sin(var35) * var21, -0.38),
            Mesh.v(var1 + Math.cos(var33) * var21, Math.sin(var33) * var21, -0.38),
            var24,
            var23,
            var23
         );
      }

      CosmeticModels.pillow(
         var0, Mesh.v(0.3, 0.0, -0.1), Mesh.v(0.0, -1.0, 0.0), Mesh.v(0.0, 0.0, 1.0), CosmeticModels.roundedRect(2.6, 1.2, 0.4, 4), 0.45, CHROME
      );
      return var0;
   }

   private static void quad(Mesh var0, double[] var1, double[] var2, double[] var3, double[] var4, Mesh.Material var5) {
      var0.flat(var1, var2, var3, var5);
      var0.flat(var1, var3, var4, var5);
   }
}
