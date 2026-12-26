package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Boosts;
import flipperv2.rt.Mc;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_1308;
import net.minecraft.class_1510;
import net.minecraft.class_1528;
import net.minecraft.class_1531;
import net.minecraft.class_1533;
import net.minecraft.class_1534;
import net.minecraft.class_1542;
import net.minecraft.class_1571;
import net.minecraft.class_1688;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2573;
import net.minecraft.class_2586;
import net.minecraft.class_2587;
import net.minecraft.class_2595;
import net.minecraft.class_2605;
import net.minecraft.class_2611;
import net.minecraft.class_2625;
import net.minecraft.class_2627;
import net.minecraft.class_2631;
import net.minecraft.class_2636;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_310;
import net.minecraft.class_3721;
import net.minecraft.class_3722;
import net.minecraft.class_3924;
import net.minecraft.class_638;
import net.minecraft.class_8172;

/**
 * Leaves out entities and chests that stand completely behind solid blocks. A thread of its own looks from the camera to
 * several points of each of them, so the game only pays for a lookup. When in doubt a thing is drawn.
 * Players, crystals, thrown things and everything that shows through walls (glowing, name tags) are always drawn.
 */
public final class Sight {
   private static final int ROOM = 6000;
   /** Closer than this there is nothing to win, and a wrong answer would be seen. */
   private static final double NEAR = 4.0;
   private static final int CHUNKS = 33;
   /** Further than this from where the last look was taken, its answer is dropped. */
   private static final double FAR = 3.0;
   /** An answer older than this is no longer used. */
   private static final long STALE = 1_000_000_000L;

   private static final double[] BOX = new double[ROOM * 6];
   private static final long[] KEY = new long[ROOM];
   private static final boolean[] BLOCK = new boolean[ROOM];
   private static int count;
   private static boolean collecting;
   private static double eyeX;
   private static double eyeY;
   private static double eyeZ;
   private static double nextX;
   private static double nextY;
   private static double nextZ;
   private static long lastFrame;
   private static class_638 world;

   /** While this is set the lists above belong to the thread. */
   private static volatile boolean busy;
   private static volatile IntOpenHashSet hidden = new IntOpenHashSet(0);
   private static volatile LongOpenHashSet hiddenBlocks = new LongOpenHashSet(0);
   private static volatile long rest;
   private static volatile long answered;
   private static Thread thread;

   private Sight() {
   }

   /** The world is about to be drawn. */
   static void frame() {
      collecting = false;
      class_310 mc = FrTlean.mc;
      long now = System.nanoTime();
      if (now - answered > STALE) {
         // The computer is too busy for the thread to keep up. Better to draw too much than to miss something.
         forget();
      }

      class_243 eye = Mc.camPos(mc.field_1773.method_19418());
      if (Math.abs(eye.field_1352 - eyeX) + Math.abs(eye.field_1351 - eyeY) + Math.abs(eye.field_1350 - eyeZ) > FAR) {
         // A pearl or a teleport: what was hidden from the old place says nothing about this one.
         forget();
      }

      if (busy || mc.field_1687 == null || now < rest) {
         return;
      }

      double age = (now - lastFrame) / 1.0E9;
      // Looking a little ahead of a moving player hides the moment the answer needs to arrive.
      double ahead = age > 0.001 && age < 0.5 && world == mc.field_1687 ? Math.min(0.12 / age, 8.0) : 0.0;
      nextX = eye.field_1352 + clamp((eye.field_1352 - eyeX) * ahead);
      nextY = eye.field_1351 + clamp((eye.field_1351 - eyeY) * ahead);
      nextZ = eye.field_1350 + clamp((eye.field_1350 - eyeZ) * ahead);
      eyeX = eye.field_1352;
      eyeY = eye.field_1351;
      eyeZ = eye.field_1350;
      lastFrame = now;
      if (world != mc.field_1687) {
         forget();
         world = mc.field_1687;
      }

      count = 0;
      collecting = true;
   }

   private static double clamp(double move) {
      return Math.abs(move) > 8.0 ? 0.0 : move;
   }

   /** The world has been drawn: hand what was met on the way to the thread. */
   static void ask() {
      if (!collecting) {
         return;
      }

      collecting = false;
      if (count == 0) {
         forget();
         return;
      }

      synchronized (Sight.class) {
         busy = true;
         if (thread == null) {
            thread = new Thread(Sight::run, "FlipperEngine Sight");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY + 1);
            thread.start();
         } else {
            LockSupport.unpark(thread);
         }
      }
   }

   private static void forget() {
      if (!hidden.isEmpty()) {
         hidden = new IntOpenHashSet(0);
      }

      if (!hiddenBlocks.isEmpty()) {
         hiddenBlocks = new LongOpenHashSet(0);
      }
   }

   public static void stop() {
      collecting = false;
      if (!busy) {
         world = null;
      }

      forget();
   }

   /** How many things are left out right now. */
   public static int hiddenNow() {
      return hidden.size() + hiddenBlocks.size();
   }

   /** Asked for every entity the game is about to draw. */
   static boolean hides(class_1297 entity, double x, double y, double z) {
      if (!Boost.world || !mayHide(entity)) {
         return false;
      }

      class_238 box = entity.method_5829();
      double dx = x - Math.max(box.field_1323, Math.min(x, box.field_1320));
      double dy = y - Math.max(box.field_1322, Math.min(y, box.field_1325));
      double dz = z - Math.max(box.field_1321, Math.min(z, box.field_1324));
      if (dx * dx + dy * dy + dz * dz < NEAR * NEAR || entity.method_5851() || entity.method_5807()) {
         return false;
      }

      if (collecting && count < ROOM) {
         // Between two ticks it is drawn somewhere between its last place and this one.
         double mx = entity.field_6014 - entity.method_23317();
         double my = entity.field_6036 - entity.method_23318();
         double mz = entity.field_5969 - entity.method_23321();
         double more = entity instanceof class_1308 || entity instanceof class_1531 ? 0.3 : 0.05;
         put(
            entity.method_5628(),
            false,
            box.field_1323 + Math.min(mx, 0.0) - more,
            box.field_1322 + Math.min(my, 0.0),
            box.field_1321 + Math.min(mz, 0.0) - more,
            box.field_1320 + Math.max(mx, 0.0) + more,
            box.field_1325 + Math.max(my, 0.0) + more,
            box.field_1324 + Math.max(mz, 0.0) + more
         );
      }

      return hidden.contains(entity.method_5628());
   }

   /** Asked before the game works out whether an entity is in view, which costs more than this. */
   static boolean stillHides(class_1297 entity, double x, double y, double z) {
      return hidden.contains(entity.method_5628()) && hides(entity, x, y, z);
   }

   private static boolean mayHide(class_1297 entity) {
      return entity instanceof class_1542
         || entity instanceof class_1303
         || entity instanceof class_1533
         || entity instanceof class_1534
         || entity instanceof class_1531
         || entity instanceof class_1688
         || entity instanceof class_1308 mob
            && !(entity instanceof class_1510 || entity instanceof class_1528 || entity instanceof class_1571)
            && !mob.method_60953();
   }

   /** Asked for every chest, sign and the like the game is about to draw. */
   static boolean hides(class_2586 block) {
      if (!Boost.world || !mayHide(block)) {
         return false;
      }

      class_2338 pos = block.method_11016();
      int x = pos.method_10263();
      int y = pos.method_10264();
      int z = pos.method_10260();
      if (Math.abs(eyeX - x - 0.5) < NEAR && Math.abs(eyeY - y - 0.5) < NEAR && Math.abs(eyeZ - z - 0.5) < NEAR) {
         return false;
      }

      boolean banner = block instanceof class_2573;
      double low = banner ? y - 0.95 : y;
      double top = y + (banner ? 1.95 : block instanceof class_2595 || block instanceof class_2611 || block instanceof class_2627 || block instanceof class_2605 ? 1.45 : 1.0);
      if (Boost.view && View.misses(x, low, z, x + 1.0, top, z + 1.0)) {
         return true;
      }

      long key = pos.method_10063();
      if (collecting && count < ROOM) {
         put(key, true, x, low, z, x + 1.0, top, z + 1.0);
      }

      return Boost.sight && hiddenBlocks.contains(key);
   }

   private static boolean mayHide(class_2586 block) {
      return block instanceof class_2595
         || block instanceof class_2627
         || block instanceof class_2611
         || block instanceof class_2625
         || block instanceof class_2573
         || block instanceof class_2631
         || block instanceof class_2587
         || block instanceof class_2605
         || block instanceof class_8172
         || block instanceof class_3722
         || block instanceof class_3721
         || block instanceof class_3924
         || block instanceof class_2636
         || Boosts.newBlocks(block);
   }

   private static void put(long key, boolean block, double x0, double y0, double z0, double x1, double y1, double z1) {
      int at = count++;
      KEY[at] = key;
      BLOCK[at] = block;
      at *= 6;
      BOX[at] = x0;
      BOX[at + 1] = y0;
      BOX[at + 2] = z0;
      BOX[at + 3] = x1;
      BOX[at + 4] = y1;
      BOX[at + 5] = z1;
   }

   private static void run() {
      long idle = System.nanoTime();
      while (true) {
         if (!busy) {
            if (System.nanoTime() - idle > 30_000_000_000L) {
               synchronized (Sight.class) {
                  if (!busy) {
                     // Nobody asked for half a minute. The next question starts a new thread.
                     world = null;
                     thread = null;
                     return;
                  }
               }
            }

            LockSupport.parkNanos(200_000_000L);
            continue;
         }

         long start = System.nanoTime();
         try {
            Eye eye = new Eye(world, eyeX, eyeY, eyeZ, nextX, nextY, nextZ);
            IntOpenHashSet entities = new IntOpenHashSet();
            LongOpenHashSet blocks = new LongOpenHashSet();
            for (int i = 0; i < count; i++) {
               if (!eye.sees(i * 6)) {
                  if (BLOCK[i]) {
                     blocks.add(KEY[i]);
                  } else {
                     entities.add((int)KEY[i]);
                  }
               }
            }

            hidden = entities;
            hiddenBlocks = blocks;
         } catch (Throwable error) {
            // The world changed under the thread. Everything is drawn until the next look.
            hidden = new IntOpenHashSet(0);
            hiddenBlocks = new LongOpenHashSet(0);
         }

         idle = System.nanoTime();
         // At most a fifth of one core, and never more often than a fast screen can show.
         rest = idle + Math.min(Math.max(6_000_000L, (idle - start) * 4L), 200_000_000L);
         answered = idle;
         busy = false;
      }
   }

   /** One look around: walks from the camera through the blocks, cell by cell. */
   private static final class Eye {
      private final class_638 world;
      private final double[] from;
      private final boolean moving;
      private final int chunkX;
      private final int chunkZ;
      private final int bottom;
      private final class_2826[][] chunks = new class_2826[CHUNKS * CHUNKS][];
      private int sectionX = Integer.MIN_VALUE;
      private int sectionY;
      private int sectionZ;
      private class_2826 section;
      private final boolean blind;

      Eye(class_638 world, double x, double y, double z, double nx, double ny, double nz) {
         this.world = world;
         this.from = new double[]{x, y, z, nx, ny, nz};
         this.chunkX = floor(x) >> 4;
         this.chunkZ = floor(z) >> 4;
         this.bottom = world.method_32891();
         this.moving = Math.abs(nx - x) + Math.abs(ny - y) + Math.abs(nz - z) > 0.02 && !this.solid(floor(nx), floor(ny), floor(nz));
         // With the head inside a block the game shows what is behind it.
         this.blind = this.solid(floor(x), floor(y), floor(z));
      }

      private static int floor(double value) {
         int whole = (int)value;
         return value < whole ? whole - 1 : whole;
      }

      boolean sees(int at) {
         if (this.blind) {
            return true;
         }

         double x0 = BOX[at];
         double y0 = BOX[at + 1];
         double z0 = BOX[at + 2];
         double x1 = BOX[at + 3];
         double y1 = BOX[at + 4];
         double z1 = BOX[at + 5];
         // Solid blocks are one block wide, so points closer together than that leave no gap between them.
         int nx = steps(x1 - x0);
         int ny = steps(y1 - y0);
         int nz = steps(z1 - z0);
         if (nx * ny * nz > 300) {
            return true;
         }

         boolean open = false;
         for (int iy = ny; iy >= 0; iy--) {
            double y = inside(y0, y1, iy, ny);
            for (int ix = 0; ix <= nx; ix++) {
               double x = inside(x0, x1, ix, nx);
               for (int iz = 0; iz <= nz; iz++) {
                  if (ix > 0 && ix < nx && iy > 0 && iy < ny && iz > 0 && iz < nz) {
                     continue;
                  }

                  double z = inside(z0, z1, iz, nz);
                  if (this.solid(floor(x), floor(y), floor(z))) {
                     // This corner is inside a wall, nobody can see it.
                     continue;
                  }

                  open = true;
                  if (this.reaches(0, x, y, z) || this.moving && this.reaches(3, x, y, z)) {
                     return true;
                  }
               }
            }
         }

         return !open;
      }

      private static int steps(double size) {
         return Math.max(1, (int)Math.ceil(size / 0.95));
      }

      private static double inside(double low, double high, int step, int steps) {
         double edge = Math.min(0.03, (high - low) * 0.1);
         return low + edge + (high - low - edge * 2.0) * step / steps;
      }

      /** Whether nothing solid is between the camera and this point. */
      private boolean reaches(int camera, double tx, double ty, double tz) {
         double fx = this.from[camera];
         double fy = this.from[camera + 1];
         double fz = this.from[camera + 2];
         int x = floor(fx);
         int y = floor(fy);
         int z = floor(fz);
         int endX = floor(tx);
         int endY = floor(ty);
         int endZ = floor(tz);
         double dx = tx - fx;
         double dy = ty - fy;
         double dz = tz - fz;
         int stepX = dx > 0.0 ? 1 : -1;
         int stepY = dy > 0.0 ? 1 : -1;
         int stepZ = dz > 0.0 ? 1 : -1;
         double perX = dx == 0.0 ? Double.MAX_VALUE : Math.abs(1.0 / dx);
         double perY = dy == 0.0 ? Double.MAX_VALUE : Math.abs(1.0 / dy);
         double perZ = dz == 0.0 ? Double.MAX_VALUE : Math.abs(1.0 / dz);
         double nextX = dx == 0.0 ? Double.MAX_VALUE : (stepX > 0 ? x + 1 - fx : fx - x) * perX;
         double nextY = dy == 0.0 ? Double.MAX_VALUE : (stepY > 0 ? y + 1 - fy : fy - y) * perY;
         double nextZ = dz == 0.0 ? Double.MAX_VALUE : (stepZ > 0 ? z + 1 - fz : fz - z) * perZ;
         int left = Math.abs(endX - x) + Math.abs(endY - y) + Math.abs(endZ - z);
         while (--left > 0) {
            if (nextX < nextY && nextX < nextZ) {
               x += stepX;
               nextX += perX;
            } else if (nextY < nextZ) {
               y += stepY;
               nextY += perY;
            } else {
               z += stepZ;
               nextZ += perZ;
            }

            if (this.solid(x, y, z)) {
               return false;
            }
         }

         return true;
      }

      private boolean solid(int x, int y, int z) {
         if (x >> 4 != this.sectionX || y >> 4 != this.sectionY || z >> 4 != this.sectionZ) {
            this.sectionX = x >> 4;
            this.sectionY = y >> 4;
            this.sectionZ = z >> 4;
            this.section = this.find();
         }

         return this.section != null && Boosts.opaque(this.section.method_12254(x & 15, y & 15, z & 15));
      }

      private class_2826 find() {
         int cx = this.sectionX - this.chunkX + CHUNKS / 2;
         int cz = this.sectionZ - this.chunkZ + CHUNKS / 2;
         if (cx < 0 || cz < 0 || cx >= CHUNKS || cz >= CHUNKS) {
            return null;
         }

         class_2826[] column = this.chunks[cx * CHUNKS + cz];
         if (column == null) {
            class_2818 chunk = this.world.method_8497(this.sectionX, this.sectionZ);
            column = chunk == null ? new class_2826[0] : chunk.method_12006();
            this.chunks[cx * CHUNKS + cz] = column;
         }

         int level = this.sectionY - this.bottom;
         class_2826 found = level < 0 || level >= column.length ? null : column[level];
         return found == null || found.method_38292() ? null : found;
      }
   }

}
