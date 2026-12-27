package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Boosts;
import flipperv2.rt.Bridge;
import flipperv2.rt.Mc;
import java.lang.invoke.MethodHandle;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import net.minecraft.class_1058;
import net.minecraft.class_1920;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2464;
import net.minecraft.class_2488;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_4076;
import net.minecraft.class_4588;
import net.minecraft.class_5819;
import net.minecraft.class_638;
import net.minecraft.class_750;
import net.minecraft.class_761;
import net.minecraft.class_777;

/**
 * Ground far away is built out of big blocks: four by four by four blocks become one, as high as the
 * ground in it and with one texture over all of it. Plants, fences, torches and the like are left out. That is a small part of the faces,
 * both to build and to draw. What hides what is still worked out from the real blocks, and water and ice stay as they are.
 *
 * The pieces of the world are built on other threads, so all they know of the player is {@link Zone}, which never changes once it is made.
 */
public final class Far {
   private static final int SIZE = 4;
   private static final int CELLS = 16 / SIZE;
   /** With this many blocks a layer counts. One side of a big block has as many, so what covers its side fully also makes the big block there as high. */
   private static final int ENOUGH = SIZE;
   /** The player walks this many chunks before the border follows, so that going back and forth builds nothing. */
   private static final int SLACK = 2;
   private static final class_2350[] SIDES = class_2350.values();
   private static final ThreadLocal<Job> JOB = new ThreadLocal<>();
   private static volatile Zone zone = new Zone(0, 0, 0);
   /** In chunks, 0 while it is off. */
   static int range;

   private static final String SODIUM = "net/caffeinemc/mods/sodium/client/render/chunk/";
   private static final String BUFFERS = SODIUM + "compile/ChunkBuildBuffers";
   private static final String MATERIAL = SODIUM + "terrain/material/Material";
   private static final String COLLECTOR = SODIUM + "translucent_sorting/TranslucentGeometryCollector";

   private Far() {
   }

   /** Everything outside the circle around this chunk is far. */
   private record Zone(int x, int z, int range) {
      boolean far(int cx, int cz) {
         long dx = cx - this.x;
         long dz = cz - this.z;
         return this.range > 0 && dx * dx + dz * dz > (long)this.range * this.range;
      }
   }

   /** Where the faces of one kind of block go. */
   private interface Sink {
      class_4588 to(class_2680 state) throws Throwable;
   }

   private static final class Job {
      private final class_1920 world;
      private final int x;
      private final int y;
      private final int z;
      private Object builder;
      private class_750 storage;

      private Job(class_1920 world, int x, int y, int z) {
         this.world = world;
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }

   /** Follows the player and has everything built again that became far or near. */
   static void follow() {
      Zone old = zone;
      class_638 world = FrTlean.mc.field_1687;
      if (world == null || FrTlean.mc.field_1724 == null || FrTlean.mc.field_1769 == null) {
         return;
      }

      int wanted = Shaders.on() ? 0 : range;
      class_243 eye = Mc.camPos(FrTlean.mc.field_1773.method_19418());
      int x = (int)Math.floor(eye.field_1352) >> 4;
      int z = (int)Math.floor(eye.field_1350) >> 4;
      if (wanted == old.range && (wanted == 0 || Math.max(Math.abs(x - old.x), Math.abs(z - old.z)) < SLACK)) {
         return;
      }

      Zone now = new Zone(x, z, wanted);
      zone = now;
      int reach = FrTlean.mc.field_1690.method_38521() + SLACK + 1;
      class_761 renderer = FrTlean.mc.field_1769;

      for (int cx = x - reach; cx <= x + reach; cx++) {
         for (int cz = z - reach; cz <= z + reach; cz++) {
            if (old.far(cx, cz) == now.far(cx, cz) || !world.method_2935().method_12123(cx, cz)) {
               continue;
            }

            class_2818 chunk = world.method_8497(cx, cz);
            class_2826[] parts = chunk.method_12006();

            for (int i = 0; i < parts.length; i++) {
               if (!parts[i].method_38292()) {
                  renderer.method_8571(cx, chunk.method_31604(i), cz);
               }
            }
         }
      }
   }

   private static boolean begin(class_1920 world, int x, int y, int z) {
      if (!zone.far(x >> 4, z >> 4)) {
         JOB.remove();
         return false;
      }

      JOB.set(new Job(world, x, y, z));
      return true;
   }

   public static void end() {
      JOB.remove();
   }

   /** The game starts to build a piece of the world. */
   public static void begin(Object builder, class_4076 at, net.minecraft.class_853 world, net.minecraft.class_8251 order, class_750 storage) {
      if (begin(world, at.method_19527(), at.method_19528(), at.method_19529())) {
         Job job = JOB.get();
         job.builder = builder;
         job.storage = storage;
      }
   }

   /** How a block is drawn. Far away, one by one, only what can be seen through in colour. */
   public static class_2464 kind(class_2680 state) {
      return JOB.get() == null || Boosts.tinted(state) ? state.method_26217() : class_2464.field_11455;
   }

   /** The game has gone through all blocks and is about to pack what it has. */
   public static Set<?> pack(Map<Object, Object> buffers) {
      Job job = JOB.get();
      if (job != null) {
         build(job, state -> Boosts.buffer(job.builder, buffers, job.storage, state));
      }

      return buffers.entrySet();
   }

   /** The same for Sodium, which gets ready to build a piece of the world here. */
   public static void sodium(Object task, Object renderer, Object buffers, Object slice, Object collector) throws Throwable {
      Sodium.PREPARE.invokeExact(renderer, buffers, slice, collector);

      Object piece = Sodium.PIECE.invokeExact(task);
      if (begin((class_1920)slice, (int)Sodium.X.invokeExact(piece), (int)Sodium.Y.invokeExact(piece), (int)Sodium.Z.invokeExact(piece))) {
         build(JOB.get(), state -> {
            Object material = Sodium.MATERIAL_OF.invokeExact(state);
            return (class_4588)Sodium.WRITER.invokeExact((Object)Sodium.MODEL.invokeExact(buffers, material), material, collector);
         });
      }
   }

   private static final class Sodium {
      private static final MethodHandle PREPARE = Bridge.mh(
         Far.class, 4, SODIUM + "compile/pipeline/BlockRenderer", "prepare",
         "(L" + BUFFERS + ";Lnet/caffeinemc/mods/sodium/client/world/LevelSlice;L" + COLLECTOR + ";)V",
         "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V"
      );
      private static final MethodHandle PIECE = Bridge.mh(
         Far.class, 0, SODIUM + "compile/tasks/ChunkBuilderTask", "render", "L" + SODIUM + "RenderSection;", "(Ljava/lang/Object;)Ljava/lang/Object;"
      );
      private static final MethodHandle X = origin("getOriginX");
      private static final MethodHandle Y = origin("getOriginY");
      private static final MethodHandle Z = origin("getOriginZ");
      private static final MethodHandle MATERIAL_OF = Bridge.mh(
         Far.class, 5, SODIUM + "terrain/material/DefaultMaterials", "forBlockState", "(Lnet/minecraft/class_2680;)L" + MATERIAL + ";",
         "(Lnet/minecraft/class_2680;)Ljava/lang/Object;"
      );
      private static final MethodHandle MODEL = Bridge.mh(
         Far.class, 4, BUFFERS, "get", "(L" + MATERIAL + ";)L" + SODIUM + "compile/buffers/ChunkModelBuilder;",
         "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
      );
      private static final MethodHandle WRITER = Bridge.mh(
         Far.class, 4, SODIUM + "compile/buffers/ChunkModelBuilder", "asFallbackVertexConsumer",
         "(L" + MATERIAL + ";L" + COLLECTOR + ";)Lnet/minecraft/class_4588;",
         "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Lnet/minecraft/class_4588;"
      );

      private static MethodHandle origin(String name) {
         return Bridge.mh(Far.class, 4, SODIUM + "RenderSection", name, "()I", "(Ljava/lang/Object;)I");
      }
   }

   private static void build(Job job, Sink sink) {
      try {
         new Shape(job).draw(sink);
      } catch (Throwable error) {
         Boost.failed("far", error);
      }
   }

   /** Whether it fills its whole block, so that it can stand for its neighbours. */
   private static boolean counts(class_2680 state, class_1920 world, class_2338 at) {
      return !state.method_26215() && state.method_26217() == class_2464.field_11458 && !Boosts.tinted(state) && state.method_26234(world, at);
   }

   /** One piece of the world in big blocks. */
   private static final class Shape {
      private final Job job;
      private final class_1920 world;
      private final class_2338.class_2339 at = new class_2338.class_2339();
      private final class_2680[] blocks = new class_2680[16 * 16 * 16];
      private final class_2680[] cells = new class_2680[CELLS * CELLS * CELLS];
      private final int[] tall = new int[CELLS * CELLS * CELLS];
      private final class_2680[] votes = new class_2680[SIZE * SIZE];
      private final int[] counts = new int[SIZE * SIZE];
      private final class_5819 random = class_5819.method_43047();

      private Shape(Job job) {
         this.job = job;
         this.world = job.world;
      }

      private class_2338 at(int x, int y, int z) {
         return this.at.method_10103(this.job.x + x, this.job.y + y, this.job.z + z);
      }

      private static int cell(int x, int y, int z) {
         return (y * CELLS + z) * CELLS + x;
      }

      private void draw(Sink sink) throws Throwable {
         boolean any = false;

         for (int i = 0; i < this.blocks.length; i++) {
            class_2338 place = this.at(i & 15, i >> 8, i >> 4 & 15);
            class_2680 state = this.world.method_8320(place);
            if (counts(state, this.world, place)) {
               this.blocks[i] = state;
               any = true;
            }
         }

         if (!any) {
            return;
         }

         for (int y = 0; y < CELLS; y++) {
            for (int z = 0; z < CELLS; z++) {
               for (int x = 0; x < CELLS; x++) {
                  int tall = this.height(x, y, z);
                  if (tall > 0) {
                     this.tall[cell(x, y, z)] = tall;
                     this.cells[cell(x, y, z)] = this.look(x, y * SIZE + tall - 1, z);
                  }
               }
            }
         }

         for (int y = 0; y < CELLS; y++) {
            for (int z = 0; z < CELLS; z++) {
               for (int x = 0; x < CELLS; x++) {
                  class_2680 state = this.cells[cell(x, y, z)];
                  if (state != null) {
                     for (class_2350 side : SIDES) {
                        int from = this.covered(state, x, y, z, side);
                        if (from < this.tall[cell(x, y, z)]) {
                           this.face(sink, state, x, y, z, side, from);
                        }
                     }
                  }
               }
            }
         }
      }

      /** How many layers of it there are, up to the highest that is more than a few blocks. */
      private int height(int x, int y, int z) {
         for (int dy = SIZE - 1; dy >= 0; dy--) {
            int here = 0;

            for (int i = 0; i < SIZE * SIZE; i++) {
               if (this.block(x * SIZE + i % SIZE, y * SIZE + dy, z * SIZE + i / SIZE) != null && ++here == ENOUGH) {
                  return dy + 1;
               }
            }
         }

         return 0;
      }

      private class_2680 block(int x, int y, int z) {
         return this.blocks[(y << 4 | z) << 4 | x];
      }

      /** The block there is most of in its highest layer. */
      private class_2680 look(int x, int h, int z) {
         Arrays.fill(this.votes, null);
         Arrays.fill(this.counts, 0);
         int best = 0;

         for (int i = 0; i < SIZE * SIZE; i++) {
            int bx = x * SIZE + i % SIZE;
            int bz = z * SIZE + i / SIZE;
            class_2680 state = this.block(bx, h, bz);
            if (state == null) {
               continue;
            }

            if (this.world.method_8320(this.at(bx, h + 1, bz)).method_26204() instanceof class_2488) {
               state = class_2246.field_10491.method_9564();
            }

            for (int k = 0; k <= i; k++) {
               if (this.votes[k] == null || this.votes[k] == state) {
                  this.votes[k] = state;
                  if (++this.counts[k] > this.counts[best]) {
                     best = k;
                  }

                  break;
               }
            }
         }

         return this.votes[best];
      }

      /** How many layers of a side cannot be seen, counted from below. */
      private int covered(class_2680 state, int x, int y, int z, class_2350 side) {
         int tall = this.tall[cell(x, y, z)];
         boolean upward = side == class_2350.field_11036;
         if (upward && tall < SIZE) {
            return 0;
         }

         int nx = x + side.method_10148();
         int ny = y + side.method_10164();
         int nz = z + side.method_10165();
         if ((nx | ny | nz) >= 0 && nx < CELLS && ny < CELLS && nz < CELLS) {
            int cell = cell(nx, ny, nz);
            class_2680 next = this.cells[cell];
            if (next == null || next != state && !Boosts.opaque(next)) {
               return 0;
            } else if (upward) {
               return SIZE;
            } else {
               return side == class_2350.field_11033 ? this.tall[cell] == SIZE ? SIZE : 0 : this.tall[cell];
            }
         }

         // The piece next to it may be near and show the real blocks, so only real blocks can cover here.
         int count = side.method_10164() == 0 ? SIZE * tall : SIZE * SIZE;

         for (int i = 0; i < count; i++) {
            if (!Boosts.opaque(this.world.method_8320(this.before(x, y, z, side, i, 1)))) {
               return 0;
            }
         }

         return SIZE;
      }

      /** One of the blocks in front of a side of a big block, for sides that stand up counted from below. */
      private class_2338 before(int x, int y, int z, class_2350 side, int i, int steps) {
         int a = i % SIZE;
         int b = i / SIZE;
         int bx = x * SIZE;
         int by = y * SIZE;
         int bz = z * SIZE;

         return switch (side) {
            case field_11036 -> this.at(bx + a, by + this.tall[cell(x, y, z)] - 1 + steps, bz + b);
            case field_11033 -> this.at(bx + a, by - steps, bz + b);
            case field_11043 -> this.at(bx + a, by + b, bz - steps);
            case field_11035 -> this.at(bx + a, by + b, bz + SIZE - 1 + steps);
            case field_11039 -> this.at(bx - steps, by + b, bz + a);
            default -> this.at(bx + SIZE - 1 + steps, by + b, bz + a);
         };
      }

      private int light(int x, int y, int z, class_2350 side) {
         for (int steps = 1; steps <= 2; steps++) {
            int sky = 0;
            int block = 0;

            for (int i = 0; i < SIZE * SIZE; i++) {
               int light = class_761.method_23794(this.world, this.before(x, y, z, side, i, steps));
               sky = Math.max(sky, light >>> 16);
               block = Math.max(block, light & 0xFFFF);
            }

            if (sky + block > 0) {
               return sky << 16 | block;
            }
         }

         return 0;
      }

      private void face(Sink sink, class_2680 state, int x, int y, int z, class_2350 side, int from) throws Throwable {
         class_777 quad = Boosts.face(state, side, this.random);
         class_1058 sprite = Boosts.sprite(state, quad);
         int tint = Boosts.tint(quad);
         int light = this.light(x, y, z, side);
         class_2338 middle = this.at(x * SIZE + 1, y * SIZE + 1, z * SIZE + 1);
         int color = tint < 0 ? 0xFFFFFF : FrTlean.mc.method_1505().method_1697(state, this.world, middle, tint);
         float shade = this.world.method_24852(side, true);
         int red = Math.round((color >> 16 & 0xFF) * shade);
         int green = Math.round((color >> 8 & 0xFF) * shade);
         int blue = Math.round((color & 0xFF) * shade);
         class_4588 out = sink.to(state);
         int tall = this.tall[cell(x, y, z)];
         float top = sprite.method_4593();
         float bottom = side.method_10164() != 0 ? sprite.method_4575() : top + (sprite.method_4575() - top) * (tall - from) / SIZE;

         for (int i = 0; i < 4; i++) {
            // Seen from the front: top left, bottom left, bottom right, top right.
            int right = i >> 1;
            int up = i == 0 || i == 3 ? 1 : 0;
            float px = x * SIZE;
            float py = y * SIZE;
            float pz = z * SIZE;
            switch (side) {
               case field_11036 -> {
                  px += right * SIZE;
                  py += tall;
                  pz += (1 - up) * SIZE;
               }
               case field_11033 -> {
                  px += right * SIZE;
                  pz += up * SIZE;
               }
               case field_11043 -> {
                  px += (1 - right) * SIZE;
                  py += up == 1 ? tall : from;
               }
               case field_11035 -> {
                  px += right * SIZE;
                  py += up == 1 ? tall : from;
                  pz += SIZE;
               }
               case field_11039 -> {
                  py += up == 1 ? tall : from;
                  pz += right * SIZE;
               }
               default -> {
                  px += SIZE;
                  py += up == 1 ? tall : from;
                  pz += (1 - right) * SIZE;
               }
            }

            out.method_22912(px, py, pz)
               .method_1336(red, green, blue, 255)
               .method_22913(right == 0 ? sprite.method_4594() : sprite.method_4577(), up == 1 ? top : bottom)
               .method_60803(light)
               .method_22914(side.method_10148(), side.method_10164(), side.method_10165());
         }
      }
   }
}
