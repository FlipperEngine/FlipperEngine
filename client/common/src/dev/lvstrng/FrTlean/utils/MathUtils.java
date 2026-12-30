package dev.lvstrng.FrTlean.utils;

import java.util.Random;

public final class MathUtils {
   public static Random random = new Random(System.currentTimeMillis());

   public static int randomInt(int start, int bound) {
      return random.nextInt(start, bound);
   }
}
