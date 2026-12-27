package flipperv2.rt;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import dev.lvstrng.FrTlean.boost.Boost;
import dev.lvstrng.FrTlean.boost.ItemQuads;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.class_11595;
import net.minecraft.class_11597;
import net.minecraft.class_12206;
import net.minecraft.class_1297;
import net.minecraft.class_1921;
import net.minecraft.class_1959;
import net.minecraft.class_2338;
import net.minecraft.class_2394;
import net.minecraft.class_2586;
import net.minecraft.class_2680;
import net.minecraft.class_2826;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_4722;
import net.minecraft.class_4761;
import net.minecraft.class_638;
import net.minecraft.class_6880;
import net.minecraft.class_777;
import net.minecraft.class_811;
import net.minecraft.class_9779;
import net.minecraft.class_9922;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

/** What FPS Boost has to do differently in each Minecraft version. This copy is for 1.21.11. */
public final class Boosts {
   private static final Predicate<class_6880<class_1959>> FLOATS = biome -> biome.comp_349().method_75734().method_75667(class_12206.field_63750);

   private Boosts() {
   }

   public static void world(
      class_9922 allocator, class_9779 counter, boolean outline, class_4184 camera, Matrix4f position, Matrix4f other, Matrix4f projection
   ) {
      ItemQuads.lens(projection);
      Boost.worldStart(position, other);
   }

   public static void worldEnd() {
   }

   /** Gives back what is only needed in a world. */
   public static void clear() {
   }

   /** The faces of an item that is about to be drawn: only those that can be seen. */
   @SuppressWarnings("unchecked")
   public static List<class_777> item(
      class_811 where, class_4587 matrices, class_4597 buffers, int light, int overlay, int[] tints, List<class_777> quads, class_1921 layer
   ) {
      if (!Boost.items || !Boost.world || layer != class_4722.method_29382() && layer != class_4722.method_24074() && layer != class_4722.method_76545()) {
         return quads;
      }

      ItemQuads.look(matrices.method_23760().method_23761());
      return (List<class_777>)ItemQuads.cut(quads);
   }

   public static void corners(Object quad, float[] out) {
      for (int i = 0; i < 4; i++) {
         Vector3fc at = ((class_777)quad).method_76648(i);
         out[i * 3] = at.x();
         out[i * 3 + 1] = at.y();
         out[i * 3 + 2] = at.z();
      }
   }

   public static boolean opaque(class_2680 state) {
      return state.method_26216();
   }

   /** Blocks with a model of their own that only this version has. */
   public static boolean newBlocks(class_2586 block) {
      return block instanceof class_11597 || block instanceof class_11595;
   }

   public static boolean gliding(class_1297 entity) {
      return entity.method_66245();
   }

   /** Whether a biome of this chunk section has particles in the air. */
   public static boolean floats(class_2826 section) {
      return section.method_38294().method_19526(FLOATS);
   }

   /** One chance for a particle in the air, as the game does it. */
   public static void floating(class_638 world, class_2338 pos) {
      for (class_4761 air : world.method_75728().method_75697(class_12206.field_63750, pos)) {
         if (air.method_24370(world.field_9229)) {
            particle(
               world,
               air.comp_4993(),
               pos.method_10263() + world.field_9229.method_43058(),
               pos.method_10264() + world.field_9229.method_43058(),
               pos.method_10260() + world.field_9229.method_43058()
            );
         }
      }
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

   /** The sky is drawn, and nothing in front of it yet. */
   public static void sky() {
      if (!SkyRoom.open()) {
         return;
      }

      // Here the game has already turned the world with the head, and our places are turned by themselves.
      org.joml.Matrix4fStack view = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
      view.pushMatrix();
      view.identity();

      try {
         SkyRoom.draw(skyBuffers());
      } finally {
         view.popMatrix();
      }
   }

   /** The game knows the colour of the haze for this frame. */
   public static org.joml.Vector4f haze(org.joml.Vector4f own) {
      int rgb = SkyRoom.haze();
      return rgb < 0 ? own : new org.joml.Vector4f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, own.w);
   }

   /** Whether one can see through a block in colour, like ice and stained glass. */
   public static boolean tinted(class_2680 state) {
      return net.minecraft.class_4696.method_23679(state) == net.minecraft.class_11515.field_60926;
   }

   private static final java.lang.invoke.MethodHandle BUFFER = Bridge.mh(
      Boosts.class, 4, "net/minecraft/class_9810", "method_60903",
      "(Ljava/util/Map;Lnet/minecraft/class_750;Lnet/minecraft/class_11515;)Lnet/minecraft/class_287;",
      "(Ljava/lang/Object;Ljava/util/Map;Lnet/minecraft/class_750;Lnet/minecraft/class_11515;)Lnet/minecraft/class_287;"
   );

   /** Where the game collects the faces of blocks like this one while it builds a piece of the world. */
   public static net.minecraft.class_4588 buffer(Object builder, java.util.Map<?, ?> buffers, net.minecraft.class_750 storage, class_2680 state) throws Throwable {
      return (net.minecraft.class_287)BUFFER.invokeExact(builder, (java.util.Map)buffers, storage, net.minecraft.class_4696.method_23679(state));
   }

   /** The face a block shows to one side, or null if it has none that ends there. */
   public static class_777 face(class_2680 state, net.minecraft.class_2350 side, net.minecraft.class_5819 random) {
      random.method_43052(42L);
      for (net.minecraft.class_10889 part : net.minecraft.class_310.method_1551().method_1541().method_3349(state).method_68512(random)) {
         List<class_777> quads = part.method_68509(side);
         if (!quads.isEmpty()) {
            return quads.get(0);
         }
      }

      return null;
   }

   public static net.minecraft.class_1058 sprite(class_2680 state, class_777 quad) {
      return quad == null ? net.minecraft.class_310.method_1551().method_1541().method_3349(state).method_68511() : quad.comp_3724();
   }

   public static int tint(class_777 quad) {
      return quad == null ? -1 : quad.comp_3722();
   }
}
