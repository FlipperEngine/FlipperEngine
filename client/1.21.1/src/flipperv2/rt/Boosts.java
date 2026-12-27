package flipperv2.rt;

import dev.lvstrng.FrTlean.boost.Batch;
import dev.lvstrng.FrTlean.boost.Boost;
import dev.lvstrng.FrTlean.boost.ItemQuads;
import java.util.function.Predicate;
import net.minecraft.class_1087;
import net.minecraft.class_1297;
import net.minecraft.class_1799;
import net.minecraft.class_1922;
import net.minecraft.class_1959;
import net.minecraft.class_2338;
import net.minecraft.class_2394;
import net.minecraft.class_2586;
import net.minecraft.class_2680;
import net.minecraft.class_2682;
import net.minecraft.class_2826;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_638;
import net.minecraft.class_6880;
import net.minecraft.class_757;
import net.minecraft.class_765;
import net.minecraft.class_777;
import net.minecraft.class_9779;
import org.joml.Matrix4f;

/** What FPS Boost has to do differently in each Minecraft version. This copy is for 1.21.1. */
public final class Boosts {
   private static final class_1922 NOWHERE = class_2682.field_12294;
   private static final Predicate<class_6880<class_1959>> FLOATS = biome -> biome.comp_349().method_24378().isPresent();

   private Boosts() {
   }

   public static void world(
      class_9779 counter, boolean outline, class_4184 camera, class_757 renderer, class_765 light, Matrix4f position, Matrix4f projection
   ) {
      ItemQuads.lens(projection);
      Boost.worldStart(position, projection);
      Batch.begin();
   }

   public static void worldEnd() {
      Batch.end();
   }

   /** Gives back what is only needed in a world. */
   public static void clear() {
      Batch.clear();
   }

   /** An item is about to be drawn with these matrices. */
   public static void item(class_1087 model, class_1799 stack, int light, int overlay, class_4587 matrices) {
      ItemQuads.look(matrices.method_23760().method_23761());
   }

   public static void corners(Object quad, float[] out) {
      int[] data = ((class_777)quad).method_3357();
      int step = data.length / 4;
      for (int i = 0; i < 4; i++) {
         out[i * 3] = Float.intBitsToFloat(data[i * step]);
         out[i * 3 + 1] = Float.intBitsToFloat(data[i * step + 1]);
         out[i * 3 + 2] = Float.intBitsToFloat(data[i * step + 2]);
      }
   }

   public static boolean opaque(class_2680 state) {
      return state.method_26216(NOWHERE, class_2338.field_10980);
   }

   /** Blocks with a model of their own that only this version has. */
   public static boolean newBlocks(class_2586 block) {
      return false;
   }

   public static boolean gliding(class_1297 entity) {
      return false;
   }

   /** Whether a biome of this chunk section has particles in the air. */
   public static boolean floats(class_2826 section) {
      return section.method_38294().method_19526(FLOATS);
   }

   /** One chance for a particle in the air, as the game does it. */
   public static void floating(class_638 world, class_2338 pos) {
      world.method_23753(pos).comp_349().method_24378().ifPresent(air -> {
         if (air.method_24370(world.field_9229)) {
            particle(
               world,
               air.method_24369(),
               pos.method_10263() + world.field_9229.method_43058(),
               pos.method_10264() + world.field_9229.method_43058(),
               pos.method_10260() + world.field_9229.method_43058()
            );
         }
      });
   }

   public static void particle(class_638 world, class_2394 effect, double x, double y, double z) {
      world.method_8406(effect, x, y, z, 0.0, 0.0, 0.0);
   }

   private static net.minecraft.class_4597.class_4598 skyBuffers;

   private static net.minecraft.class_4597.class_4598 skyBuffers() {
      if (skyBuffers == null) {
         skyBuffers = net.minecraft.class_4597.method_22991(new net.minecraft.class_9799(1 << 18));
      }

      return skyBuffers;
   }

   private static final java.lang.invoke.MethodHandle RED = haze("field_4034");
   private static final java.lang.invoke.MethodHandle GREEN = haze("field_4033");
   private static final java.lang.invoke.MethodHandle BLUE = haze("field_4032");

   private static java.lang.invoke.MethodHandle haze(String field) {
      return Bridge.mh(Boosts.class, 3, "net/minecraft/class_758", field, "F", "(F)V");
   }

   /** The sky is drawn, and nothing in front of it yet. */
   public static void sky() {
      if (!SkyRoom.open()) {
         return;
      }

      com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
      // The sky has no haze of its own; what comes after it sets its own again.
      net.minecraft.class_758.method_23792();
      SkyRoom.draw(skyBuffers());
   }

   /** The game knows the colour of the haze for this frame. */
   public static void haze() {
      int rgb = SkyRoom.haze();
      if (rgb < 0) {
         return;
      }

      float red = (rgb >> 16 & 0xFF) / 255.0F;
      float green = (rgb >> 8 & 0xFF) / 255.0F;
      float blue = (rgb & 0xFF) / 255.0F;

      try {
         RED.invokeExact(red);
         GREEN.invokeExact(green);
         BLUE.invokeExact(blue);
         com.mojang.blaze3d.systems.RenderSystem.clearColor(red, green, blue, 0.0F);
      } catch (Throwable error) {
         SkyRoom.failed(error);
      }
   }

   /** Whether one can see through a block in colour, like ice and stained glass. */
   public static boolean tinted(class_2680 state) {
      return net.minecraft.class_4696.method_23679(state) == net.minecraft.class_1921.method_23583();
   }

   private static final java.lang.invoke.MethodHandle BUFFER = Bridge.mh(
      Boosts.class, 4, "net/minecraft/class_9810", "method_60903",
      "(Ljava/util/Map;Lnet/minecraft/class_750;Lnet/minecraft/class_1921;)Lnet/minecraft/class_287;",
      "(Ljava/lang/Object;Ljava/util/Map;Lnet/minecraft/class_750;Lnet/minecraft/class_1921;)Lnet/minecraft/class_287;"
   );

   /** Where the game collects the faces of blocks like this one while it builds a piece of the world. */
   public static net.minecraft.class_4588 buffer(Object builder, java.util.Map<?, ?> buffers, net.minecraft.class_750 storage, class_2680 state) throws Throwable {
      return (net.minecraft.class_287)BUFFER.invokeExact(builder, (java.util.Map)buffers, storage, net.minecraft.class_4696.method_23679(state));
   }

   /** The face a block shows to one side, or null if it has none that ends there. */
   public static class_777 face(class_2680 state, net.minecraft.class_2350 side, net.minecraft.class_5819 random) {
      random.method_43052(42L);
      java.util.List<class_777> quads = net.minecraft.class_310.method_1551().method_1541().method_3349(state).method_4707(state, side, random);
      return quads.isEmpty() ? null : quads.get(0);
   }

   public static net.minecraft.class_1058 sprite(class_2680 state, class_777 quad) {
      return quad == null ? net.minecraft.class_310.method_1551().method_1541().method_3349(state).method_4711() : quad.method_35788();
   }

   public static int tint(class_777 quad) {
      return quad == null ? -1 : quad.method_3359();
   }
}
