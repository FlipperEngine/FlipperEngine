package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.modules.vfx.Effect;
import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.minecraft.class_1011;
import net.minecraft.class_1044;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1511;
import net.minecraft.class_1657;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_239.class_240;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2824;
import net.minecraft.class_2824.class_5908;
import net.minecraft.class_2960;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_4587;
import net.minecraft.class_4587.class_4665;
import net.minecraft.class_4588;
import net.minecraft.class_4597.class_4598;
import net.minecraft.class_4608;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_742;
import net.minecraft.class_746;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws the white effects of the VFX section. All of it is light added to the picture, so nothing gets darker. */
public final class Vfx implements TickListener, GameRenderListener, PacketSendListener {
   static final class_2960 WHITE = CosmeticsDraw.WHITE;
   static final class_2960 GLOW = class_2960.method_60655("flipperv2", "textures/vfx/glow.png");
   static final class_2960 GLINT = class_2960.method_60655("flipperv2", "textures/vfx/glint.png");
   /** The same soft spot as GLOW, but painted over what is behind it, so it also shows on snow, quartz and a bright sky. */
   static final class_2960 SOFT = class_2960.method_60655("flipperv2", "textures/vfx/soft.png");
   private static final class_2960 PANE = class_2960.method_60655("flipperv2", "textures/vfx/pane.png");
   private static final class_2960 RING = class_2960.method_60655("flipperv2", "textures/vfx/ring.png");
   private static final class_2960 EYE = class_2960.method_60655("flipperv2", "textures/vfx/eye.png");
   private static final class_2960 CRYSTAL = class_2960.method_60655("minecraft", "textures/entity/end_crystal/end_crystal.png");
   private static final int LIT = 15728880;
   /** One side of the frame on the game's picture of a crystal. */
   private static final float[] FRAME = {0.125F, 0.5F, 0.25F, 0.5F, 0.25F, 0.25F, 0.125F, 0.25F};
   // Sides of a box; the front and the back are always drawn, the others only where they do not end up inside the body.
   private static final int LOW_X = 1;
   private static final int HIGH_X = 2;
   private static final int TOP = 4;
   private static final int BOTTOM = 8;
   private static final int ALL_SIDES = 15;
   private static final Map<Integer, Long> HITS = new HashMap<>();
   private static Vfx instance;
   private static class_1044 glassCrystal;
   private static int glassColor;
   private static long glassAt;
   /** The coloured picture under a name of its own, for the menu's stage, where the crystals of the world may keep their colours. */
   private static final class_2960 STAGE_CRYSTAL = class_2960.method_60655("flipperv2", "stage_crystal");
   private static int stageColor = -1;
   private static final float[] CORE = {0.625F, 0.5F, 0.75F, 0.5F, 0.75F, 0.25F, 0.625F, 0.25F};
   private final List<JumpEye> eyes = new ArrayList<>();
   private boolean grounded;
   private class_243 ground = class_243.field_1353;
   private Object world;
   private final Frame frame = new Frame();
   private static final class_4665 FLAT = new class_4587().method_23760();
   /** This frame's camera */
   private static Matrix4f camera = new Matrix4f();
   private static class_243 from = class_243.field_1353;
   private final Canvas canvas = new Canvas(false);

   record JumpEye(class_243 at, float yaw, long born) {
   }

   private Vfx() {
   }

   public static synchronized void ensure() {
      if (instance == null) {
         instance = new Vfx();
         FrTlean.INSTANCE.getEventManager().add(TickListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(GameRenderListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(PacketSendListener.class, instance);
      }
   }

   static double age(long since) {
      return (System.nanoTime() - since) / 1.0E9;
   }

   static float smooth(double from, double to, double value) {
      double t = Math.max(0.0, Math.min(1.0, (value - from) / (to - from)));
      return (float)(t * t * (3.0 - 2.0 * t));
   }

   static float easeOut(double t) {
      double rest = 1.0 - Math.max(0.0, Math.min(1.0, t));
      return (float)(1.0 - rest * rest * rest);
   }

   /** Light of this brightness; the layer ignores alpha. */
   static int light(float brightness) {
      int grey = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, brightness)));
      return 0xFF000000 | grey << 16 | grey << 8 | grey;
   }

   static int light(Light.Tint tint, float brightness, double phase) {
      brightness = Math.max(0.0F, Math.min(1.0F, brightness));
      int rgb = tint.at(phase);
      return 0xFF000000 | Math.round((rgb >> 16 & 0xFF) * brightness) << 16 | Math.round((rgb >> 8 & 0xFF) * brightness) << 8 | Math.round((rgb & 0xFF) * brightness);
   }

   /** Paint for the glass layer. */
   static int paint(Light.Tint tint, float alpha, double phase) {
      return Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))) << 24 | tint.at(phase);
   }

   // Coloured crystals

   private static void colorCrystals(int color) {
      boolean own = glassCrystal != null && FrTlean.mc.method_1531().method_4619(CRYSTAL) == glassCrystal;
      // While the colour is being dragged a new picture ten times a second is enough.
      if (own && (color == glassColor || System.nanoTime() - glassAt < 100_000_000L)) {
         return;
      }

      glassColor = color;
      glassAt = System.nanoTime();

      // Also gets here after a resource pack was loaded, with its picture.
      try {
         glassCrystal = Draw.texture("glass crystal", colored(color), false);
         FrTlean.mc.method_1531().method_4616(CRYSTAL, glassCrystal);
      } catch (IOException | RuntimeException e) {
         // Silent
         glassCrystal = FrTlean.mc.method_1531().method_4619(CRYSTAL);
      }
   }

   private static class_1011 colored(int color) throws IOException {
      try (InputStream in = FrTlean.mc.method_1478().getResourceOrThrow(CRYSTAL).method_14482()) {
         BufferedImage source = ImageIO.read(in);
         class_1011 image = new class_1011(source.getWidth(), source.getHeight(), true);

         for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
               int c = source.getRGB(x, y);
               double shade = (0.30 * (c >> 16 & 0xFF) + 0.59 * (c >> 8 & 0xFF) + 0.11 * (c & 0xFF)) / 255.0;
               int rgb = dim(color, (float)Math.min(1.0, 0.74 + 0.40 * shade));
               // The game keeps blue where red is here.
               image.method_4305(x, y, (c >>> 24 < 26) ? 0 : c & 0xFF000000 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF);
            }
         }

         return image;
      }
   }

   /** A colour made darker, 1 leaves it as it is. */
   private static int dim(int rgb, float bright) {
      return Math.round((rgb >> 16 & 0xFF) * bright) << 16 | Math.round((rgb >> 8 & 0xFF) * bright) << 8 | Math.round((rgb & 0xFF) * bright);
   }

   /** Light in the colour of the crystals. */
   private static int light(Effect effect, float brightness) {
      return 0xFF000000 | dim(effect.color(), Math.max(0.0F, Math.min(1.0F, brightness)));
   }

   /** The game reads its own picture again when it next needs it. */
   public static void restoreCrystals() {
      if (glassCrystal != null) {
         glassCrystal = null;
         FrTlean.mc.method_1531().method_4615(CRYSTAL);
      }
   }

   /** Coloured crystals are lit from within, also at night. */
   public static boolean isLit(class_1297 entity) {
      return entity instanceof class_1511 && Effect.on(Effect.Kind.CRYSTAL) != null;
   }

   private void crystals(class_4598 buffers, Effect effect, float delta) {
      double now = System.nanoTime() / 1.0E9;

      if (FrTlean.mc.method_1531().method_4619(CRYSTAL) == glassCrystal) {
         List<class_1511> near = new ArrayList<>();

         for (class_1297 entity : FrTlean.mc.field_1687.method_18112()) {
            if (entity instanceof class_1511 crystal && entity.method_5858(FrTlean.mc.field_1724) < 160.0 * 160.0) {
               near.add(crystal);
            }
         }

         // Glass shows what is behind it, so the furthest one comes first.
         near.sort(Comparator.comparingDouble((class_1511 crystal) -> crystal.method_5858(FrTlean.mc.field_1724)).reversed());
         near.forEach(crystal -> this.glass(crystal, effect, delta));
         this.settle(buffers);
      }

      for (class_1297 entity : FrTlean.mc.field_1687.method_18112()) {
         if (entity instanceof class_1511 && entity.method_5858(FrTlean.mc.field_1724) < 64.0 * 64.0) {
            class_243 middle = Mc.pos(entity).method_1031(0.0, 1.0, 0.0);
            if (effect.second() > 0.0F) {
               shine(this.canvas.pen(GLOW, true), view(middle), effect, entity.method_5628(), now);
            }
         }
      }

      for (class_1297 entity : FrTlean.mc.field_1687.method_18112()) {
         if (entity instanceof class_1511 && entity.method_5858(FrTlean.mc.field_1724) < 48.0 * 48.0) {
            class_243 middle = Mc.pos(entity).method_1031(0.0, 1.0, 0.0);
            glints(this.canvas.pen(GLINT, true), Vfx::view, middle, effect, entity.method_5628(), now);
         }
      }
   }

   private static void shine(class_4588 out, Vector3f middle, Effect effect, int id, double now) {
      float beat = 0.85F + 0.15F * (float)Math.sin(now * 2.6 + id);
      billboard(out, middle, 1.55F, 0.0F, light(effect, effect.second() * 0.050F * beat));
   }

   private static void glints(class_4588 out, Function<class_243, Vector3f> view, class_243 middle, Effect effect, int id, double now) {
      for (int i = 0; i < Math.round(effect.amount() * 1.6F); i++) {
         // Every glint lives for a moment, then comes back somewhere else on the crystal.
         double life = now / (0.75 + 0.11 * (i % 5)) + i * 0.37 + id * 0.61;
         long turn = (long)Math.floor(life);
         double t = life - turn;
         double a = hash(turn * 31 + i * 7 + id) * Math.PI * 2.0;
         double up = hash(turn * 17 + i * 13 + 5) * 1.7 - 0.85;
         double wide = Math.sqrt(Math.max(0.05, 1.0 - up * up)) * 0.80;
         float shine = (float)Math.pow(Math.sin(t * Math.PI), 2.0);
         class_243 at = middle.method_1031(Math.cos(a) * wide, up + t * 0.12, Math.sin(a) * wide);
         billboard(out, view.apply(at), (0.10F + 0.17F * (float)hash(turn + i * 91)) * (0.5F + 0.5F * shine), (float)(t * 0.6), light(effect, shine));
      }
   }

   /** A whole coloured crystal on the menu's stage, over a place on the ground. It takes the layers from 2 on. */
   static void crystal(Sheet sheet, Matrix4f camera, Function<class_243, Vector3f> view, class_243 at, float age, Effect effect, double now) {
      int color = effect.color();
      if (stageColor != color) {
         stageColor = color;

         try {
            FrTlean.mc.method_1531().method_4616(STAGE_CRYSTAL, Draw.texture("stage crystal", colored(color), false));
         } catch (IOException | RuntimeException e) {
            // Silent
         }
      }

      Vector3f from = view.apply(at.method_1031(0.0, floats(age), 0.0));
      class_4587 pose = new class_4587();
      pose.method_34425(new Matrix4f().translation(from).mul(new Matrix4f().set3x3(camera)));
      class_4665[][] shells = shells(pose, age);

      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 2; i++) {
            // From the back to the front: both cubes, what is inside them, both cubes again
            int first = side < 0 ? 2 + i * 2 : 9 - i * 2;
            sheet.at(first + (side < 0 ? 0 : 1));
            cube(sheet.pen(STAGE_CRYSTAL, false), shells[1][i], side < 0 ? 0xFFC9CACD : -1, side, FRAME, true);
            sheet.at(first + (side < 0 ? 1 : 0));
            cube(sheet.pen(PANE, false), shells[0][i], 0xFF000000 | color, side);
         }
      }

      sheet.at(6);
      cube(sheet.pen(STAGE_CRYSTAL, false), shells[2][0], 0xFFE4E5EA, 1, CORE, true);
      class_243 middle = at.method_1031(0.0, 1.0, 0.0);
      sheet.at(11);
      shine(sheet.pen(GLOW, true), view.apply(middle), effect, 0, now);
      sheet.at(12);
      glints(sheet.pen(GLINT, true), view, middle, effect, 0, now);
      sheet.around(null);
   }

   /** A crystal on the menu's stage as the game itself draws it. It takes the layers from 2 on. */
   static void plainCrystal(Sheet sheet, class_4587 pose, float age) {
      class_4665[][] shells = shells(pose, age);

      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 2; i++) {
            sheet.at(side < 0 ? 2 + i : 6 - i);
            cube(sheet.pen(CRYSTAL, false), shells[1][i], -1, side, FRAME, true);
         }
      }

      sheet.at(4);
      cube(sheet.pen(CRYSTAL, false), shells[2][0], -1, 1, CORE, true);
      sheet.around(null);
   }

   /** How high the middle of a crystal is over the ground. */
   private static double floats(float age) {
      float wave = (float)Math.sin(age * 0.2F) / 2.0F + 0.5F;
      return 0.6 + (wave * wave + wave) * 0.4;
   }

   /** Where the panes, the frames and the core are, the outer one first. */
   private static class_4665[][] shells(class_4587 pose, float age) {
      float turn = (float)Math.toRadians(age * 3.0F);
      Quaternionf tilt = new Quaternionf().setAngleAxis((float)Math.PI / 3.0F, 0.70710677F, 0.0F, 0.70710677F);
      Quaternionf spin = new Quaternionf().rotationY(turn);
      pose.method_22907(new Quaternionf(spin).mul(tilt));
      class_4665[][] shells = {new class_4665[2], new class_4665[2], new class_4665[1]};

      for (int i = 0; i < 3; i++) {
         if (i > 0) {
            pose.method_22905(0.875F, 0.875F, 0.875F);
            pose.method_22907(new Quaternionf(tilt).mul(spin));
         }

         if (i == 2) {
            shells[2][0] = pose.method_23760();
            break;
         }

         pose.method_22903();
         // Just inside the frame, so the two never fight for the same spot
         pose.method_22905(0.985F, 0.985F, 0.985F);
         shells[0][i] = pose.method_23760();
         pose.method_22909();
         pose.method_22903();
         pose.method_22905(1.012F, 1.012F, 1.012F);
         shells[1][i] = pose.method_23760();
         pose.method_22909();
      }

      return shells;
   }

   /** Clear panes in the frames of the crystal, turning and floating together with them. */
   private void glass(class_1511 crystal, Effect effect, float delta) {
      int color = 0xFF000000 | effect.color();
      float age = crystal.field_7034 + delta;
      class_4665[][] shells = shells(at(crystal.method_30950(delta).method_1031(0.0, floats(age), 0.0)), age);
      class_4665[] cubes = shells[0];
      class_4665[] frames = shells[1];
      class_4588 out = this.canvas.pen(PANE, false);
      cube(out, cubes[0], color, -1);
      cube(out, cubes[1], color, -1);
      cube(out, cubes[1], color, 1);
      cube(out, cubes[0], color, 1);
      // The game shades the sides of the frame that face down; this this lifts them back.
      class_4588 shine = this.canvas.pen(CRYSTAL, true);
      cube(shine, frames[1], light(effect, 0.32F), 1, FRAME);
      cube(shine, frames[0], light(effect, 0.32F), 1, FRAME);
   }

   private static void cube(class_4588 out, class_4665 entry, int tint, int only) {
      cube(out, entry, tint, only, new float[]{0, 1, 1, 1, 1, 0, 0, 0});
   }

   private static void cube(class_4588 out, class_4665 entry, int tint, int only, float[] uv) {
      cube(out, entry, tint, only, uv, false);
   }

   /** @param shaded whether the sides that look down are darker, as the game does it with everything that lives in its world */
   private static void cube(class_4588 out, class_4665 entry, int tint, int only, float[] uv, boolean shaded) {
      float a = -0.5F;
      float b = 0.5F;
      Vector3f[][] sides = {
         points(a, a, b, b, a, b, b, b, b, a, b, b), points(b, a, a, a, a, a, a, b, a, b, b, a), points(b, a, b, b, a, a, b, b, a, b, b, b),
         points(a, a, a, a, a, b, a, b, b, a, b, a), points(a, b, b, b, b, b, b, b, a, a, b, a), points(a, a, a, b, a, a, b, a, b, a, a, b)
      };

      for (Vector3f[] side : sides) {
         int colour = tint;
         if (shaded) {
            // The middle of a side is also where it looks.
            Vector3f looks = entry.method_23761().transformDirection(new Vector3f(side[0]).add(side[2])).normalize();
            float bright = Math.min(1.0F, 0.56F + 0.60F * Math.max(0.0F, looks.dot(0.20F, 0.88F, 0.43F)));
            colour = tint & 0xFF000000 | Math.round((tint >> 16 & 0xFF) * bright) << 16 | Math.round((tint >> 8 & 0xFF) * bright) << 8 | Math.round((tint & 0xFF) * bright);
         }

         quad(out, entry, side, uv, new int[]{colour, colour, colour, colour}, only);
      }
   }

   /** A place in the world as the viewer sees it. */
   private static class_4587 at(class_243 place) {
      class_4587 pose = new class_4587();
      pose.method_34425(new Matrix4f().translation(view(place)).mul(camera));
      return pose;
   }

   static double hash(long seed) {
      seed = (seed ^ seed >>> 30) * 0xBF58476D1CE4E5B9L;
      seed = (seed ^ seed >>> 27) * 0x94D049BB133111EBL;
      return ((seed ^ seed >>> 31) >>> 11) * 0x1.0p-53;
   }

   // Shapes in camera space

   static Vector3f view(class_243 at) {
      return camera.transformDirection(new Vector3f((float)(at.field_1352 - from.field_1352), (float)(at.field_1351 - from.field_1351), (float)(at.field_1350 - from.field_1350)));
   }

   static void vertex(class_4588 out, class_4665 entry, Vector3f at, float u, float v, int argb) {
      if (out instanceof Canvas.Pen pen) {
         if (entry == FLAT) {
            pen.add(at.x, at.y, at.z, u, v, argb);
         } else {
            Vector3f moved = entry.method_23761().transformPosition(at, new Vector3f());
            pen.add(moved.x, moved.y, moved.z, u, v, argb);
         }

         return;
      }

      out.method_56824(entry, at.x, at.y, at.z).method_39415(argb).method_22913(u, v).method_22922(class_4608.field_21444).method_60803(LIT).method_60831(entry, 0.0F, 1.0F, 0.0F);
   }

   static class_4665 flat() {
      return FLAT;
   }

   /** Always turned towards the viewer; angle in radians. */
   static void billboard(class_4588 out, Vector3f at, float half, float angle, int argb) {
      if (at.z > -0.05F) {
         return;
      }

      float c = (float)Math.cos(angle) * half;
      float s = (float)Math.sin(angle) * half;
      if (out instanceof Canvas.Pen pen) {
         pen.add(at.x - c + s, at.y - s - c, at.z, 0.0F, 1.0F, argb);
         pen.add(at.x + c + s, at.y + s - c, at.z, 1.0F, 1.0F, argb);
         pen.add(at.x + c - s, at.y + s + c, at.z, 1.0F, 0.0F, argb);
         pen.add(at.x - c - s, at.y - s + c, at.z, 0.0F, 0.0F, argb);
         return;
      }

      class_4665 entry = flat();
      vertex(out, entry, new Vector3f(at.x - c + s, at.y - s - c, at.z), 0.0F, 1.0F, argb);
      vertex(out, entry, new Vector3f(at.x + c + s, at.y + s - c, at.z), 1.0F, 1.0F, argb);
      vertex(out, entry, new Vector3f(at.x + c - s, at.y + s + c, at.z), 1.0F, 0.0F, argb);
      vertex(out, entry, new Vector3f(at.x - c - s, at.y - s + c, at.z), 0.0F, 0.0F, argb);
   }

   /** A stretch of a line that keeps its width in pixels, fading out to both sides. */
   static void beam(class_4588 out, Vector3f a, Vector3f b, float pixels, int from, int to) {
      if (a.z > -0.05F || b.z > -0.05F) {
         return;
      }

      Vector3f side = new Vector3f(b).sub(a).cross(a);
      if (side.lengthSquared() < 1.0E-12F) {
         return;
      }

      side.normalize();
      float perPixel = 1.4F / Math.max(1, FrTlean.mc.method_22683().method_4506()) * pixels;
      Vector3f sa = new Vector3f(side).mul(-a.z * perPixel);
      Vector3f sb = new Vector3f(side).mul(-b.z * perPixel);
      Vector3f[] corners = {new Vector3f(a).sub(sa), new Vector3f(b).sub(sb), new Vector3f(b).add(sb), new Vector3f(a).add(sa)};
      quad(out, flat(), corners, new float[]{0.5F, 0.0F, 0.5F, 0.0F, 0.5F, 1.0F, 0.5F, 1.0F}, new int[]{from, to, to, from}, 0);
   }

   /**
    * One flat piece, wound so that the viewer at the origin sees it.
    *
    * @param only 1 for pieces that face the viewer, -1 for those that face away, 0 for all
    */
   static void quad(class_4588 out, class_4665 entry, Vector3f[] p, float[] uv, int[] argb, int only) {
      boolean towards;
      if (entry == FLAT) {
         Vector3f a = p[0];
         float bx = p[1].x - a.x;
         float by = p[1].y - a.y;
         float bz = p[1].z - a.z;
         float cx = p[2].x - a.x;
         float cy = p[2].y - a.y;
         float cz = p[2].z - a.z;
         towards = (by * cz - bz * cy) * a.x + (bz * cx - bx * cz) * a.y + (bx * cy - by * cx) * a.z < 0.0F;
      } else {
         Matrix4f matrix = entry.method_23761();
         Vector3f a = matrix.transformPosition(p[0], new Vector3f());
         Vector3f b = matrix.transformPosition(p[1], new Vector3f());
         Vector3f c = matrix.transformPosition(p[2], new Vector3f());
         towards = b.sub(a).cross(c.sub(a)).dot(a) < 0.0F;
      }

      if (only == 0 || only > 0 == towards) {
         for (int i = 0; i < 4; i++) {
            int at = towards ? i : 3 - i;
            vertex(out, entry, p[at], uv == null ? 0.5F : uv[at * 2], uv == null ? 0.5F : uv[at * 2 + 1], argb[at]);
         }
      }
   }

   private interface Shade {
      /** Brightness at a height of the box, in skin pixels down from its pivot. */
      float at(float y);
   }

   /** A box around a part of the body, cut into slices so that its brightness can change from top to bottom. */
   private static void shell(class_4588 out, class_4665 entry, float x, float y, float z, float w, float h, float d, float grow, float closed, int slices, int only, int sides, Shade shade) {
      // Closed sides, those towards the rest of the body, have their own growth, so that neighbours meet and light is hardly added twice.
      float x1 = (x - ((sides & LOW_X) == 0 ? closed : grow)) / 16.0F;
      float x2 = (x + w + ((sides & HIGH_X) == 0 ? closed : grow)) / 16.0F;
      float z1 = (z - grow) / 16.0F;
      float z2 = (z + d + grow) / 16.0F;
      float top = y - ((sides & TOP) == 0 ? closed : grow);
      float tall = y + h + ((sides & BOTTOM) == 0 ? closed : grow) - top;

      for (int i = 0; i < slices; i++) {
         float above = top + tall * i / slices;
         float below = top + tall * (i + 1) / slices;
         int bright = light(shade.at(above));
         int dim = light(shade.at(below));
         float y1 = above / 16.0F;
         float y2 = below / 16.0F;
         int[] tints = {dim, dim, bright, bright};
         if ((bright | dim) != 0xFF000000) {
            // Outward normals: the order runs bottom left, bottom right, top right, top left as seen from outside.
            quad(out, entry, points(x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1), null, tints, only);
            quad(out, entry, points(x2, y2, z2, x1, y2, z2, x1, y1, z2, x2, y1, z2), null, tints, only);
            if ((sides & LOW_X) != 0) {
               quad(out, entry, points(x1, y2, z2, x1, y2, z1, x1, y1, z1, x1, y1, z2), null, tints, only);
            }

            if ((sides & HIGH_X) != 0) {
               quad(out, entry, points(x2, y2, z1, x2, y2, z2, x2, y1, z2, x2, y1, z1), null, tints, only);
            }
         }
      }

      int cap = light(shade.at(top));
      int floor = light(shade.at(top + tall));
      float y1 = top / 16.0F;
      float y2 = (top + tall) / 16.0F;
      if ((sides & TOP) != 0) {
         quad(out, entry, points(x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2), null, new int[]{cap, cap, cap, cap}, only);
      }

      if ((sides & BOTTOM) != 0) {
         quad(out, entry, points(x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1), null, new int[]{floor, floor, floor, floor}, only);
      }
   }

   static Vector3f[] points(float... at) {
      return new Vector3f[]{new Vector3f(at[0], at[1], at[2]), new Vector3f(at[3], at[4], at[5]), new Vector3f(at[6], at[7], at[8]), new Vector3f(at[9], at[10], at[11])};
   }

   // Glowy and Hit Color, drawn together with the player

   /** Called while the game draws a player. */
   static void onPlayer(class_4587 pose, CosmeticsDraw.Out out, class_742 player, class_591 model) {
      Effect glowy = player == FrTlean.mc.field_1724 ? Effect.on(Effect.Kind.GLOWY) : Looks.effect(player, Effect.Kind.GLOWY);
      if (glowy != null && glowy.other()) {
         glow(glowy, armored(player), (texture, painter) -> body(pose, out, model, slim(player), texture, painter));
      }

      Long hit = HITS.get(player.method_5628());
      Effect color = hit == null ? null : Effect.on(Effect.Kind.HIT_COLOR);
      if (color != null) {
         double t = age(hit) / color.second();
         if (t < 1.0) {
            pour(color, t, armored(player), (texture, painter) -> body(pose, out, model, slim(player), texture, painter));
         }
      }
   }

   /** Goes over every part of a body. */
   interface Limbs {
      void each(class_2960 texture, Painter painter);
   }

   static void glow(Effect glowy, boolean armor, Limbs limbs) {
      float thick = armor ? 1.0F : 0.0F;
      limbs.each(GLOW, (buffer, entry, box) -> {
         // A bright rim right at the edge and a wide soft light around it
         halo(buffer, entry, box, thick, glowy.second() * 0.7F, 0.45F, light(glowy.tint(), glowy.amount() * 0.17F, box.under() / 24.0F));
         halo(buffer, entry, box, thick, glowy.second() * 2.2F, 0.45F, light(glowy.tint(), glowy.amount() * 0.075F, box.under() / 24.0F));
      });
   }

   /** @param t how much of the time since the hit is over, from 0 to 1 */
   static void pour(Effect color, double t, boolean armor, Limbs limbs) {
      // The front runs from above the head to below the feet, then everything it has covered fades.
      float front = -12.0F + 48.0F * easeOut(t / 0.55);
      float fade = 1.0F - smooth(0.45, 1.0, t);
      float strength = color.amount() / 10.0F;
      float grow = armor ? 1.08F : 0.58F;
      limbs.each(WHITE, (buffer, entry, box) -> {
         Shade pour = y -> {
            float behind = front - (box.under() + y);
            float edge = (float)Math.exp(-Math.pow((behind - 2.5F) / 4.0F, 2.0));
            return strength * fade * (smooth(0.0, 5.0, behind) * (0.42F + 0.30F * smooth(26.0, 0.0, behind)) + 0.45F * edge);
         };
         shell(buffer, entry, box.x(), box.y(), box.z(), box.w(), box.h(), box.d(), grow, box.sides() == 0 && armor ? 0.6F : -0.1F, 8, 1, box.sides(), pour);

         for (int i = 0; i < 9; i++) {
            float along = (i + 0.5F) / 9.0F;
            shell(
               buffer, entry, box.x(), box.y(), box.z(), box.w(), box.h(), box.d(), grow + 2.2F * along * along, grow + 2.2F * along * along, 8, -1, box.sides(),
               y -> 0.22F * (1.0F - along) * pour.at(y)
            );
         }
      });
   }

   private static boolean armored(class_742 player) {
      for (class_1304 slot : new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166}) {
         if (!player.method_6118(slot).method_7960()) {
            return true;
         }
      }

      return false;
   }

   private static boolean slim(class_742 player) {
      // Armor has arms of its own, always the wide ones.
      return Mc.slim(player.method_52814()) && player.method_6118(class_1304.field_6174).method_7960();
   }

   /** Part of a body in skin pixels, and how far below the neck it hangs. */
   record Box(float x, float y, float z, float w, float h, float d, float under, int sides) {
   }

   interface Painter {
      void paint(class_4588 buffer, class_4665 entry, Box box);
   }

   /** Head, body, right arm, left arm, right leg, left leg. */
   static Box[] boxes(boolean slim) {
      float arm = slim ? 3.0F : 4.0F;
      return new Box[]{
         new Box(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, 0.0F, LOW_X | HIGH_X | TOP), new Box(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, 0.0F, 0),
         new Box(1.0F - arm, -2.0F, -2.0F, arm, 12.0F, 4.0F, 2.0F, LOW_X | TOP | BOTTOM), new Box(-1.0F, -2.0F, -2.0F, arm, 12.0F, 4.0F, 2.0F, HIGH_X | TOP | BOTTOM),
         new Box(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, 12.0F, LOW_X | BOTTOM), new Box(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, 12.0F, HIGH_X | BOTTOM)
      };
   }

   private static void body(class_4587 pose, CosmeticsDraw.Out out, class_591 model, boolean slim, class_2960 texture, Painter painter) {
      Box[] boxes = boxes(slim);
      class_630[] parts = {model.field_3398, model.field_3391, model.field_3401, model.field_27433, model.field_3392, model.field_3397};

      for (int i = 0; i < parts.length; i++) {
         part(pose, out, parts[i], boxes[i], texture, painter);
      }
   }

   private static void part(class_4587 pose, CosmeticsDraw.Out out, class_630 part, Box box, class_2960 texture, Painter painter) {
      pose.method_22903();
      part.method_22703(pose);
      out.draw(pose, Draw.glowLayer(texture), (entry, buffer) -> painter.paint(buffer, entry, box));
      pose.method_22909();
   }

   /**
    * A soft light with round ends behind one part of the body, always turned to the viewer. The body stands in front of it, so only what reaches past
    * its edge is seen, without corners and without covering anything.
    */
   private static void halo(class_4588 buffer, class_4665 entry, Box box, float thick, float reach, float behind, int tint) {
      Matrix4f matrix = entry.method_23761();
      float middleX = box.x() + box.w() / 2.0F;
      float middleZ = box.z() + box.d() / 2.0F;
      float half = (box.w() + box.d()) / 4.0F;
      Vector3f top = matrix.transformPosition(new Vector3f(middleX, box.y() + half, middleZ).div(16.0F));
      Vector3f end = matrix.transformPosition(new Vector3f(middleX, box.y() + box.h() - half + 0.01F, middleZ).div(16.0F));
      float unit = matrix.transformDirection(new Vector3f(1.0F, 0.0F, 0.0F)).length() / 16.0F;
      if (unit > 0.2F || top.length() < 0.05F) {
         // The small player in the inventory, which is not seen from the origin
         return;
      }

      Vector3f away = new Vector3f(top).add(end).normalize(behind);
      top.add(away);
      end.add(away);
      Vector3f along = new Vector3f(end).sub(top);
      Vector3f side = new Vector3f(along).cross(top);
      if (side.lengthSquared() < 1.0E-9F) {
         return;
      }

      float radius = (half + thick + reach) * unit * 1.5F;
      side.normalize(radius);
      along.normalize(radius);
      Vector3f[] line = {new Vector3f(top).sub(along), top, end, new Vector3f(end).add(along)};
      float[] v = {0.0F, 0.5F, 0.5F, 1.0F};

      for (int i = 0; i < 3; i++) {
         Vector3f[] corners = {new Vector3f(line[i]).sub(side), new Vector3f(line[i]).add(side), new Vector3f(line[i + 1]).add(side), new Vector3f(line[i + 1]).sub(side)};
         quad(buffer, flat(), corners, new float[]{0.0F, v[i], 1.0F, v[i], 1.0F, v[i + 1], 0.0F, v[i + 1]}, new int[]{tint, tint, tint, tint}, 0);
      }
   }

   /** Called after the game drew the bare arm in first person. */
   public static void onArm(class_4587 pose, CosmeticsDraw.Out out, class_630 arm) {
      Effect glowy = Effect.on(Effect.Kind.GLOWY);
      if (glowy != null && glowy.first() && FrTlean.mc.field_1724 != null) {
         float w = Mc.slim(FrTlean.mc.field_1724.method_52814()) ? 3.0F : 4.0F;
         part(
            pose, out, arm, new Box(arm.field_3657 < 0.0F ? 1.0F - w : -1.0F, -2.0F, -2.0F, w, 12.0F, 4.0F, 0.0F, ALL_SIDES), GLOW,
            (buffer, entry, box) -> halo(buffer, entry, box, 0.0F, glowy.second(), 0.25F, light(glowy.tint(), glowy.amount() * 0.06F, 0.0))
         );
      }
   }

   // Jump Eye and Block Outline

   @Override
   public void onTick() {
      class_746 player = FrTlean.mc.field_1724;
      if (player == null || FrTlean.mc.field_1687 == null) {
         return;
      }

      if (this.world != FrTlean.mc.field_1687) {
         this.world = FrTlean.mc.field_1687;
         this.eyes.clear();
         this.frame.leave();
         HITS.clear();
      }

      Effect crystals = Effect.on(Effect.Kind.CRYSTAL);
      if (crystals != null) {
         colorCrystals(crystals.color());
      }

      HITS.values().removeIf(at -> age(at) > 3.0);
      boolean now = player.method_24828();
      Effect jump = Effect.on(Effect.Kind.JUMP_EYE);
      if (jump != null && this.grounded && !now && player.method_18798().field_1351 > 0.2 && player.field_6235 == 0) {
         this.eyes.add(new JumpEye(this.ground, player.method_36454(), System.nanoTime()));
      }

      this.grounded = now;
      this.ground = Mc.pos(player);
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent event) {
      if (event.packet instanceof class_2824 packet && Effect.on(Effect.Kind.HIT_COLOR) != null) {
         packet.method_34209(new class_5908() {
            public void method_34219(class_1268 hand) {
            }

            public void method_34220(class_1268 hand, class_243 at) {
            }

            public void method_34218() {
               if (FrTlean.mc.field_1765 instanceof class_3966 hit && hit.method_17782() instanceof class_1657) {
                  HITS.put(hit.method_17782().method_5628(), System.nanoTime());
               }
            }
         });
      }
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent event) {
      if (FrTlean.mc.field_1687 == null || FrTlean.mc.field_1724 == null) {
         return;
      }

      class_4598 buffers = open();
      Effect crystal = Effect.on(Effect.Kind.CRYSTAL);
      if (crystal != null) {
         this.crystals(buffers, crystal, event.delta);
         this.settle(buffers);
      }

      Effect jump = Effect.on(Effect.Kind.JUMP_EYE);
      if (jump == null) {
         this.eyes.clear();
      } else if (!this.eyes.isEmpty()) {
         eyes(buffers, this.eyes, jump);
      }

      Effect outline = Effect.on(Effect.Kind.OUTLINE);
      if (outline == null) {
         this.frame.leave();
      } else {
         this.outline(buffers, outline);
         buffers.method_22993();
      }
   }

   /** Looks through this frame's camera. */
   private static class_4598 open() {
      from = Mc.camPos(FrTlean.mc.field_1773.method_19418());
      camera = new Matrix4f(KillEffects.at(from).method_23760().method_23761());
      return FrTlean.mc.method_22940().method_23000();
   }

   /** The eyes on the ground where another player jumped. */
   static void eyes(List<JumpEye> eyes, Effect jump) {
      if (!eyes.isEmpty()) {
         eyes(open(), eyes, jump);
      }
   }

   private static void eyes(class_4598 buffers, List<JumpEye> eyes, Effect jump) {
      eyes.removeIf(eye -> age(eye.born()) > jump.second());
      eyes.forEach(eye -> ground(buffers, eye, GLOW, jump));
      buffers.method_22993();
      eyes.forEach(eye -> ground(buffers, eye, RING, jump));
      eyes.forEach(eye -> ground(buffers, eye, EYE, jump));
      buffers.method_22993();
   }

   private void settle(class_4598 buffers) {
      this.canvas.draw(buffers, null);
      buffers.method_22993();
      this.canvas.clear();
   }

   /** One picture of the Jump Eye flat on the ground: a faint light, the circle, and the eye that opens and shuts inside it. */
   private static void ground(class_4598 buffers, JumpEye eye, class_2960 picture, Effect effect) {
      boolean halo = picture == GLOW;
      ground(
         () -> Draw.buffer(buffers, halo ? Draw.glowLayer(picture) : Draw.glassLayer(picture)), at(eye.at().method_1031(0.0, halo ? 0.015 : 0.03, 0.0)).method_23760(), eye, picture, effect
      );
   }

   /** The same on the menu's stage. */
   static void ground(Sheet sheet, Matrix4f camera, class_243 from, JumpEye eye, Effect effect) {
      for (class_2960 picture : new class_2960[]{GLOW, RING, EYE}) {
         class_243 at = eye.at().method_1031(0.0, picture == GLOW ? 0.015 : 0.03, 0.0).method_1020(from);
         class_4587 pose = new class_4587();
         pose.method_34425(new Matrix4f(camera).translate((float)at.field_1352, (float)at.field_1351, (float)at.field_1350));
         ground(() -> sheet.pen(picture, picture == GLOW), pose.method_23760(), eye, picture, effect);
      }
   }

   private static void ground(Supplier<class_4588> out, class_4665 entry, JumpEye eye, class_2960 picture, Effect effect) {
      boolean halo = picture == GLOW;
      double t = age(eye.born());
      double left = effect.second() - t;
      float lids = easeOut(t / 0.22) * smooth(0.0, 0.22, left);
      float alpha = smooth(0.0, 0.10, t) * smooth(0.0, 0.18, left);
      float size = effect.amount() * 0.5F * (0.92F + 0.08F * easeOut(t / 0.3));
      float across = halo ? size * 1.8F : size;
      float along = picture == EYE ? size * (0.06F + 0.94F * lids) : across;
      double yaw = Math.toRadians(eye.yaw());
      float fx = (float)-Math.sin(yaw);
      float fz = (float)Math.cos(yaw);
      Vector3f[] corners = new Vector3f[4];

      for (int i = 0; i < 4; i++) {
         float side = i == 0 || i == 3 ? -across : across;
         float depth = i < 2 ? -along : along;
         corners[i] = new Vector3f(-fz * side + fx * depth, 0.0F, fx * side + fz * depth);
      }

      int tint = halo ? light(0.3F * alpha) : Math.round(255.0F * alpha) << 24 | 0xFFFFFF;
      if (halo || alpha > 0.11F) {
         quad(out.get(), entry, corners, new float[]{0, 1, 1, 1, 1, 0, 0, 0}, new int[]{tint, tint, tint, tint}, 0);
      }
   }

   /** The box the outline runs along, on its way from one block to the next. */
   static final class Frame {
      private Object target;
      private double[] box;
      private double[] from;
      private long since;

      void leave() {
         this.box = null;
         this.target = null;
      }

      double[] follow(Object wanted, double[] to, boolean moves) {
         if (this.box == null || !wanted.equals(this.target)) {
            boolean near = this.box != null && Math.abs(this.box[0] - to[0]) + Math.abs(this.box[1] - to[1]) + Math.abs(this.box[2] - to[2]) < 8.0;
            this.from = near ? this.box : new double[6];
            if (!near) {
               for (int i = 0; i < 6; i++) {
                  this.from[i] = to[i] + ((to[i % 3] + to[i % 3 + 3]) / 2.0 - to[i]) * 0.45;
               }
            }

            this.target = wanted;
            this.since = System.nanoTime();
         }

         float glide = moves ? easeOut(age(this.since) / 0.12) : 1.0F;
         this.box = new double[6];

         for (int i = 0; i < 6; i++) {
            this.box[i] = this.from[i] + (to[i] - this.from[i]) * glide;
         }

         return this.box;
      }
   }

   private void outline(class_4598 buffers, Effect effect) {
      if (!(FrTlean.mc.field_1765 instanceof class_3965 hit) || hit.method_17783() != class_240.field_1332) {
         this.frame.leave();
         return;
      }

      class_2338 pos = hit.method_17777();
      class_265 shape = FrTlean.mc.field_1687.method_8320(pos).method_26218(FrTlean.mc.field_1687, pos);
      if (shape.method_1110()) {
         this.frame.leave();
         return;
      }

      class_238 bounds = shape.method_1107();
      this.frame.follow(pos.method_10062(), new double[]{
         pos.method_10263() + bounds.field_1323, pos.method_10264() + bounds.field_1322, pos.method_10260() + bounds.field_1321,
         pos.method_10263() + bounds.field_1320, pos.method_10264() + bounds.field_1325, pos.method_10260() + bounds.field_1324
      }, effect.first());
      lines(
         texture -> this.canvas.pen(texture, true), texture -> this.canvas.pen(texture, false), Vfx::view, this.frame, effect, 1.0F, false, () -> this.settle(buffers)
      );
   }

   /**
    * Draws the outline.
    *
    * @param wider makes the lines wider than the setting says
    * @param hides leaves away the edges behind the block, where nothing else hides them
    * @param done called after each of the three passes
    */
   static void lines(
      Function<class_2960, class_4588> added, Function<class_2960, class_4588> painted, Function<class_243, Vector3f> view, Frame frame, Effect effect, float wider, boolean hides, Runnable done
   ) {
      double[] box = frame.box;
      float flash = effect.first() ? (float)Math.exp(-age(frame.since) * 7.0) : 0.0F;
      Vector3f[] corners = new Vector3f[8];

      for (int i = 0; i < 8; i++) {
         // A touch closer to the viewer than the block itself
         corners[i] = view.apply(new class_243(box[(i & 1) * 3], box[(i >> 1 & 1) * 3 + 1], box[(i >> 2 & 1) * 3 + 2])).mul(0.982F);
      }

      // Which sides face the viewer: the lower and the upper one of each axis
      boolean[] seen = new boolean[6];

      for (int axis = 0; axis < 3; axis++) {
         Vector3f along = new Vector3f(corners[1 << axis]).sub(corners[0]);
         seen[axis * 2] = along.dot(corners[0]) > 0.0F;
         seen[axis * 2 + 1] = along.dot(corners[7]) < 0.0F;
      }

      if (effect.other()) {
         int tint = light(effect.tint(), 0.07F + 0.12F * flash, 0.0);
         class_4588 out = added.apply(WHITE);

         for (int axis = 0; axis < 3; axis++) {
            int u = 1 << (axis + 1) % 3;
            int v = 1 << (axis + 2) % 3;

            for (int side = 0; side < 2; side++) {
               int at = side << axis;
               // The two sides of an axis wind the other way round, so they are told apart by where they face.
               Vector3f[] face = side == 1
                  ? new Vector3f[]{corners[at], corners[at | u], corners[at | u | v], corners[at | v]}
                  : new Vector3f[]{corners[at], corners[at | v], corners[at | u | v], corners[at | u]};
               quad(out, flat(), face, null, new int[]{tint, tint, tint, tint}, 1);
            }
         }
      }

      double now = System.nanoTime() / 1.0E9;
      float glow = effect.second() / 10.0F;

      // Light around the lines, a thin shadow that keeps them visible on bright blocks, then the lines themselves
      for (int pass = glow > 0.0F ? 0 : 1; pass < 3; pass++) {
         if (pass == 1 && hides) {
            // On the dark stage it would only show at the ends.
            continue;
         }

         class_4588 out = pass == 0 ? added.apply(GLOW) : painted.apply(SOFT);
         float wide = effect.amount() * wider * (pass == 0 ? 6.0F : pass == 1 ? 3.6F : 2.4F);

         for (int corner = 0; corner < 8; corner++) {
            if (pass == 0 && hides && (seen[corner & 1] || seen[2 + (corner >> 1 & 1)] || seen[4 + (corner >> 2 & 1)])) {
               // Fills the gap between the ends of the wide lines
               float half = -corners[corner].z * 1.4F / Math.max(1, FrTlean.mc.method_22683().method_4506()) * wide;
               billboard(out, corners[corner], half, 0.0F, light(effect.tint(), glow * shine(corner, 0.0F, now) * 0.55F, corner / 8.0 + now * 0.1));
            }

            for (int axis = 0; axis < 3; axis++) {
               int u = (axis + 1) % 3;
               int v = (axis + 2) % 3;
               if ((corner >> axis & 1) == 0 && (!hides || seen[u * 2 + (corner >> u & 1)] || seen[v * 2 + (corner >> v & 1)])) {
                  // The shadow lies a little further back, or the two would fight for the same spot.
                  float back = pass == 1 ? 1.008F : 1.0F;
                  Vector3f a = new Vector3f(corners[corner]).mul(back);
                  Vector3f b = new Vector3f(corners[corner | 1 << axis]).mul(back);
                  int parts = pass == 1 ? 1 : 6;

                  for (int i = 0; i < parts; i++) {
                     float from = shine(corner, (float)i / parts, now);
                     float next = shine(corner, (i + 1.0F) / parts, now);
                     double hue = corner / 8.0 + now * 0.1;
                     beam(
                        out, new Vector3f(a).lerp(b, (float)i / parts), new Vector3f(a).lerp(b, (i + 1.0F) / parts), wide,
                        pass == 0 ? light(effect.tint(), glow * from * 0.8F, hue) : pass == 1 ? 0x8C000000 : paint(effect.tint(), 0.75F + 0.25F * from, hue),
                        pass == 0 ? light(effect.tint(), glow * next * 0.8F, hue) : pass == 1 ? 0x8C000000 : paint(effect.tint(), 0.75F + 0.25F * next, hue)
                     );
                  }
               }
            }
         }

         done.run();
      }
   }

   /** A gleam that wanders over the whole box from one corner to the opposite one. */
   private static float shine(int corner, float along, double now) {
      float at = ((corner & 1) + (corner >> 1 & 1) + (corner >> 2 & 1) + along) / 3.0F;
      float run = (float)(now * 0.55 % 1.0) * 1.8F - 0.4F;
      return 0.35F + 0.65F * (float)Math.exp(-Math.pow((at - run) / 0.17F, 2.0));
   }
}
