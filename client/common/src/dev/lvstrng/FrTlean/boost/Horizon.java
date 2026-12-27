package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Bridge;
import flipperv2.rt.Mc;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_4604;
import net.minecraft.class_638;
import net.minecraft.class_761;
import net.minecraft.class_846;

/**
 * Holds the frames the player asked for. While there are enough of them nothing is touched. When there are too few, the haze at the edge of the world
 * moves closer, slowly, and what lies completely inside it is not drawn. When the frames are back, so is the view.
 *
 * <p>Blocks keep their shape and nothing is built anew, so moving the edge costs nothing. Sodium looks at the same haze to decide what to draw.
 */
public final class Horizon {
   /** How long frames are counted before anything is decided. */
   private static final double WINDOW = 0.5;
   /** Seconds in a new world until its chunks are there and the frames mean something. */
   private static final double ARRIVE = 4.0;
   /** Seconds a view that turned out too far is not tried again. */
   private static final double WARY = 20.0;
   /** Seconds without another try when a closer view did not help, because something else is slow. */
   private static final double USELESS = 60.0;
   private static final double SECOND = 1.0E9;
   private static final MethodHandle PIECES = Bridge.mh(
      Horizon.class, 0, "net/minecraft/class_761", "field_45616", "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
      "(Lnet/minecraft/class_761;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"
   );
   /** The pieces of the world the game picked, while its own list holds only those in front of the haze. */
   private static final ObjectArrayList<class_846.class_851> PICKED = new ObjectArrayList<>();
   private static ObjectArrayList<class_846.class_851> cut;

   private static boolean wanted;
   private static boolean broken;
   private static int target;
   private static float nearest;

   /** Where the haze is closed, in blocks, and where it is going. */
   private static float edge;
   private static float goal;
   private static float full;
   /** Whether this frame is drawn with a closer edge. */
   private static boolean closer;
   private static class_638 world;
   private static long last;
   private static double counted;
   private static int frames;
   private static double clock;
   private static double quiet;
   private static float tooFar;
   private static double tooFarUntil;
   private static double before;
   private static double bottom;

   private Horizon() {
   }

   public static void use(boolean on, int fps, int chunks) {
      wanted = on && !broken;
      target = fps;
      nearest = chunks * 16.0F;
   }

   /** The world is about to be drawn. */
   public static void frame() {
      end();
      Things.frame();
      class_310 mc = FrTlean.mc;
      long now = System.nanoTime();
      double passed = (now - last) / SECOND;
      last = now;
      float view = mc.field_1773.method_3193();
      if (!wanted || Shaders.on() || view <= nearest) {
         closer = false;
         edge = goal = full = view;
         world = null;
         return;
      }

      if (world != mc.field_1687 || full != view) {
         world = mc.field_1687;
         edge = goal = full = view;
         tooFarUntil = 0.0;
         clock = 0.0;
         quiet = ARRIVE;
         counted = 0.0;
         frames = 0;
      }

      if (passed > 1.0) {
         // The window was away or the computer slept. That says nothing about the frames.
         counted = 0.0;
         frames = 0;
         return;
      }

      clock += passed;
      if (mc.field_1755 == null) {
         counted += passed;
         frames++;
         if (counted >= WINDOW) {
            decide(frames / counted);
            counted = 0.0;
            frames = 0;
         }
      }

      edge += (goal - edge) * (float)(1.0 - Math.exp(-passed * 1.6));
      if (goal >= full && edge > full - 1.0F) {
         edge = full;
      }

      closer = edge < full;
   }

   private static void decide(double fps) {
      if (clock < quiet) {
         return;
      }

      if (fps < target * 0.95) {
         if (goal >= full) {
            before = fps;
            bottom = 0.0;
         } else if (goal <= nearest) {
            bottom += WINDOW;
            if (bottom >= 3.0 && fps < before * 1.08) {
               goal = full;
               quiet = clock + USELESS;
            }

            return;
         } else {
            tooFar = goal;
            tooFarUntil = clock + WARY;
         }

         goal = Math.max(nearest, goal * (float)Math.max(0.75, fps / target));
      } else if (goal < full && fps > target * 1.15) {
         float next = Math.min(full, goal * 1.06F);
         if (clock >= tooFarUntil || next < tooFar) {
            goal = next;
         }
      }
   }

   /** How far the haze lets one see, if the game itself would say so much. In thick air the game halves it. */
   public static float reach(Object camera, Object kind, float own, boolean thick, float delta) {
      return closer ? Math.min(own, thick ? edge * 2.0F : edge) : own;
   }

   /** Where the haze is closed. */
   public static float end(float own) {
      return closer ? Math.min(own, edge) : own;
   }

   /** Where the haze begins: a closer edge is softer than the one of the game. */
   public static float start(float own) {
      return closer ? Math.min(own, edge * 0.6F) : own;
   }

   /** The game's own answer to whether an entity is drawn, and then ours. Players are always left to the game. */
   public static boolean shows(boolean shown, class_1297 entity, class_4604 view, double x, double y, double z) {
      if (shown && Things.hides(entity, x, y, z)) {
         return false;
      }

      if (!shown || !closer || entity instanceof class_1657) {
         return shown;
      }

      double dx = entity.method_23317() - x;
      double dz = entity.method_23321() - z;
      double far = edge + 4.0;
      return dx * dx + dz * dz < far * far || entity.method_5851();
   }

   /** The game has picked the pieces of the world for this frame and sent new ones to be built. From here on it only draws. */
   @SuppressWarnings("unchecked")
   public static void pieces(class_761 renderer) {
      if (!closer || cut != null) {
         return;
      }

      try {
         ObjectArrayList<class_846.class_851> all = (ObjectArrayList<class_846.class_851>)(ObjectArrayList<?>)PIECES.invokeExact(renderer);
         class_243 eye = Mc.camPos(FrTlean.mc.field_1773.method_19418());
         PICKED.addAll(all);
         all.clear();
         cut = all;
         for (class_846.class_851 piece : PICKED) {
            class_2338 at = piece.method_3670();
            double dx = Math.max(0.0, Math.max(at.method_10263() - eye.field_1352, eye.field_1352 - at.method_10263() - 16.0));
            double dz = Math.max(0.0, Math.max(at.method_10260() - eye.field_1350, eye.field_1350 - at.method_10260() - 16.0));
            if (dx * dx + dz * dz < (double)edge * edge) {
               all.add(piece);
            }
         }
      } catch (Throwable error) {
         end();
         broken = true;
         wanted = false;
         System.err.println("[FlipperEngineV2] Smart Distance switched off");
         error.printStackTrace();
      }
   }

   /** Gives the game its own list back before it looks at it again. */
   public static void end() {
      if (cut != null) {
         cut.clear();
         cut.addAll(PICKED);
         cut = null;
      }

      PICKED.clear();
   }
}
