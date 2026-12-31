package dev.lvstrng.FrTlean.cosmetics;

import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.modules.cosmetics.KillEffect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2824;
import net.minecraft.class_2885;
import net.minecraft.class_2960;
import net.minecraft.class_3966;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_5602;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_742;
import net.minecraft.class_746;
import net.minecraft.class_761;
import net.minecraft.class_8685;
import net.minecraft.class_2824.class_5908;
import net.minecraft.class_4587.class_4665;
import net.minecraft.class_4597.class_4598;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class KillEffects implements TickListener, GameRenderListener, PacketSendListener {
   private static KillEffects instance;
   static final class_2960 WHITE = CosmeticsDraw.WHITE;
   static final int FULL_BRIGHT = 15728880;
   private final Map<Integer, Long> recent = new HashMap<>();
   private final Set<Integer> triggered = new HashSet<>();
   private static final Map<Integer, Long> HIDDEN = new HashMap<>();
   private final List<KillEffects.Effect> active = new ArrayList<>();
   private final Random random = new Random();
   private class_591 wide;
   private class_591 slim;
   private long lastFrame;
   private KillEffect.Kind lastPicked;

   private KillEffects() {
   }

   public static synchronized void ensure() {
      if (instance == null) {
         instance = new KillEffects();
         FrTlean.INSTANCE.getEventManager().add(TickListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(GameRenderListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(PacketSendListener.class, instance);
      }
   }

   public static boolean hide(Object var0) {
      if (var0 instanceof class_1297 var1 && !HIDDEN.isEmpty()) {
         Long var2 = HIDDEN.get(var1.method_5628());
         return var2 != null && System.currentTimeMillis() < var2;
      } else {
         return false;
      }
   }

   /** Reads and builds what an effect needs before it is needed. */
   public static void prepare(KillEffect.Kind kind) {
      switch (kind) {
         case SHUTTLE -> KillModels.prepare();
         case EYES -> {
            Doll.load();
            ChromeEye.load();
         }
         default -> {
         }
      }
   }

   public static void preview(KillEffect.Kind var0) {
      ensure();
      prepare(var0);
      class_746 var1 = FrTlean.mc.field_1724;
      if (var1 != null) {
         double var2 = Math.toRadians(var1.method_36454());
         class_243 var4 = Mc.pos(var1).method_1031(-Math.sin(var2) * 3.2, 0.0, Math.cos(var2) * 3.2);
         instance.start(var0, var1, var4, Mc.pos(var1), -1);
      }
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent var1) {
      if (FrTlean.mc.field_1724 != null && FrTlean.mc.field_1687 != null) {
         if (var1.packet instanceof class_2824 var2) {
            var2.method_34209(new class_5908() {
               public void method_34219(class_1268 var1) {
               }

               public void method_34220(class_1268 var1, class_243 var2x) {
               }

               public void method_34218() {
                  if (FrTlean.mc.field_1765 instanceof class_3966 var1x) {
                     class_1297 var3 = var1x.method_17782();
                     if (var3 instanceof class_1657) {
                        KillEffects.this.recent.put(var3.method_5628(), System.currentTimeMillis());
                     } else {
                        KillEffects.this.markNear(Mc.pos(var3), 7.0);
                     }
                  }
               }
            });
         } else if (var1.packet instanceof class_2885 && FrTlean.mc.field_1765 != null) {
            this.markNear(FrTlean.mc.field_1765.method_17784(), 7.0);
         }
      }
   }

   private void markNear(class_243 var1, double var2) {
      long var4 = System.currentTimeMillis();

      for (class_1657 var7 : FrTlean.mc.field_1687.method_18456()) {
         if (var7 != FrTlean.mc.field_1724 && Mc.pos(var7).method_1022(var1) <= var2) {
            this.recent.put(var7.method_5628(), var4);
         }
      }
   }

   @Override
   public void onTick() {
      if (FrTlean.mc.field_1687 != null && FrTlean.mc.field_1724 != null) {
         long var1 = System.currentTimeMillis();
         this.recent.values().removeIf(var2 -> var1 - var2 > 4000L);
         HIDDEN.values().removeIf(var2 -> var1 > var2);
         if (KillEffect.anyOn()) {
            HashSet var3 = new HashSet();

            for (class_1657 var5 : FrTlean.mc.field_1687.method_18456()) {
               int var6 = var5.method_5628();
               var3.add(var6);
               if (var5 != FrTlean.mc.field_1724
                  && !this.triggered.contains(var6)
                  && this.recent.containsKey(var6)
                  && (var5.method_29504() || var5.field_6213 > 0 || var5.method_6032() <= 0.0F)
                  && var5 instanceof class_742 var7) {
                  this.triggered.add(var6);
                  KillEffect.Kind var8 = this.pick();
                  if (var8 != null) {
                     this.start(var8, var7, Mc.pos(var7), Mc.pos(FrTlean.mc.field_1724), var6);
                  }
               }
            }

            this.triggered.retainAll(var3);
         }
      } else {
         this.active.clear();
         this.recent.clear();
         this.triggered.clear();
         HIDDEN.clear();
      }
   }

   private KillEffect.Kind pick() {
      ArrayList var1 = new ArrayList();

      for (KillEffect.Kind var5 : KillEffect.Kind.values()) {
         if (KillEffect.isOn(var5)) {
            var1.add(var5);
         }
      }

      if (var1.isEmpty()) {
         return null;
      } else {
         if (var1.size() > 1 && this.lastPicked != null) {
            var1.remove(this.lastPicked);
         }

         this.lastPicked = (KillEffect.Kind)var1.get(this.random.nextInt(var1.size()));
         return this.lastPicked;
      }
   }

   private void start(KillEffect.Kind var1, class_742 var2, class_243 var3, class_243 var4, int var5) {
      class_8685 var6 = var2.method_52814();
      boolean var7 = Mc.slim(var6);
      KillEffects.Snapshot var8 = new KillEffects.Snapshot(var3, var2.field_6283, Mc.skinTexture(var6), var7, var4);
      long var9 = this.random.nextLong();

      KillEffects.Effect var11 = switch (var1) {
         case SHUTTLE -> new KillScenes.Shuttle(var8, var9);
         case GOLD -> new KillScenes.Statue(var8, var9);
         case EYES -> new KillScenes.Eyes(var8, var9);
      };
      this.active.add(var11);
      if (var5 >= 0) {
         HIDDEN.put(var5, System.currentTimeMillis() + (long)(var11.duration() * 1000.0) + 1500L);
      }
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent var1) {
      if (!this.active.isEmpty() && FrTlean.mc.field_1687 != null) {
         long var2 = System.nanoTime();
         float var4 = this.lastFrame == 0L ? 0.016F : Math.min(0.05F, (float)(var2 - this.lastFrame) / 1.0E9F);
         this.lastFrame = var2;
         class_4598 var5 = FrTlean.mc.method_22940().method_23000();
         Iterator var6 = this.active.iterator();

         while (var6.hasNext()) {
            KillEffects.Effect var7 = (KillEffects.Effect)var6.next();
            var7.advance(var4);
            if (var7.time >= var7.duration()) {
               var6.remove();
            } else {
               try {
                  var7.render(this, var5);
               } catch (Throwable var9) {
               }
            }
         }

         HALOS.draw(var5, null);
         HALOS.clear();
         var5.method_22993();
      } else {
         this.lastFrame = 0L;
      }
   }

   static class_4587 at(class_243 var0) {
      class_4184 var1 = FrTlean.mc.field_1773.method_19418();
      class_4587 var2 = new class_4587();
      var2.method_22907(new Quaternionf().rotationX((float)Math.toRadians(var1.method_19329())));
      var2.method_22907(new Quaternionf().rotationY((float)Math.toRadians(var1.method_19330() + 180.0F)));
      class_243 var3 = Mc.camPos(var1);
      var2.method_22904(var0.field_1352 - var3.field_1352, var0.field_1351 - var3.field_1351, var0.field_1350 - var3.field_1350);
      return var2;
   }

   /** Turns directions into those of the world. The camera is part of the pose, but the lamps of the game stand still. */
   static Matrix3f facing(class_4665 entry) {
      class_4184 camera = FrTlean.mc.field_1773.method_19418();
      return new Matrix3f()
         .rotateY((float)-Math.toRadians(camera.method_19330() + 180.0F))
         .rotateX((float)-Math.toRadians(camera.method_19329()))
         .mul(entry.method_23762());
   }

   /** Light around the models, four corners to a piece; black adds nothing. */
   static Canvas.Pen halo() {
      return HALOS.pen(WHITE, true);
   }

   static int lightAt(class_243 var0) {
      try {
         return class_761.method_23794(
            FrTlean.mc.field_1687, new class_2338((int)Math.floor(var0.field_1352), (int)Math.floor(var0.field_1351 + 0.5), (int)Math.floor(var0.field_1350))
         );
      } catch (Throwable var2) {
         return 15728880;
      }
   }

   /** The light around all models of a frame. It is handed over in one go after them. */
   private static final Canvas HALOS = new Canvas(false);
   private static final Vector3f CORNER = new Vector3f();
   private static final float[] FACE = new float[12];

   /** Writes the corners of a face as the viewer sees them; of a face with three, the last one twice. */
   private static void corners(Matrix4f turn, float[] from) {
      for (int i = 0; i < 4; i++) {
         int k = Math.min(i, from.length / 3 - 1) * 3;
         turn.transformPosition(CORNER.set(from[k], from[k + 1], from[k + 2]));
         FACE[i * 3] = CORNER.x;
         FACE[i * 3 + 1] = CORNER.y;
         FACE[i * 3 + 2] = CORNER.z;
      }
   }

   /** Whether all corners of a face clearly look away from the eye. */
   private static boolean away(float[] at, float[] facing, int from, Vector3f eye) {
      for (int k = from; k < from + 12; k += 3) {
         float x = at[k] - eye.x;
         float y = at[k + 1] - eye.y;
         float z = at[k + 2] - eye.z;
         float off = x * facing[k] + y * facing[k + 1] + z * facing[k + 2];
         if (off <= 0.0F || off * off < 0.02F * (x * x + y * y + z * z)) {
            return false;
         }
      }

      return true;
   }

   static void mesh(class_4587 pose, class_4597 buffers, Mesh mesh, int light, float glow) {
      pose.method_22903();
      pose.method_22905(-0.0625F, -0.0625F, 0.0625F);
      class_4665 entry = pose.method_23760();
      Matrix4f turn = entry.method_23761();
      Matrix3f normals = facing(entry);
      class_4588 out = Draw.buffer(buffers, Draw.meshLayer(WHITE));

      Mesh.Packed all = mesh.packed();
      float[] at = all.at;
      float[] facing = all.facing;
      Vector3f eye = mesh.solid ? new Matrix4f(turn).invert().transformPosition(new Vector3f()) : null;

      for (int f = 0; f < all.faces; f++) {
         if (eye != null && away(at, facing, f * 12, eye)) {
            continue;
         }

         int lit = all.lit[f] ? FULL_BRIGHT : light;

         for (int k = f * 12; k < f * 12 + 12; k += 3) {
            float x = at[k];
            float y = at[k + 1];
            float z = at[k + 2];
            // Corners of a flat face share their direction
            if (k == f * 12 || facing[k] != facing[k - 3] || facing[k + 1] != facing[k - 2] || facing[k + 2] != facing[k - 1]) {
               normals.transform(CORNER.set(facing[k], facing[k + 1], facing[k + 2])).normalize();
            }

            out.method_23919(
               turn.m00() * x + turn.m10() * y + turn.m20() * z + turn.m30(),
               turn.m01() * x + turn.m11() * y + turn.m21() * z + turn.m31(),
               turn.m02() * x + turn.m12() * y + turn.m22() * z + turn.m32(),
               all.tint[k / 3], 0.5F, 0.5F, class_4608.field_21444, lit, CORNER.x, CORNER.y, CORNER.z
            );
         }
      }

      if (!mesh.haloPos.isEmpty() && glow > 0.01F) {
         Canvas.Pen halo = HALOS.pen(WHITE, true);

         for (int f = 0; f < mesh.haloPos.size(); f++) {
            corners(turn, mesh.haloPos.get(f));
            int[] color = mesh.haloCol.get(f);

            for (int i = 0; i < 4; i++) {
               int argb = color[Math.min(i, 2)];
               float part = (argb >>> 24) / 255.0F * glow;
               halo.add(
                  FACE[i * 3], FACE[i * 3 + 1], FACE[i * 3 + 2], 0.5F, 0.5F,
                  0xFF000000 | (int)((argb >> 16 & 0xFF) * part) << 16 | (int)((argb >> 8 & 0xFF) * part) << 8 | (int)((argb & 0xFF) * part)
               );
            }
         }
      }

      pose.method_22909();
   }

   class_591 model(boolean var1) {
      if (var1) {
         if (this.slim == null) {
            this.slim = new class_591(FrTlean.mc.method_31974().method_32072(class_5602.field_27581), true);
         }

         return this.slim;
      } else {
         if (this.wide == null) {
            this.wide = new class_591(FrTlean.mc.method_31974().method_32072(class_5602.field_27577), false);
         }

         return this.wide;
      }
   }

   static void reset(class_630 var0, float var1, float var2, float var3) {
      var0.field_3657 = var1;
      var0.field_3656 = var2;
      var0.field_3655 = var3;
      var0.field_3654 = 0.0F;
      var0.field_3675 = 0.0F;
      var0.field_3674 = 0.0F;
      var0.field_37938 = 1.0F;
      var0.field_37939 = 1.0F;
      var0.field_37940 = 1.0F;
      var0.field_3665 = true;
      var0.field_38456 = false;
   }

   static class_630[] parts(class_591 var0, KillEffects.Piece var1) {
      class_630[] all = switch (var1) {
         case HEAD -> new class_630[]{var0.field_3398, var0.field_3394};
         case BODY -> new class_630[]{var0.field_3391, var0.field_3483};
         case RIGHT_ARM -> new class_630[]{var0.field_3401, var0.field_3486};
         case LEFT_ARM -> new class_630[]{var0.field_27433, var0.field_3484};
         case RIGHT_LEG -> new class_630[]{var0.field_3392, var0.field_3479};
         case LEFT_LEG -> new class_630[]{var0.field_3397, var0.field_3482};
      };
      return Mc.NESTED_OVERLAYS ? new class_630[]{all[0]} : all;
   }

   static float[] pivot(KillEffects.Piece var0, boolean var1) {
      return switch (var0) {
         case HEAD, BODY -> new float[]{0.0F, 0.0F, 0.0F};
         case RIGHT_ARM -> new float[]{-5.0F, var1 ? 2.5F : 2.0F, 0.0F};
         case LEFT_ARM -> new float[]{5.0F, var1 ? 2.5F : 2.0F, 0.0F};
         case RIGHT_LEG -> new float[]{-1.9F, 12.0F, 0.0F};
         case LEFT_LEG -> new float[]{1.9F, 12.0F, 0.0F};
      };
   }

   /** The player as a figure, its feet on the origin. The limbs hang as loosely as asked for. */
   void body(class_4587 pose, class_4597 buffers, KillEffects.Snapshot of, int light, float limp) {
      class_591 model = this.model(of.slim);
      class_4588 out = Draw.buffer(buffers, Draw.entityLayer(of.skin));
      pose.method_22903();
      pose.method_22905(-0.9375F, -0.9375F, 0.9375F);
      pose.method_22904(0.0, -1.501, 0.0);
      float sway = (float)Math.sin(System.nanoTime() / 2.4E8) * 0.12F * limp;

      for (KillEffects.Piece piece : KillEffects.Piece.values()) {
         float[] at = pivot(piece, of.slim);
         float[] turn = switch (piece) {
            case HEAD -> new float[]{0.55F * limp, 0.0F, sway};
            case BODY -> new float[3];
            case RIGHT_ARM -> new float[]{-0.35F * limp + sway, 0.0F, 0.18F * limp};
            case LEFT_ARM -> new float[]{-0.20F * limp - sway, 0.0F, -0.18F * limp};
            case RIGHT_LEG -> new float[]{0.22F * limp - sway, 0.0F, 0.06F * limp};
            case LEFT_LEG -> new float[]{-0.18F * limp + sway, 0.0F, -0.06F * limp};
         };

         for (class_630 part : parts(model, piece)) {
            reset(part, at[0], at[1], at[2]);
            part.field_3654 = turn[0];
            part.field_3675 = turn[1];
            part.field_3674 = turn[2];
            part.method_22699(pose, out, light, class_4608.field_21444, -1);
         }
      }

      pose.method_22909();
   }

   static float clamp01(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }

   static float phase(float var0, float var1, float var2) {
      return clamp01((var0 - var1) / var2);
   }

   static float easeOutCubic(float var0) {
      float var1 = 1.0F - var0;
      return 1.0F - var1 * var1 * var1;
   }

   static float easeInCubic(float var0) {
      return var0 * var0 * var0;
   }

   static float easeInOutSine(float var0) {
      return (float)(-(Math.cos(Math.PI * var0) - 1.0) / 2.0);
   }

   /** Moves and draws the small things of an effect. */
   static void particles(List<KillEffects.Particle> all, float now, float step, class_4597 buffers, int light) {
      all.removeIf(one -> now - one.born > one.life);

      for (KillEffects.Particle one : all) {
         float age = now - one.born;
         float t = age / one.life;
         double slow = Math.pow(one.kind == Sort.SMOKE ? 0.05 : 0.45, step);

         for (int i = 0; i < 3; i++) {
            one.p[i] += one.v[i] * step;
            one.v[i] *= i == 1 && one.kind == Sort.CRUMB ? 1.0 : slow;
         }

         if (one.kind == Sort.CRUMB) {
            one.v[1] -= 16.0 * step;
            if (one.p[1] < one.floor && one.v[1] < 0.0) {
               one.p[1] = one.floor;
               one.v[1] *= -0.35;
               one.v[0] *= 0.6;
               one.v[2] *= 0.6;
            }
         }

         float size = one.size * switch (one.kind) {
            case SMOKE -> (0.45F + 0.55F * easeOutCubic(Math.min(1.0F, t * 3.0F))) * (1.0F - easeInCubic(t));
            case CRUMB -> t < 0.7F ? 1.0F : (1.0F - t) / 0.3F;
            case SPARK -> 1.0F - t;
         };
         if (size < 0.004F) {
            continue;
         }

         class_4587 pose = at(new class_243(one.p[0], one.p[1], one.p[2]));
         pose.method_22907(new Quaternionf().rotationYXZ(one.spin * age, one.spin * 0.6F * age, 0.0F));
         // The cloud and the crumb are one unit wide, the spark is one block
         float scale = one.kind == Sort.SPARK ? size : size * 16.0F;
         pose.method_22905(scale, scale, scale);
         mesh(pose, buffers, switch (one.kind) {
            case SMOKE -> KillModels.smoke();
            case CRUMB -> KillModels.crumb();
            case SPARK -> KillModels.spark(one.color);
         }, one.kind == Sort.SPARK ? FULL_BRIGHT : light, 1.0F - t);
      }
   }

   enum Sort { SMOKE, CRUMB, SPARK }

   abstract static class Effect {
      final KillEffects.Snapshot s;
      final Random rnd;
      float time;

      Effect(KillEffects.Snapshot var1, long var2) {
         this.s = var1;
         this.rnd = new Random(var2);
      }

      void advance(float var1) {
         this.time += var1;
      }

      abstract float duration();

      abstract void render(KillEffects var1, class_4598 var2);
   }

   static final class Particle {
      final double[] p;
      final double[] v;
      final float born;
      final float life;
      final float size;
      final float spin;
      final Sort kind;
      final int color;
      final double floor;

      Particle(Sort kind, class_243 at, class_243 speed, float born, float life, float size, float spin, int color, double floor) {
         this.p = new double[]{at.field_1352, at.field_1351, at.field_1350};
         this.v = new double[]{speed.field_1352, speed.field_1351, speed.field_1350};
         this.born = born;
         this.life = life;
         this.size = size;
         this.spin = spin;
         this.kind = kind;
         this.color = color;
         this.floor = floor;
      }
   }

   static enum Piece {
      HEAD,
      BODY,
      RIGHT_ARM,
      LEFT_ARM,
      RIGHT_LEG,
      LEFT_LEG;
   }

   record Snapshot(class_243 pos, float bodyYaw, class_2960 skin, boolean slim, class_243 killer) {
   }
}
