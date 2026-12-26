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
}
