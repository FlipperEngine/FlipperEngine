package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Bridge;
import flipperv2.rt.Mc;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2338;
import net.minecraft.class_4184;
import net.minecraft.class_703;
import net.minecraft.class_761;
import net.minecraft.class_846;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

/**
 * Draws only what the screen of this very frame can show. The game widens its view so that it need not look again at every
 * small turn, and older versions draw every particle, also those behind the player's back. The view here is worked out new
 * for each frame, with the same camera the picture is made with, so turning around can never show a gap.
 * Players and other entities are not touched: the game already asks for each of them in every frame.
 */
public final class View {
   private static final FrustumIntersection SHOWN = new FrustumIntersection();
   private static final Matrix4f CAMERA = new Matrix4f();
   /** The pieces of the world the game picked for this frame, while its own list holds only those in view. */
   private static final ObjectArrayList<class_846.class_851> PICKED = new ObjectArrayList<>();
   private static final MethodHandle PIECES = Bridge.mh(
      View.class, 0, "net/minecraft/class_761", "field_45616", "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
      "(Lnet/minecraft/class_761;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"
   );
   /** Kept free around everything, in blocks. */
   private static final double ROOM = 1.0;
   private static ObjectArrayList<class_846.class_851> cut;
   private static boolean ready;
   private static double x;
   private static double y;
   private static double z;

   private View() {
   }

   /** The world is about to be drawn with these two. */
   static void frame(Matrix4f turn, Matrix4f lens) {
      end();
      class_243 eye = Mc.camPos(FrTlean.mc.field_1773.method_19418());
      x = eye.field_1352;
      y = eye.field_1351;
      z = eye.field_1350;
      SHOWN.set(CAMERA.set(lens).mul(turn), false);
      ready = CAMERA.isFinite();
   }

   private static boolean outside(double x0, double y0, double z0, double x1, double y1, double z1) {
      return !SHOWN.testAab(
         (float)(x0 - ROOM - x), (float)(y0 - ROOM - y), (float)(z0 - ROOM - z), (float)(x1 + ROOM - x), (float)(y1 + ROOM - y), (float)(z1 + ROOM - z)
      );
   }

   /** A chest, a sign and the like, with the room it needs when it is open. */
   static boolean misses(double x0, double y0, double z0, double x1, double y1, double z1) {
      return ready && outside(x0, y0, z0, x1, y1, z1);
   }

   static boolean misses(class_703 particle) {
      if (!ready) {
         return false;
      }

      class_238 box = particle.method_3064();
      double more = particle.method_3064().method_995() * 2.0 + 1.0;
      return outside(
         box.field_1323 - more, box.field_1322 - more, box.field_1321 - more, box.field_1320 + more, box.field_1325 + more, box.field_1324 + more
      );
   }

   /** The game has picked the pieces of the world for this frame and sent new ones to be built. From here on it only draws. */
   @SuppressWarnings("unchecked")
   static void cut(class_761 renderer) throws Throwable {
      if (!ready || cut != null) {
         return;
      }

      ObjectArrayList<class_846.class_851> all = (ObjectArrayList<class_846.class_851>)(ObjectArrayList<?>)PIECES.invokeExact(renderer);
      int size = all.size();
      int kept = 0;
      for (int i = 0; i < size; i++) {
         class_846.class_851 piece = all.get(i);
         class_2338 at = piece.method_3670();
         int px = at.method_10263();
         int py = at.method_10264();
         int pz = at.method_10260();
         if (!outside(px, py, pz, px + 16, py + 16, pz + 16)) {
            if (kept++ != i) {
               if (PICKED.isEmpty()) {
                  PICKED.addAll(all);
               }

               all.set(kept - 1, piece);
            }
         }
      }

      if (kept < size) {
         if (PICKED.isEmpty()) {
            PICKED.addAll(all);
         }

         all.size(kept);
         cut = all;
      }
   }

   /** Gives the game its own list back before it looks at it again. */
   static void end() {
      if (cut != null) {
         cut.clear();
         cut.addAll(PICKED);
         cut = null;
      }

      PICKED.clear();
      ready = false;
   }
}
