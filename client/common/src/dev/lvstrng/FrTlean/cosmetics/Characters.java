package dev.lvstrng.FrTlean.cosmetics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Characters {
   static final Mesh.Material SKIN = new Mesh.Material(-3896720, -9016, -2836, 8.0, 0.15, false);
   static final Mesh.Material BLUSH = new Mesh.Material(-2065782, -22348, -12072, 6.0, 0.1, false);
   static final Mesh.Material WHITE = new Mesh.Material(-4669240, -723208, -1, 20.0, 0.5, false);
   static final Mesh.Material PUPIL = new Mesh.Material(-16777216, -15724520, -13619136, 20.0, 0.3, false);
   static final Mesh.Material BLACK_CLOTH = new Mesh.Material(-16250870, -14935006, -11908522, 14.0, 0.35, false);
   static final Mesh.Material BOOT = new Mesh.Material(-16448249, -15395558, -9803144, 34.0, 0.8, false);
   static final Mesh.Material TEAL_HAIR = new Mesh.Material(-15835558, -13385804, -5704468, 24.0, 0.7, false);
   static final Mesh.Material TEAL = new Mesh.Material(-16101304, -14699354, -6623002, 20.0, 0.6, false);
   static final Mesh.Material GREY_TOP = new Mesh.Material(-11906472, -6642518, -1643281, 12.0, 0.35, false);
   static final Mesh.Material TEAL_EYE = new Mesh.Material(-16368070, -14501716, -4915210, 30.0, 0.8, true);
   static final Mesh.Material RED_HAIR = new Mesh.Material(-9827810, -2083238, -20288, 24.0, 0.7, false);
   static final Mesh.Material BLUE_GREY = new Mesh.Material(-14799300, -12164486, -5717290, 14.0, 0.4, false);
   static final Mesh.Material PINK = new Mesh.Material(-8774080, -1552246, -15142, 16.0, 0.5, false);
   static final Mesh.Material RED_EYE = new Mesh.Material(-11927536, -3137472, -24400, 30.0, 0.8, true);
   static final Mesh.Material ALIEN_SKIN = new Mesh.Material(-10852800, -4931444, -1116968, 9.0, 0.25, false);
   static final Mesh.Material ALIEN_DARK = new Mesh.Material(-12958680, -8615334, -4010336, 12.0, 0.3, false);
   static final Mesh.Material ALIEN_EYE = new Mesh.Material(-16777216, -16250874, -11908560, 44.0, 0.95, false);
   static final Mesh.Material ALIEN_IRIS = new Mesh.Material(-12965882, -5207512, -6504, 30.0, 0.8, false);
   static final Mesh.Material ALIEN_LIP = new Mesh.Material(-12967904, -8762814, -4683136, 8.0, 0.2, false);
   static final Mesh.Material DUCK_WHITE = new Mesh.Material(-7565160, -986378, -1, 10.0, 0.3, false);
   static final Mesh.Material DUCK_WING = new Mesh.Material(-8354676, -1775636, -1, 10.0, 0.3, false);
   static final Mesh.Material DUCK_ORANGE = new Mesh.Material(-8767488, -745440, -9056, 18.0, 0.5, false);
   static final Mesh.Material DUCK_EYE_WHITE = new Mesh.Material(-5195584, -460036, -1, 24.0, 0.6, false);
   static final Mesh.Material DUCK_IRIS = new Mesh.Material(-16115664, -14001496, -6634241, 30.0, 0.8, false);
   private static final Characters.Rig[] RIGS = new Characters.Rig[Characters.Who.values().length];

   private Characters() {
   }

   static synchronized Characters.Rig rig(Characters.Who var0) {
      Characters.Rig var1 = RIGS[var0.ordinal()];
      if (var1 == null) {
         var1 = RIGS[var0.ordinal()] = switch (var0) {
            case ALIEN -> buildAlien();
            case DUCK -> buildDuck();
            default -> build(var0);
         };
      }

      return var1;
   }

   private static Characters.Rig buildAlien() {
      Characters.Rig var0 = new Characters.Rig();
      var0.head = alienHead();
      var0.torso = alienTorso();
      var0.armL = alienArm(1);
      var0.armR = alienArm(-1);
      var0.legL = alienLeg();
      var0.legR = alienLeg();
      return var0;
   }

   private static Mesh alienHead() {
      Mesh var0 = new Mesh();
      superEllipsoid(var0, Mesh.v(0.0, -7.4, 0.3), 4.8, 7.2, 4.9, 0.85, ALIEN_SKIN, (var0x, var2x, var4) -> {
         if (var2x <= -7.4) {
            return 1.0 + (var2x + 7.4) / 7.2 * -0.06;
         } else {
            double var6 = Math.min(1.0, (var2x + 7.4) / 7.2);
            return Math.max(0.02, 1.0 - Math.pow(var6, 0.85) * 0.98);
         }
      });

      for (byte var1 = -1; var1 <= 1; var1 += 2) {
         CosmeticModels.tube(
            var0,
            new double[][]{Mesh.v(var1 * 4.2, -6.0, -0.4), Mesh.v(var1 * 2.7, -3.4, -2.2), Mesh.v(var1 * 1.0, -1.1, -2.1), Mesh.v(0.0, -0.15, -1.1)},
            new double[]{0.32, 0.3, 0.2, 0.03},
            6,
            Mesh.v(0.0, 0.0, -1.0),
            ALIEN_SKIN
         );
         CosmeticModels.tube(
            var0,
            new double[][]{Mesh.v(var1 * 4.25, -6.6, -1.5), Mesh.v(var1 * 3.2, -5.0, -3.3), Mesh.v(var1 * 1.8, -4.0, -3.6)},
            new double[]{0.3, 0.26, 0.05},
            6,
            Mesh.v(0.0, 0.0, -1.0),
            ALIEN_SKIN
         );
         CosmeticModels.tube(
            var0,
            new double[][]{Mesh.v(var1 * 0.6, -8.4, -4.3), Mesh.v(var1 * 2.3, -8.9, -4.2), Mesh.v(var1 * 3.9, -8.4, -3.3)},
            new double[]{0.15, 0.3, 0.05},
            6,
            Mesh.v(0.0, 0.0, -1.0),
            ALIEN_SKIN
         );
      }

      for (byte var2 = -1; var2 <= 1; var2 += 2) {
         CosmeticModels.tube(
            var0,
            new double[][]{Mesh.v(var2 * 0.7, -6.6, -4.45), Mesh.v(var2 * 2.1, -7.2, -4.45), Mesh.v(var2 * 3.7, -7.9, -3.5)},
            new double[]{0.25, 1.35, 0.2},
            12,
            Mesh.v(0.0, 0.0, -1.0),
            ALIEN_EYE
         );
         CosmeticModels.sphere(var0, Mesh.v(var2 * 2.05, -7.2, -5.62), 0.78, 0.78, 0.2, 8, 12, ALIEN_IRIS);
         CosmeticModels.sphere(var0, Mesh.v(var2 * 2.05, -7.2, -5.78), 0.36, 0.36, 0.1, 6, 10, PUPIL);
         CosmeticModels.flare(var0, Mesh.v(var2 * 2.05 - 0.4, -7.6, -5.95), 0.32, -520093697);
      }

      CosmeticModels.sphere(var0, Mesh.v(-0.3, -4.0, -4.2), 0.1, 0.22, 0.08, 4, 6, ALIEN_DARK);
      CosmeticModels.sphere(var0, Mesh.v(0.3, -4.0, -4.2), 0.1, 0.22, 0.08, 4, 6, ALIEN_DARK);
      CosmeticModels.tube(
         var0,
         new double[][]{Mesh.v(-1.0, -2.75, -3.2), Mesh.v(-0.4, -2.5, -3.45), Mesh.v(0.4, -2.5, -3.45), Mesh.v(1.0, -2.75, -3.2)},
         new double[]{0.06, 0.09, 0.09, 0.06},
         5,
         Mesh.v(0.0, 0.0, -1.0),
         ALIEN_LIP
      );
      CosmeticModels.latheAxis(
         var0, Mesh.v(0.0, 1.4, 0.5), Mesh.v(0.0, -1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), new double[][]{{0.0, 0.85}, {2.8, 0.7}, {3.6, 0.0}}, 12, ALIEN_SKIN
      );
      return var0;
   }

   private static Mesh alienTorso() {
      Mesh var0 = new Mesh();
      double[][] var1 = new double[][]{{0.2, 2.0}, {1.0, 3.0}, {2.4, 3.1}, {4.6, 2.7}, {7.0, 2.2}, {9.4, 2.4}, {11.4, 2.7}, {12.2, 2.3}};
      CosmeticModels.latheAxis(var0, Mesh.v(0.0, 0.0, 0.0), Mesh.v(0.0, 1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), profile(var1), 24, ALIEN_SKIN, 1.0, 0.58);
      double[] var2 = new double[]{3.4, 4.4, 5.4, 6.3};
      double[] var3 = new double[]{2.95, 2.8, 2.62, 2.42};

      for (int var4 = 0; var4 < var2.length; var4++) {
         for (byte var5 = -1; var5 <= 1; var5 += 2) {
            byte var6 = 7;
            double[][] var7 = new double[var6][];
            double[] var8 = new double[var6];

            for (int var9 = 0; var9 < var6; var9++) {
               double var10 = (double)var9 / (var6 - 1);
               double var12 = Math.toRadians(250.0 + var10 * 55.0);
               double var14 = Math.cos(var12) * var3[var4] * -var5;
               double var16 = Math.sin(var12) * var3[var4] * 0.58;
               var7[var9] = Mesh.v(var14, var2[var4] + var10 * 0.5, var16 - 0.02);
               var8[var9] = 0.16 * Math.sin(Math.PI * Math.max(0.12, Math.min(0.88, var10)));
            }

            CosmeticModels.tube(var0, var7, var8, 5, Mesh.v(0.0, -1.0, 0.0), ALIEN_DARK);
         }
      }

      CosmeticModels.tube(
         var0,
         new double[][]{Mesh.v(0.0, 1.4, -1.78), Mesh.v(0.0, 3.6, -1.82), Mesh.v(0.0, 5.6, -1.6)},
         new double[]{0.07, 0.09, 0.03},
         5,
         Mesh.v(1.0, 0.0, 0.0),
         ALIEN_DARK
      );
      CosmeticModels.sphere(var0, Mesh.v(0.0, 8.4, -1.25), 0.2, 0.25, 0.08, 5, 8, ALIEN_DARK);
      return var0;
   }

   private static Mesh alienArm(int var0) {
      Mesh var1 = new Mesh();
      CosmeticModels.latheAxis(
         var1,
         Mesh.v(0.0, 0.2, 0.0),
         Mesh.v(0.0, 1.0, 0.0),
         Mesh.v(1.0, 0.0, 0.0),
         profile(new double[][]{{0.0, 0.95}, {0.8, 0.95}, {5.0, 0.65}, {5.6, 0.75}, {10.4, 0.5}, {11.0, 0.55}}),
         12,
         ALIEN_SKIN,
         1.0,
         1.0
      );
      CosmeticModels.sphere(var1, Mesh.v(0.0, 5.4, 0.0), 0.78, 0.8, 0.78, 6, 8, ALIEN_SKIN);
      CosmeticModels.sphere(var1, Mesh.v(0.0, 11.8, -0.05), 0.55, 1.0, 0.85, 6, 10, ALIEN_SKIN);

      for (int var2 = 0; var2 < 4; var2++) {
         double var3 = -0.7 + var2 * 0.46;
         CosmeticModels.tube(
            var1,
            new double[][]{Mesh.v(0.0, 12.6, var3), Mesh.v(0.0, 13.9, var3 * 1.15), Mesh.v(0.0, 15.0, var3 * 1.25)},
            new double[]{0.2, 0.16, 0.05},
            5,
            Mesh.v(1.0, 0.0, 0.0),
            ALIEN_SKIN
         );
      }

      CosmeticModels.tube(
         var1,
         new double[][]{Mesh.v(0.0, 11.6, -0.85), Mesh.v(-var0 * 0.1, 12.6, -1.4), Mesh.v(-var0 * 0.15, 13.3, -1.6)},
         new double[]{0.2, 0.15, 0.05},
         5,
         Mesh.v(1.0, 0.0, 0.0),
         ALIEN_SKIN
      );
      return var1;
   }

   private static Mesh alienLeg() {
      Mesh var0 = new Mesh();
      CosmeticModels.latheAxis(
         var0,
         Mesh.v(0.0, 0.0, 0.0),
         Mesh.v(0.0, 1.0, 0.0),
         Mesh.v(1.0, 0.0, 0.0),
         profile(new double[][]{{0.0, 1.25}, {5.5, 0.9}, {6.2, 0.95}, {10.8, 0.65}, {11.3, 0.7}}),
         12,
         ALIEN_SKIN,
         1.0,
         1.0
      );
      CosmeticModels.sphere(var0, Mesh.v(0.0, 6.0, -0.15), 0.95, 0.95, 0.95, 6, 8, ALIEN_SKIN);
      CosmeticModels.sphere(var0, Mesh.v(0.0, 11.55, -0.9), 0.95, 0.5, 1.9, 8, 12, ALIEN_SKIN);

      for (int var1 = 0; var1 < 5; var1++) {
         double var2 = -0.75 + var1 * 0.375;
         CosmeticModels.sphere(var0, Mesh.v(var2, 11.75, -2.75 + Math.abs(var1 - 1.5) * 0.12), 0.18, 0.18, 0.26, 4, 6, ALIEN_SKIN);
      }

      return var0;
   }

   private static Characters.Rig buildDuck() {
      Characters.Rig var0 = new Characters.Rig();
      var0.head = duckHead();
      var0.torso = duckBody();
      var0.armL = duckWing(1);
      var0.armR = duckWing(-1);
      var0.legL = duckLeg();
      var0.legR = duckLeg();
      return var0;
   }

   private static Mesh duckHead() {
      Mesh var0 = new Mesh();
      superEllipsoid(var0, Mesh.v(0.0, -5.6, 0.0), 4.4, 5.4, 4.3, 0.16, DUCK_WHITE, null);
      superEllipsoid(var0, Mesh.v(0.0, -3.9, -5.9), 3.2, 0.7, 2.4, 0.3, DUCK_ORANGE, null);
      superEllipsoid(var0, Mesh.v(0.0, -2.6, -5.4), 2.8, 0.55, 1.9, 0.3, DUCK_ORANGE, null);

      for (byte var1 = -1; var1 <= 1; var1 += 2) {
         CosmeticModels.sphere(var0, Mesh.v(var1 * 1.55, -7.3, -4.3), 1.25, 1.75, 0.5, 8, 12, DUCK_EYE_WHITE);
         CosmeticModels.sphere(var0, Mesh.v(var1 * 1.35, -7.05, -4.72), 0.7, 0.95, 0.2, 6, 10, DUCK_IRIS);
         CosmeticModels.sphere(var0, Mesh.v(var1 * 1.3, -7.0, -4.86), 0.38, 0.55, 0.12, 6, 8, PUPIL);
         CosmeticModels.flare(var0, Mesh.v(var1 * 1.3 - 0.25, -7.4, -5.0), 0.25, -520093697);
         CosmeticModels.sphere(var0, Mesh.v(var1 * 0.8, -4.45, -7.2), 0.22, 0.12, 0.22, 4, 6, PUPIL);
      }

      for (int var2 = -1; var2 <= 1; var2++) {
         CosmeticModels.tube(
            var0,
            new double[][]{Mesh.v(var2 * 0.5, -10.8, 0.4), Mesh.v(var2 * 0.9 + 0.3, -12.3, 0.1), Mesh.v(var2 * 1.2 - 0.2, -13.0, -0.5)},
            new double[]{0.5, 0.32, 0.04},
            6,
            Mesh.v(1.0, 0.0, 0.0),
            DUCK_WHITE
         );
      }

      CosmeticModels.latheAxis(
         var0, Mesh.v(0.0, 1.6, 0.3), Mesh.v(0.0, -1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), new double[][]{{0.0, 2.0}, {2.4, 1.8}, {3.0, 0.0}}, 14, DUCK_WHITE
      );
      return var0;
   }

   private static Mesh duckBody() {
      Mesh var0 = new Mesh();
      double[][] var1 = new double[][]{{0.0, 1.8}, {1.2, 3.2}, {3.4, 4.3}, {6.6, 5.4}, {9.6, 5.6}, {12.2, 4.6}, {13.8, 2.6}, {14.4, 0.0}};
      CosmeticModels.latheAxis(var0, Mesh.v(0.0, 0.0, 0.4), Mesh.v(0.0, 1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), profile(var1), 26, DUCK_WHITE, 1.0, 0.95);

      for (int var2 = -1; var2 <= 1; var2++) {
         CosmeticModels.tube(
            var0,
            new double[][]{Mesh.v(var2 * 1.2, 10.6, 5.0), Mesh.v(var2 * 1.6, 9.2, 6.9), Mesh.v(var2 * 1.9, 7.6, 7.6)},
            new double[]{1.1, 0.7, 0.05},
            7,
            Mesh.v(1.0, 0.0, 0.0),
            DUCK_WHITE
         );
      }

      return var0;
   }

   private static Mesh duckWing(int var0) {
      Mesh var1 = new Mesh();
      CosmeticModels.latheAxis(
         var1,
         Mesh.v(0.0, 0.3, 0.0),
         Mesh.v(0.0, 1.0, 0.0),
         Mesh.v(1.0, 0.0, 0.0),
         profile(new double[][]{{0.0, 1.4}, {1.0, 1.6}, {5.0, 1.3}, {8.5, 1.1}}),
         12,
         DUCK_WING,
         1.0,
         1.0
      );
      CosmeticModels.sphere(var1, Mesh.v(0.0, 9.0, -0.1), 1.2, 1.1, 1.0, 6, 10, DUCK_WING);

      for (int var2 = 0; var2 < 3; var2++) {
         double var3 = -0.7 + var2 * 0.7;
         CosmeticModels.tube(
            var1,
            new double[][]{Mesh.v(0.0, 9.6, var3), Mesh.v(var0 * 0.1, 11.0, var3 * 1.3), Mesh.v(var0 * 0.15, 12.0, var3 * 1.5)},
            new double[]{0.45, 0.32, 0.05},
            6,
            Mesh.v(1.0, 0.0, 0.0),
            DUCK_WING
         );
      }

      return var1;
   }

   private static Mesh duckLeg() {
      Mesh var0 = new Mesh();
      CosmeticModels.latheAxis(
         var0,
         Mesh.v(0.0, 0.0, 0.0),
         Mesh.v(0.0, 1.0, 0.0),
         Mesh.v(1.0, 0.0, 0.0),
         profile(new double[][]{{0.0, 0.75}, {11.2, 0.6}}),
         10,
         DUCK_ORANGE,
         1.0,
         1.0
      );
      double[] var1 = Mesh.v(0.0, 11.3, 0.6);
      double[][] var2 = new double[][]{Mesh.v(-2.5, 11.45, -3.6), Mesh.v(0.0, 11.45, -4.6), Mesh.v(2.5, 11.45, -3.6)};

      for (double[] var6 : var2) {
         CosmeticModels.tube(
            var0,
            new double[][]{var1, Mesh.add(Mesh.mul(Mesh.add(var1, var6), 0.5), Mesh.v(0.0, -0.2, 0.0)), var6},
            new double[]{0.7, 0.6, 0.4},
            6,
            Mesh.v(0.0, -1.0, 0.0),
            DUCK_ORANGE
         );
      }

      for (int var7 = 0; var7 < 2; var7++) {
         double[] var8 = Mesh.add(var1, Mesh.v(0.0, 0.05, 0.0));
         var0.flat(var8, var2[var7], var2[var7 + 1], DUCK_ORANGE);
         var0.flat(var8, var2[var7 + 1], var2[var7], DUCK_ORANGE);
      }

      return var0;
   }

   private static Characters.Rig build(Characters.Who var0) {
      boolean var1 = var0 == Characters.Who.MIKU;
      Mesh.Material var2 = var1 ? TEAL_HAIR : RED_HAIR;
      Mesh.Material var3 = var1 ? TEAL_EYE : RED_EYE;
      Mesh.Material var4 = var1 ? GREY_TOP : BLUE_GREY;
      Mesh.Material var5 = var1 ? TEAL : PINK;
      Mesh.Material var6 = var1 ? BLACK_CLOTH : BLUE_GREY;
      Characters.Rig var7 = new Characters.Rig();
      var7.head = head(var2, var3, var1);
      var7.tailL = var1 ? mikuTail(1) : tetoDrill(1);
      var7.tailR = var1 ? mikuTail(-1) : tetoDrill(-1);
      var7.torso = torso(var4, var5, var1);
      var7.skirt = skirt(var6, var5);
      var7.armL = arm(1, var1, var5);
      var7.armR = arm(-1, var1, var5);
      var7.legL = leg(1, var1, var5);
      var7.legR = leg(-1, var1, var5);
      return var7;
   }

   private static Mesh head(Mesh.Material var0, Mesh.Material var1, boolean var2) {
      Mesh var3 = new Mesh();
      superEllipsoid(var3, Mesh.v(0.0, -5.0, 0.0), 4.2, 4.6, 4.0, 0.7, SKIN, (var0x, var2x, var4x) -> var2x > -5.0 ? 1.0 - (var2x + 5.0) / 4.6 * 0.22 : 1.0);
      CosmeticModels.latheAxis(
         var3, Mesh.v(0.0, 1.2, 0.2), Mesh.v(0.0, -1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), new double[][]{{0.0, 1.15}, {2.0, 1.05}, {2.6, 0.0}}, 12, SKIN
      );

      for (byte var4 = -1; var4 <= 1; var4 += 2) {
         double var5 = var4 * 1.75;
         double var7 = -4.3;
         double var9 = -4.0;
         CosmeticModels.sphere(var3, Mesh.v(var5, var7, var9 + 0.15), 1.25, 1.55, 0.35, 8, 12, WHITE);
         CosmeticModels.sphere(var3, Mesh.v(var5 + var4 * 0.05, var7 + 0.1, var9 - 0.05), 0.95, 1.3, 0.3, 8, 12, var1);
         CosmeticModels.sphere(var3, Mesh.v(var5 + var4 * 0.05, var7 + 0.2, var9 - 0.2), 0.42, 0.62, 0.18, 6, 10, PUPIL);
         CosmeticModels.flare(var3, Mesh.v(var5 - 0.35, var7 - 0.55, var9 - 0.4), 0.42, -520093697);
         CosmeticModels.flare(var3, Mesh.v(var5 + 0.4, var7 + 0.55, var9 - 0.4), 0.22, -1593835521);
         CosmeticModels.tube(
            var3,
            new double[][]{Mesh.v(var5 - 1.3, var7 - 1.2, var9 - 0.2), Mesh.v(var5, var7 - 1.6, var9 - 0.35), Mesh.v(var5 + 1.3, var7 - 1.25, var9 - 0.2)},
            new double[]{0.18, 0.24, 0.14},
            5,
            Mesh.v(0.0, 0.0, -1.0),
            BLACK_CLOTH
         );
         CosmeticModels.sphere(var3, Mesh.v(var4 * 2.6, -2.3, -3.7), 0.8, 0.35, 0.15, 5, 8, BLUSH);
      }

      CosmeticModels.tube(
         var3,
         new double[][]{Mesh.v(-0.6, -1.85, -4.0), Mesh.v(0.0, -1.55, -4.08), Mesh.v(0.6, -1.85, -4.0)},
         new double[]{0.12, 0.14, 0.12},
         5,
         Mesh.v(0.0, 0.0, -1.0),
         new Mesh.Material(-9819600, -5222310, -1535848, 6.0, 0.1, false)
      );
      superEllipsoid(var3, Mesh.v(0.0, -5.6, 0.45), 4.75, 4.85, 4.7, 0.62, var0, null, (var0x, var2x, var4x) -> !(var4x < -2.2) || !(var2x > -7.2));

      for (int var12 = -3; var12 <= 3; var12++) {
         double var15 = var12 * 1.25;
         double var17 = 3.2 - Math.abs(var12) * 0.25 + (var12 % 2 == 0 ? 0.4 : 0.0);
         double[] var18 = Mesh.v(var15 * 0.9, -9.4, -2.8);
         double[] var10 = Mesh.v(var15, -7.6, -4.45 + Math.abs(var12) * 0.05);
         double[] var11 = Mesh.v(var15 * 1.05, -7.6 + var17, -4.25 + Math.abs(var12) * 0.12);
         CosmeticModels.tube(var3, new double[][]{var18, var10, var11}, new double[]{1.1, 0.75, 0.08}, 7, Mesh.v(0.0, 0.0, -1.0), var0);
      }

      for (byte var13 = -1; var13 <= 1; var13 += 2) {
         CosmeticModels.tube(
            var3,
            new double[][]{Mesh.v(var13 * 4.0, -8.0, -2.4), Mesh.v(var13 * 4.35, -4.5, -2.6), Mesh.v(var13 * 4.0, -0.2, -2.2), Mesh.v(var13 * 3.7, 2.6, -2.0)},
            new double[]{1.2, 1.0, 0.7, 0.05},
            7,
            Mesh.v(1.0, 0.0, 0.0),
            var0
         );
      }

      for (byte var14 = -1; var14 <= 1; var14 += 2) {
         double[] var16 = var2 ? Mesh.v(var14 * 4.55, -8.1, 1.4) : Mesh.v(var14 * 4.45, -6.4, 0.3);
         if (var2) {
            CosmeticModels.pillow(var3, var16, Mesh.v(0.0, -1.0, 0.0), Mesh.v(0.0, 0.0, 1.0), CosmeticModels.roundedRect(3.2, 2.0, 0.4, 3), 0.6, BLACK_CLOTH);
            CosmeticModels.pillow(
               var3,
               Mesh.add(var16, Mesh.v(var14 * 0.55, 0.0, 0.0)),
               Mesh.v(0.0, -1.0, 0.0),
               Mesh.v(0.0, 0.0, 1.0),
               CosmeticModels.roundedRect(2.2, 0.5, 0.2, 3),
               0.25,
               TEAL
            );
         } else {
            CosmeticModels.sphere(var3, var16, 1.0, 1.0, 1.0, 6, 10, PINK);
         }
      }

      if (!var2) {
         CosmeticModels.tube(
            var3,
            new double[][]{Mesh.v(0.3, -10.1, -0.5), Mesh.v(0.6, -12.0, -1.6), Mesh.v(-0.6, -12.8, -2.4), Mesh.v(-0.9, -11.6, -2.9)},
            new double[]{0.7, 0.55, 0.4, 0.05},
            7,
            Mesh.v(1.0, 0.0, 0.0),
            RED_HAIR
         );
      }

      return var3;
   }

   private static Mesh mikuTail(int var0) {
      Mesh var1 = new Mesh();
      byte var2 = 16;
      double[][] var3 = new double[var2][];
      double[] var4 = new double[var2];

      for (int var5 = 0; var5 < var2; var5++) {
         double var6 = (double)var5 / (var2 - 1);
         double var8 = var0 * (1.6 * Math.sin(Math.min(1.0, var6 * 3.0) * Math.PI / 2.0) + var6 * 1.2);
         var3[var5] = Mesh.v(var8, -0.5 + var6 * 30.0 + (var6 < 0.15 ? -1.5 * Math.sin(var6 / 0.15 * Math.PI) : 0.0), 0.8 + var6 * 1.8);
         var4[var5] = 0.5 + 2.1 * Math.sin(Math.PI * Math.min(1.0, var6 * 1.15 + 0.08)) * (1.0 - var6 * 0.35);
      }

      var4[var2 - 1] = 0.05;
      flatTube(var1, var3, var4, 10, 0.55, TEAL_HAIR);
      return var1;
   }

   private static Mesh tetoDrill(int var0) {
      Mesh var1 = new Mesh();
      byte var2 = 46;
      double var3 = 3.3;
      double[][] var5 = new double[var2][];
      double[] var6 = new double[var2];

      for (int var7 = 0; var7 < var2; var7++) {
         double var8 = (double)var7 / (var2 - 1);
         double var10 = var8 * var3 * Math.PI * 2.0;
         double var12 = 1.35 * (1.0 - var8 * 0.7);
         var5[var7] = Mesh.v(var0 * (1.25 + Math.cos(var10) * var12), 0.6 + var8 * 12.5, Math.sin(var10) * var12);
         var6[var7] = 1.3 * (1.0 - var8 * 0.8) + 0.1;
      }

      var6[var2 - 1] = 0.05;
      CosmeticModels.tube(var1, var5, var6, 10, Mesh.v(0.0, -1.0, 0.0), RED_HAIR);
      return var1;
   }

   private static Mesh torso(Mesh.Material var0, Mesh.Material var1, boolean var2) {
      Mesh var3 = new Mesh();
      double[][] var4 = new double[][]{{0.2, 2.6}, {0.9, 3.3}, {2.2, 3.55}, {4.5, 3.35}, {6.8, 2.85}, {8.4, 2.75}, {9.2, 2.9}};
      CosmeticModels.latheAxis(var3, Mesh.v(0.0, 0.0, 0.0), Mesh.v(0.0, 1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), profile(var4), 24, var0, 1.0, 0.62);
      CosmeticModels.tube(var3, ringPath(2.7, 0.9, 1.75, 18, -0.4), constR(19, 0.45), 6, Mesh.v(0.0, -1.0, 0.0), var1);
      if (var2) {
         CosmeticModels.pillow(var3, Mesh.v(0.0, 3.4, -2.35), Mesh.v(1.0, 0.0, 0.0), Mesh.v(0.0, 1.0, 0.0), tieOutline(), 0.3, TEAL);
      } else {
         CosmeticModels.tube(
            var3,
            new double[][]{Mesh.v(0.0, 0.9, -2.25), Mesh.v(0.0, 4.5, -2.2), Mesh.v(0.0, 8.3, -1.75)},
            new double[]{0.28, 0.28, 0.28},
            5,
            Mesh.v(1.0, 0.0, 0.0),
            PINK
         );
         CosmeticModels.sphere(var3, Mesh.v(0.0, 1.4, -2.4), 0.6, 0.6, 0.3, 6, 8, PINK);
      }

      return var3;
   }

   private static double[][] tieOutline() {
      return new double[][]{{-0.7, -1.4}, {0.7, -1.4}, {0.95, 0.0}, {1.1, 4.2}, {0.0, 5.6}, {-1.1, 4.2}, {-0.95, 0.0}};
   }

   private static Mesh skirt(Mesh.Material var0, Mesh.Material var1) {
      Mesh var2 = new Mesh();
      byte var3 = 40;
      byte var4 = 7;
      double[][][] var5 = new double[var4][var3][];

      for (int var6 = 0; var6 < var4; var6++) {
         double var7 = (double)var6 / (var4 - 1);
         double var9 = 8.0 + var7 * 5.2;

         for (int var11 = 0; var11 < var3; var11++) {
            double var12 = (Math.PI * 2) * var11 / var3;
            double var14 = 1.0 + 0.09 * var7 * (var11 % 2 == 0 ? 1 : -1);
            double var16 = (3.0 + var7 * 2.6) * var14;
            double var18 = (2.0 + var7 * 1.9) * var14;
            var5[var6][var11] = Mesh.v(Math.cos(var12) * var16, var9, Math.sin(var12) * var18);
         }
      }

      var2.grid(var5, true, var0);
      CosmeticModels.tube(var2, ringPath(5.6, 3.9, 13.15, var3, 0.0), constR(var3 + 1, 0.32), 6, Mesh.v(0.0, -1.0, 0.0), var1);
      return var2;
   }

   private static Mesh arm(int var0, boolean var1, Mesh.Material var2) {
      Mesh var3 = new Mesh();
      CosmeticModels.latheAxis(
         var3,
         Mesh.v(0.0, 0.2, 0.0),
         Mesh.v(0.0, 1.0, 0.0),
         Mesh.v(1.0, 0.0, 0.0),
         profile(new double[][]{{0.0, 1.0}, {0.6, 1.25}, {3.0, 1.1}, {5.5, 0.95}}),
         12,
         SKIN,
         1.0,
         1.0
      );
      Mesh.Material var4 = var1 ? BLACK_CLOTH : BLUE_GREY;
      CosmeticModels.latheAxis(
         var3,
         Mesh.v(0.0, 5.0, 0.0),
         Mesh.v(0.0, 1.0, 0.0),
         Mesh.v(1.0, 0.0, 0.0),
         profile(new double[][]{{0.0, 1.25}, {1.5, 1.45}, {3.5, 1.9}, {5.5, 2.4}, {6.2, 2.5}}),
         16,
         var4,
         1.0,
         1.0
      );
      CosmeticModels.tube(var3, ringPath(2.45, 2.45, 11.1, 16, 0.0), constR(17, 0.32), 6, Mesh.v(0.0, -1.0, 0.0), var2);
      CosmeticModels.tube(var3, ringPath(1.3, 1.3, 5.05, 12, 0.0), constR(13, 0.25), 6, Mesh.v(0.0, -1.0, 0.0), var2);
      CosmeticModels.sphere(var3, Mesh.v(0.0, 11.6, -0.1), 0.85, 1.1, 0.75, 6, 10, SKIN);
      return var3;
   }

   private static Mesh leg(int var0, boolean var1, Mesh.Material var2) {
      Mesh var3 = new Mesh();
      CosmeticModels.latheAxis(
         var3, Mesh.v(0.0, 0.0, 0.0), Mesh.v(0.0, 1.0, 0.0), Mesh.v(1.0, 0.0, 0.0), profile(new double[][]{{0.0, 1.5}, {1.6, 1.45}}), 12, SKIN, 1.0, 1.0
      );
      Mesh.Material var4 = var1 ? BOOT : BLACK_CLOTH;
      CosmeticModels.latheAxis(
         var3,
         Mesh.v(0.0, 1.5, 0.0),
         Mesh.v(0.0, 1.0, 0.0),
         Mesh.v(1.0, 0.0, 0.0),
         profile(new double[][]{{0.0, 1.58}, {2.5, 1.45}, {5.0, 1.2}, {7.5, 1.0}, {9.4, 1.05}}),
         14,
         var4,
         1.0,
         1.0
      );
      CosmeticModels.tube(var3, ringPath(1.62, 1.62, 1.6, 14, 0.0), constR(15, 0.3), 6, Mesh.v(0.0, -1.0, 0.0), var1 ? var2 : RED_HAIR);
      Mesh.Material var5 = var1 ? BOOT : BLACK_CLOTH;
      CosmeticModels.sphere(var3, Mesh.v(0.0, 11.4, -0.8), 1.25, 0.95, 2.1, 8, 12, var5);
      if (var1) {
         CosmeticModels.tube(var3, ringPath(1.25, 2.1, 12.1, 16, -0.8), constR(17, 0.22), 5, Mesh.v(0.0, -1.0, 0.0), TEAL);
      }

      return var3;
   }

   static void superEllipsoid(Mesh var0, double[] var1, double var2, double var4, double var6, double var8, Mesh.Material var10, Characters.Shape var11) {
      superEllipsoid(var0, var1, var2, var4, var6, var8, var10, var11, null);
   }

   static void superEllipsoid(
      Mesh var0, double[] var1, double var2, double var4, double var6, double var8, Mesh.Material var10, Characters.Shape var11, Characters.Keep var12
   ) {
      byte var13 = 20;
      byte var14 = 32;
      double[][][] var15 = new double[var13 + 1][var14][];

      for (int var16 = 0; var16 <= var13; var16++) {
         double var17 = (-Math.PI / 2) + Math.PI * var16 / var13;

         for (int var19 = 0; var19 < var14; var19++) {
            double var20 = (Math.PI * 2) * var19 / var14;
            double var22 = Math.cos(var17);
            double var24 = Math.sin(var17);
            double var26 = Math.signum(var22 * Math.cos(var20)) * Math.pow(Math.abs(var22 * Math.cos(var20)), var8) * var2;
            double var28 = Math.signum(var24) * Math.pow(Math.abs(var24), var8) * var4;
            double var30 = Math.signum(var22 * Math.sin(var20)) * Math.pow(Math.abs(var22 * Math.sin(var20)), var8) * var6;
            double var32 = var11 == null ? 1.0 : var11.factor(var26, var1[1] + var28, var30);
            var15[var16][var19] = Mesh.v(var1[0] + var26 * var32, var1[1] + var28, var1[2] + var30 * var32);
         }
      }

      if (var12 == null) {
         var0.grid(var15, true, var10);
      } else {
         Mesh var34 = new Mesh();
         var34.grid(var15, true, var10);

         for (int var35 = 0; var35 < var34.pos.size(); var35++) {
            float[] var18 = var34.pos.get(var35);
            if (var12.keep((var18[0] + var18[3] + var18[6]) / 3.0, (var18[1] + var18[4] + var18[7]) / 3.0, (var18[2] + var18[5] + var18[8]) / 3.0)) {
               var0.pos.add(var18);
               var0.nrm.add(var34.nrm.get(var35));
               var0.col.add(var34.col.get(var35));
               var0.glow.add(var34.glow.get(var35));
            }
         }
      }
   }

   static double[][] profile(double[][] var0) {
      return var0;
   }

   static double[][] ringPath(double var0, double var2, double var4, int var6, double var7) {
      double[][] var9 = new double[var6 + 1][];

      for (int var10 = 0; var10 <= var6; var10++) {
         double var11 = (Math.PI * 2) * var10 / var6;
         var9[var10] = Mesh.v(Math.cos(var11) * var0, var4, Math.sin(var11) * var2 + var7);
      }

      return var9;
   }

   static double[] constR(int var0, double var1) {
      double[] var3 = new double[var0];
      Arrays.fill(var3, var1);
      return var3;
   }

   static void flatTube(Mesh var0, double[][] var1, double[] var2, int var3, double var4, Mesh.Material var6) {
      double[][][] var7 = new double[var1.length][var3][];

      for (int var8 = 0; var8 < var1.length; var8++) {
         double[] var9 = Mesh.norm(Mesh.sub(var1[Math.min(var1.length - 1, var8 + 1)], var1[Math.max(0, var8 - 1)]));
         double[] var10 = Mesh.norm(Mesh.cross(var9, Mesh.v(0.0, 0.0, 1.0)));
         double[] var11 = Mesh.norm(Mesh.cross(var9, var10));

         for (int var12 = 0; var12 < var3; var12++) {
            double var13 = (Math.PI * 2) * var12 / var3;
            var7[var8][var12] = Mesh.add(
               var1[var8], Mesh.add(Mesh.mul(var10, Math.cos(var13) * var2[var8]), Mesh.mul(var11, Math.sin(var13) * var2[var8] * var4))
            );
         }
      }

      var0.grid(var7, true, var6);
   }

   public static List<Characters.Placed> pose(Characters.Who var0, float var1, float var2, float var3, float var4, float var5) {
      Characters.Rig var6 = rig(var0);
      boolean var7 = var0 == Characters.Who.MIKU || var0 == Characters.Who.ALIEN;
      boolean var8 = var0 == Characters.Who.DUCK;
      ArrayList var9 = new ArrayList();
      double var10 = Math.min(1.0, (double)var2);
      double var12 = var1 * 0.6662;
      double var14 = Math.cos(var12) * (var7 ? 1.05 : 1.2) * var10 * (var8 ? 0.7 : 1.0);
      double var16 = var7 ? 0.7 : 1.35;
      double var18 = -Math.abs(Math.sin(var12)) * var16 * var10;
      double var20 = Math.sin(var3 * 0.09) * 0.25 * (1.0 - var10);
      double var22 = Math.sin(var12) * (var7 ? 0.12 : 0.08) * var10;
      double var24 = var8 ? Math.sin(var12) * 0.16 * var10 + Math.sin(var3 * 0.07) * 0.02 : 0.0;
      double[] var26 = Characters.Mat.mul(
         Characters.Mat.translate(0.0, var18, 0.0),
         Characters.Mat.mul(Characters.Mat.translate(0.0, 12.0, 0.0), Characters.Mat.mul(Characters.Mat.rotZ(var24), Characters.Mat.translate(0.0, -12.0, 0.0)))
      );
      double[] var27 = Characters.Mat.mul(var26, Characters.Mat.mul(Characters.Mat.rotY(var22 * 0.5), Characters.Mat.scale(1.0, 1.0 + var20 * 0.02, 1.0)));
      var9.add(new Characters.Placed(var6.torso, var27));
      if (var6.skirt != null) {
         double[] var28 = Characters.Mat.mul(
            var26,
            Characters.Mat.mul(
               Characters.Mat.translate(0.0, 8.0, 0.0),
               Characters.Mat.mul(Characters.Mat.rotY(var22), Characters.Mat.mul(Characters.Mat.rotX(-0.06 * var10), Characters.Mat.translate(0.0, -8.0, 0.0)))
            )
         );
         var9.add(new Characters.Placed(var6.skirt, var28));
      }

      var9.add(
         new Characters.Placed(
            var6.legL, Characters.Mat.mul(var26, Characters.Mat.mul(Characters.Mat.translate(1.75, 11.9 - var18, 0.0), Characters.Mat.rotX(-var14 * 0.7)))
         )
      );
      var9.add(
         new Characters.Placed(
            var6.legR, Characters.Mat.mul(var26, Characters.Mat.mul(Characters.Mat.translate(-1.75, 11.9 - var18, 0.0), Characters.Mat.rotX(var14 * 0.7)))
         )
      );
      double var51 = var14 * (var7 ? 0.5 : 0.62);
      double var30 = (var7 ? 0.12 : 0.08) + (var7 ? 0.1 : 0.04) * var10 + Math.sin(var3 * 0.07) * 0.02;
      double var32 = var8 ? 5.6 : 3.95;
      double var34 = var8 ? 3.0 : 1.5;
      if (var8) {
         var51 *= 0.3;
         var30 = 0.1 + Math.abs(Math.sin(var12 * 2.0)) * 0.25 * var10 + Math.sin(var3 * 0.1) * 0.03;
      }

      var9.add(
         new Characters.Placed(
            var6.armL,
            Characters.Mat.mul(
               var27,
               Characters.Mat.mul(Characters.Mat.translate(var32, var34, 0.0), Characters.Mat.mul(Characters.Mat.rotZ(-var30), Characters.Mat.rotX(var51)))
            )
         )
      );
      var9.add(
         new Characters.Placed(
            var6.armR,
            Characters.Mat.mul(
               var27,
               Characters.Mat.mul(Characters.Mat.translate(-var32, var34, 0.0), Characters.Mat.mul(Characters.Mat.rotZ(var30), Characters.Mat.rotX(-var51)))
            )
         )
      );
      double var36 = Math.sin(var12) * (var7 ? 0.06 : 0.1) * var10 + Math.sin(var3 * 0.05) * 0.02;
      double[] var38 = Characters.Mat.mul(
         var27,
         Characters.Mat.mul(
            Characters.Mat.translate(0.0, 0.2, 0.0),
            Characters.Mat.mul(
               Characters.Mat.rotY(-Math.toRadians(var4)), Characters.Mat.mul(Characters.Mat.rotX(-Math.toRadians(var5)), Characters.Mat.rotZ(var36))
            )
         )
      );
      var9.add(new Characters.Placed(var6.head, var38));
      double var39 = 0.3 * var10;
      double var41 = Math.sin(var12 + 0.9) * (var7 ? 0.22 : 0.12) * var10 + Math.sin(var3 * 0.06) * 0.05;
      double var43 = Math.toRadians(var5) * 0.85;

      for (byte var45 = -1; var45 <= 1; var45 += 2) {
         Mesh var46 = var45 > 0 ? var6.tailL : var6.tailR;
         if (var46 != null) {
            double[] var47 = var7 ? Characters.Mat.translate(var45 * 4.55, -8.1, 1.6) : Characters.Mat.translate(var45 * 4.45, -6.4, 0.3);
            double var48 = var7 ? 1.0 : 1.0 + Math.sin(var12 * 2.0 + 0.5) * 0.12 * var10 + Math.sin(var3 * 0.11) * 0.03;
            double[] var50 = Characters.Mat.mul(
               var47,
               Characters.Mat.mul(
                  Characters.Mat.rotX((var7 ? var39 : var39 * 0.5) + var43),
                  Characters.Mat.mul(Characters.Mat.rotZ(var41 * var45 * 0.6 + var41 * 0.4), Characters.Mat.scale(1.0, var48, 1.0))
               )
            );
            var9.add(new Characters.Placed(var46, Characters.Mat.mul(var38, var50)));
         }
      }

      return var9;
   }

   interface Keep {
      boolean keep(double var1, double var3, double var5);
   }

   public static final class Mat {
      static double[] id() {
         return new double[]{1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0};
      }

      static double[] translate(double var0, double var2, double var4) {
         double[] var6 = id();
         var6[12] = var0;
         var6[13] = var2;
         var6[14] = var4;
         return var6;
      }

      static double[] scale(double var0, double var2, double var4) {
         double[] var6 = id();
         var6[0] = var0;
         var6[5] = var2;
         var6[10] = var4;
         return var6;
      }

      static double[] rotX(double var0) {
         double var2 = Math.cos(var0);
         double var4 = Math.sin(var0);
         return new double[]{1.0, 0.0, 0.0, 0.0, 0.0, var2, var4, 0.0, 0.0, -var4, var2, 0.0, 0.0, 0.0, 0.0, 1.0};
      }

      static double[] rotY(double var0) {
         double var2 = Math.cos(var0);
         double var4 = Math.sin(var0);
         return new double[]{var2, 0.0, -var4, 0.0, 0.0, 1.0, 0.0, 0.0, var4, 0.0, var2, 0.0, 0.0, 0.0, 0.0, 1.0};
      }

      static double[] rotZ(double var0) {
         double var2 = Math.cos(var0);
         double var4 = Math.sin(var0);
         return new double[]{var2, var4, 0.0, 0.0, -var4, var2, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0};
      }

      static double[] mul(double[] var0, double[] var1) {
         double[] var2 = new double[16];

         for (int var3 = 0; var3 < 4; var3++) {
            for (int var4 = 0; var4 < 4; var4++) {
               double var5 = 0.0;

               for (int var7 = 0; var7 < 4; var7++) {
                  var5 += var0[var7 * 4 + var4] * var1[var3 * 4 + var7];
               }

               var2[var3 * 4 + var4] = var5;
            }
         }

         return var2;
      }

      public static double[] point(double[] var0, double var1, double var3, double var5) {
         return new double[]{
            var0[0] * var1 + var0[4] * var3 + var0[8] * var5 + var0[12],
            var0[1] * var1 + var0[5] * var3 + var0[9] * var5 + var0[13],
            var0[2] * var1 + var0[6] * var3 + var0[10] * var5 + var0[14]
         };
      }

      public static double[] dir(double[] var0, double var1, double var3, double var5) {
         double[] var7 = new double[]{
            var0[0] * var1 + var0[4] * var3 + var0[8] * var5,
            var0[1] * var1 + var0[5] * var3 + var0[9] * var5,
            var0[2] * var1 + var0[6] * var3 + var0[10] * var5
         };
         double var8 = Math.sqrt(var7[0] * var7[0] + var7[1] * var7[1] + var7[2] * var7[2]);
         return var8 < 1.0E-9 ? var7 : new double[]{var7[0] / var8, var7[1] / var8, var7[2] / var8};
      }
   }

   public record Placed(Mesh mesh, double[] m) {
   }

   static final class Rig {
      Mesh head;
      Mesh tailL;
      Mesh tailR;
      Mesh torso;
      Mesh skirt;
      Mesh armL;
      Mesh armR;
      Mesh legL;
      Mesh legR;
   }

   interface Shape {
      double factor(double var1, double var3, double var5);
   }

   public static enum Who {
      MIKU,
      TETO,
      ALIEN,
      DUCK;
   }
}
