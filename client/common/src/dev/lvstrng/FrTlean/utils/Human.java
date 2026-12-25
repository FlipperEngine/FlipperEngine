package dev.lvstrng.FrTlean.utils;

import java.util.Random;

public final class Human {
   private static final Random R = new Random();

   private Human() {
   }

   public static double gauss(double var0, double var2, double var4, double var6) {
      return Math.max(var4, Math.min(var6, var0 + R.nextGaussian() * var2));
   }

   public static long reactionMs(double var0, double var2) {
      double var4 = Math.max(1.0, var2 - var0);
      double var6 = var0 + var4 * Math.exp(R.nextGaussian() * 0.35);
      return Math.round(Math.min(var6, var2 + var4 * 2.5));
   }

   public static int slipTicks(double var0) {
      double var2 = R.nextDouble();
      if (var2 >= var0) {
         return 0;
      } else {
         return var2 < var0 * 0.15 ? 2 : 1;
      }
   }

   public static long spreadMs(double var0, double var2) {
      return var0 <= 0.0 ? 0L : Math.round(gauss(var0, var0 * var2, var0 * (1.0 - var2 * 2.5), var0 * (1.0 + var2 * 2.5)));
   }

   public static boolean chance(double var0) {
      return R.nextDouble() < var0;
   }

   public static double uniform(double var0, double var2) {
      return var0 + R.nextDouble() * (var2 - var0);
   }
}
