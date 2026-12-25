package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Boosts;
import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_1531;
import net.minecraft.class_1542;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2388;
import net.minecraft.class_2394;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_3610;
import net.minecraft.class_5819;
import net.minecraft.class_638;
import net.minecraft.class_746;

/** Twenty times a second the game thinks about everything around the player, all in one frame. This makes that frame shorter. */
public final class Ticks {
   private static final MethodHandle ITEM_AGE = Bridge.mh(
      Ticks.class, 0, "net/minecraft/class_1542", "field_7204", "I", "(Lnet/minecraft/class_1542;)I"
   );
   private static final MethodHandle SET_ITEM_AGE = Bridge.mh(
      Ticks.class, 1, "net/minecraft/class_1542", "field_7204", "I", "(Lnet/minecraft/class_1542;I)V"
   );
   private static final MethodHandle MARKER = Bridge.mh(
      Ticks.class, 4, "net/minecraft/class_638", "method_35752", "()Lnet/minecraft/class_2248;", "(Lnet/minecraft/class_638;)Lnet/minecraft/class_2248;"
   );
   private static final MethodHandle DRIP = Bridge.mh(
      Ticks.class,
      4,
      "net/minecraft/class_638",
      "method_2938",
      "(Lnet/minecraft/class_2338;Lnet/minecraft/class_2680;Lnet/minecraft/class_2394;Z)V",
      "(Lnet/minecraft/class_638;Lnet/minecraft/class_2338;Lnet/minecraft/class_2680;Lnet/minecraft/class_2394;Z)V"
   );

   private Ticks() {
   }

   /** Called where the game lets one entity think. */
   public static void tick(class_1297 entity) {
      if (Boost.ticks) {
         Class<?> type = entity.getClass();
         if ((type == class_1542.class || type == class_1303.class) && rests(entity, type == class_1542.class)) {
            return;
         }
      }

      entity.method_5773();
   }

   /** Something that lies still is looked at every fourth tick, the same tick in which the game itself moves it, and less often far away. */
   private static boolean rests(class_1297 entity, boolean item) {
      if (!entity.method_24828() || entity.field_6012 < 20 || entity.method_5765() || entity.method_5782() || entity.method_5799() || entity.method_5771()) {
         return false;
      }

      class_243 speed = entity.method_18798();
      if (speed.field_1352 * speed.field_1352 + speed.field_1350 * speed.field_1350 > 1.0E-5 || Math.abs(speed.field_1351) > 0.2) {
         return false;
      }

      class_746 player = FrTlean.mc.field_1724;
      if (player == null) {
         return false;
      }

      double x = entity.method_23317() - player.method_23317();
      double y = entity.method_23318() - player.method_23318();
      double z = entity.method_23321() - player.method_23321();
      double far = x * x + y * y + z * z;
      if (!item && (far < 100.0 || entity.field_6012 % 20 == 1 || Boosts.gliding(entity))) {
         // Experience flies to a player who comes near.
         return false;
      }

      int every = far < 256.0 ? 4 : far < 1024.0 ? 8 : 20;
      if ((entity.field_6012 + entity.method_5628()) % every == 0) {
         return false;
      }

      if (item) {
         try {
            // Turning and bobbing go by this.
            int age = (int)ITEM_AGE.invokeExact((class_1542)entity);
            if (age != -32768) {
               SET_ITEM_AGE.invokeExact((class_1542)entity, age + 1);
            }
         } catch (Throwable error) {
            Boost.failed("ticks", error);
            return false;
         }
      }

      return true;
   }

   /** Armor stands look for minecarts to push in every tick. Only the server's answer counts, so the client need not look. */
   public static boolean noPush(class_1531 stand) {
      return Boost.ticks && FrTlean.mc.method_18854();
   }

   /**
    * Drips, smoke and sparkles: the game asks 1334 random places per tick whether they do something. Most of them are in
    * empty air or in biomes without particles in the air, and those are answered here at once.
    */
   public static boolean sparkle(class_638 world, int x, int y, int z) {
      if (!Boost.ticks) {
         return false;
      }

      try {
         class_5819 random = class_5819.method_43047();
         class_2248 marker = (class_2248)MARKER.invokeExact(world);
         class_2338.class_2339 pos = new class_2338.class_2339();
         Around around = new Around(world, x, y, z);
         for (int i = 0; i < 667; i++) {
            one(world, x, y, z, 16, random, marker, pos, around);
            one(world, x, y, z, 32, random, marker, pos, around);
         }

         return true;
      } catch (Throwable error) {
         Boost.failed("ticks", error);
         return false;
      }
   }

   private static void one(
      class_638 world, int cx, int cy, int cz, int radius, class_5819 random, class_2248 marker, class_2338.class_2339 pos, Around around
   ) throws Throwable {
      class_5819 dice = world.field_9229;
      int x = cx + dice.method_43048(radius) - dice.method_43048(radius);
      int y = cy + dice.method_43048(radius) - dice.method_43048(radius);
      int z = cz + dice.method_43048(radius) - dice.method_43048(radius);
      int at = around.index(x >> 4, y >> 4, z >> 4);
      class_2826 section = at < 0 ? null : around.sections[at];
      if (section == null) {
         return;
      }

      if (section.method_38292()) {
         if (around.floats[at]) {
            Boosts.floating(world, pos.method_10103(x, y, z));
         }

         return;
      }

      class_2680 state = section.method_12254(x & 15, y & 15, z & 15);
      pos.method_10103(x, y, z);
      if (!state.method_26215()) {
         state.method_26204().method_9496(state, world, pos, random);
         class_3610 fluid = state.method_26227();
         if (!fluid.method_15769()) {
            fluid.method_15768(world, pos, random);
            class_2394 drip = fluid.method_15766();
            if (drip != null && dice.method_43048(10) == 0) {
               boolean closed = state.method_26206(world, pos, class_2350.field_11033);
               class_2338 below = pos.method_10074();
               DRIP.invokeExact(world, below, world.method_8320(below), drip, closed);
            }
         }

         if (marker == state.method_26204()) {
            Boosts.particle(world, new class_2388(class_2398.field_35434, state), x + 0.5, y + 0.5, z + 0.5);
         }
      }

      if (around.floats[at] && !state.method_26234(world, pos)) {
         Boosts.floating(world, pos);
      }
   }

   /** The chunk sections within 32 blocks, fetched once per tick. */
   private static final class Around {
      private static final int WIDE = 5;
      final class_2826[] sections = new class_2826[WIDE * WIDE * WIDE];
      /** Whether particles float in the air there, like ash in the Nether. */
      final boolean[] floats = new boolean[WIDE * WIDE * WIDE];
      private final int x0;
      private final int y0;
      private final int z0;

      Around(class_638 world, int x, int y, int z) {
         this.x0 = x - 32 >> 4;
         this.y0 = y - 32 >> 4;
         this.z0 = z - 32 >> 4;
         int bottom = world.method_32891();
         for (int cx = 0; cx < WIDE; cx++) {
            for (int cz = 0; cz < WIDE; cz++) {
               class_2818 chunk = world.method_8497(this.x0 + cx, this.z0 + cz);
               class_2826[] column = chunk.method_12006();
               for (int cy = 0; cy < WIDE; cy++) {
                  int level = this.y0 + cy - bottom;
                  if (level >= 0 && level < column.length) {
                     int at = (cx * WIDE + cz) * WIDE + cy;
                     this.sections[at] = column[level];
                     this.floats[at] = column[level] != null && Boosts.floats(column[level]);
                  }
               }
            }
         }
      }

      int index(int sx, int sy, int sz) {
         int x = sx - this.x0;
         int y = sy - this.y0;
         int z = sz - this.z0;
         return x < 0 || y < 0 || z < 0 || x >= WIDE || y >= WIDE || z >= WIDE ? -1 : (x * WIDE + z) * WIDE + y;
      }
   }
}
