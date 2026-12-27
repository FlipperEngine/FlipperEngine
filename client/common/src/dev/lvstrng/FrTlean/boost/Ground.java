package dev.lvstrng.FrTlean.boost;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.class_846.class_851;

/**
 * An explosion changes the ground, then its light, then the light next to it, and the game builds the same piece of the world again for each of them. In a
 * crystal fight that is most of what makes the frames drop. Here the first change is shown at once, and those right after it are built together.
 */
public final class Ground {
   private static final long REST = 90_000_000L;
   private static final int MOST = 4096;
   private static final Map<Object, Long> BUILT = new IdentityHashMap<>();
   public static boolean on;

   private Ground() {
   }

   /** Asked for every piece in sight, in every frame. */
   public static boolean due(class_851 piece) {
      if (!piece.method_3672()) {
         return false;
      }

      if (!on) {
         return true;
      }

      long now = System.nanoTime();
      Long last = BUILT.get(piece);
      // What the player builds or breaks never waits.
      if (last != null && now - last < REST && !piece.method_3661()) {
         return false;
      }

      if (BUILT.size() >= MOST) {
         BUILT.clear();
      }

      BUILT.put(piece, now);
      return true;
   }

   public static void clear() {
      if (!BUILT.isEmpty()) {
         BUILT.clear();
      }
   }
}
