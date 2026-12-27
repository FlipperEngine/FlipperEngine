package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.FpsBoost;
import flipperv2.rt.Boosts;
import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1297;
import net.minecraft.class_2586;
import net.minecraft.class_2784;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_4604;
import net.minecraft.class_703;
import net.minecraft.class_761;
import org.joml.Matrix4f;

/**
 * The parts of FPS Boost that nobody should be able to see: the picture stays the same and the game does less to make it.
 * Everything here is called straight from game code, some of it thousands of times per frame.
 */
public final class Boost {
   /** What the FPS Boost module has switched on. Plain fields, because they are read for every entity and item. */
   public static boolean draws;
   public static boolean sight;
   public static boolean items;
   public static boolean ticks;
   public static boolean view;
   /** True while the world is drawn. Menus and the held item use other cameras. */
   public static boolean world;

   private static final boolean BATCHED = mod("immediatelyfast");
   private static final boolean CULLED = mod("entityculling");
   private static final boolean KRYPTON = mod("krypton");
   private static final Set<String> broken = new HashSet<>();
   private static final MethodHandle DARKNESS = Bridge.mh(
      Boost.class, 0, "net/minecraft/class_329", "field_2013", "F", "(Lnet/minecraft/class_329;)F"
   );

   private static boolean wire;
   private static boolean memory;
   private static boolean flipping;
   private static boolean glowing;
   private static long polled;

   private Boost() {
   }

   private static boolean mod(String id) {
      return FabricLoader.getInstance().isModLoaded(id);
   }

   /** What the player wants. Another mod that already does one of these keeps the job. */
   public static void use(boolean drawing, boolean hidden, boolean ticking, boolean together, boolean clean, boolean looking, boolean ground, int far) {
      items = drawing && !broken.contains("items");
      draws = drawing && !BATCHED && !broken.contains("draws");
      sight = hidden && !CULLED && !broken.contains("sight") && !Shaders.on();
      ticks = ticking && !broken.contains("ticks");
      memory = clean && !broken.contains("memory");
      view = looking && !broken.contains("view") && !Shaders.on();
      Ground.on = ground;
      Far.range = broken.contains("far") ? 0 : far;
      if (FrTlean.mc.method_18854()) {
         Far.follow();
      }

      wire = together && !KRYPTON && !broken.contains("wire");
   }

   /** Runs every client tick, also in menus. */
   public static void tick(boolean playing) {
      Wire.use(wire);
      Far.follow();
      Leftovers.tick(playing, memory);
      if (!sight || !playing) {
         Sight.stop();
      }

      if (!playing) {
         ItemQuads.clear();
         Ground.clear();
         Boosts.clear();
      }
   }

   /** The game's own answer to whether an entity is drawn, and then ours. */
   public static boolean show(boolean shown, class_1297 entity, class_4604 view, double x, double y, double z) {
      if (!shown || !FpsBoost.allowEntity(entity, x, y, z)) {
         return false;
      }

      return !sight || !Sight.hides(entity, x, y, z);
   }

   public static boolean hides(class_1297 entity, class_4604 view, double x, double y, double z) {
      return sight && Sight.stillHides(entity, x, y, z);
   }

   public static boolean hides(class_2586 block) {
      return (sight || view) && Sight.hides(block);
   }

   /** Asked for every particle before it is turned towards the camera. */
   public static boolean hides(class_703 particle) {
      return view && world && View.misses(particle);
   }

   /** The game knows which pieces of the world it wants to draw in this frame. */
   public static void pieces(class_761 renderer) {
      if (view && world) {
         try {
            View.cut(renderer);
         } catch (Throwable error) {
            View.end();
            failed("view", error);
         }
      }
   }

   /** Something in this frame has a glowing outline. */
   public static void glow() {
      glowing = true;
   }

   /** The picture of all glowing outlines is laid over the whole screen in every frame, also when nothing glows and it is empty. */
   public static boolean noGlow() {
      return items && !glowing;
   }

   /** The game is about to show a finished frame. */
   public static void flip() {
      flipping = true;
   }

   /**
    * The game asks the system for news from mouse and keyboard right before and right after it shows a frame. At many frames
    * per second the two are a blink apart, and each waits for an answer of the display server. The second one is enough.
    */
   public static boolean skipPoll() {
      long now = System.nanoTime();
      boolean skip = items && flipping && now - polled < 10_000_000L;
      flipping = false;
      if (!skip) {
         polled = now;
      }

      return skip;
   }

   /** The dark frame around the picture is blended over the whole screen, even in full daylight when it adds nothing. */
   public static boolean noVignette(class_329 hud, class_332 draw, class_1297 entity) {
      if (!items || entity == null) {
         return false;
      }

      try {
         class_2784 border = FrTlean.mc.field_1687.method_8621();
         return (float)DARKNESS.invokeExact(hud) < 1.0F / 512.0F
            && border.method_11979(entity) > border.method_11972() + Math.abs(border.method_11954() - border.method_11965());
      } catch (Throwable error) {
         return false;
      }
   }

   public static void worldStart(Matrix4f turn, Matrix4f lens) {
      world = true;
      glowing = false;
      if (items) {
         ItemQuads.frame();
      }

      if (view) {
         View.frame(turn, lens);
      }

      if (sight) {
         Sight.frame();
      }
   }

   public static void worldEnd() {
      world = false;
      View.end();
      Boosts.worldEnd();
      if (sight) {
         Sight.ask();
      }
   }

   /** One broken shortcut must never take the game down: it is reported once and the game goes on without it. */
   static void failed(String part, Throwable error) {
      if (!broken.add(part)) {
         return;
      }

      switch (part) {
         case "draws" -> draws = false;
         case "sight" -> sight = false;
         case "items" -> items = false;
         case "ticks" -> ticks = false;
         case "view" -> view = false;
         case "memory" -> memory = false;
         case "far" -> Far.range = 0;
         default -> wire = false;
      }

      System.err.println("[FlipperEngineV2] FPS Boost switched \"" + part + "\" off");
      error.printStackTrace();
   }
}
