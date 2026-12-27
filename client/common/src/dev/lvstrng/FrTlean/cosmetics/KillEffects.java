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
   private static final int FULL_BRIGHT = 15728880;
   private final Map<Integer, Long> recent = new HashMap<>();
   private final Set<Integer> triggered = new HashSet<>();
   private static final Map<Integer, Long> HIDDEN = new HashMap<>();
   private final List<KillEffects.Effect> active = new ArrayList<>();
   private final Random random = new Random();
   private class_591 wide;
   private class_591 slim;
   private long lastFrame;
   private boolean alternate;
   private KillEffect.Kind lastPicked;
   static final Mesh EMBER = makeEmber();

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

   public static void preview(KillEffect.Kind var0) {
      ensure();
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

      Object var11 = switch (var1) {
         case WASHING_MACHINE -> new KillEffects.Washer(var8, var9);
         case LIMB_BURST -> new KillEffects.LimbBurst(var8, var9);
         default -> MoreKillEffects.create(var1, var8, var9);
      };
      this.active.add((KillEffects.Effect)var11);
      if (var5 >= 0) {
         HIDDEN.put(var5, System.currentTimeMillis() + (long)(((KillEffects.Effect)var11).duration() * 1000.0) + 1500L);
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

   /** Writes the three corners of a face as the viewer sees them; the fourth is the third again. */
   private static void corners(Matrix4f turn, float[] from) {
      for (int i = 0; i < 4; i++) {
         int k = Math.min(i, 2) * 3;
         turn.transformPosition(CORNER.set(from[k], from[k + 1], from[k + 2]));
         FACE[i * 3] = CORNER.x;
         FACE[i * 3 + 1] = CORNER.y;
         FACE[i * 3 + 2] = CORNER.z;
      }
   }

   static void mesh(class_4587 pose, class_4597 buffers, Mesh mesh, int light, float glow) {
      pose.method_22903();
      pose.method_22905(-0.0625F, -0.0625F, 0.0625F);
      class_4665 entry = pose.method_23760();
      Matrix4f turn = entry.method_23761();
      Matrix3f normals = entry.method_23762();
      class_4588 out = Draw.buffer(buffers, Draw.meshLayer(WHITE));

      for (int f = 0; f < mesh.pos.size(); f++) {
         corners(turn, mesh.pos.get(f));
         float[] facing = mesh.nrm.get(f);
         int[] color = mesh.col.get(f);
         int lit = mesh.glow.get(f) ? FULL_BRIGHT : light;

         for (int i = 0; i < 4; i++) {
            int k = Math.min(i, 2);
            normals.transform(CORNER.set(facing[k * 3], facing[k * 3 + 1], facing[k * 3 + 2])).normalize();
            out.method_23919(
               FACE[i * 3], FACE[i * 3 + 1], FACE[i * 3 + 2], color[k], 0.5F, 0.5F, class_4608.field_21444, lit, CORNER.x, CORNER.y, CORNER.z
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

   static float[] center(KillEffects.Piece var0, boolean var1) {
      return switch (var0) {
         case HEAD -> new float[]{0.0F, -4.0F, 0.0F};
         case BODY -> new float[]{0.0F, 6.0F, 0.0F};
         case RIGHT_ARM -> new float[]{var1 ? -0.5F : -1.0F, 4.0F, 0.0F};
         case LEFT_ARM -> new float[]{var1 ? 0.5F : 1.0F, 4.0F, 0.0F};
         case RIGHT_LEG, LEFT_LEG -> new float[]{0.0F, 6.0F, 0.0F};
      };
   }

   void body(class_4587 var1, class_4597 var2, KillEffects.Snapshot var3, int var4) {
      this.body(var1, var2, var3, var4, -1);
   }

   void body(class_4587 var1, class_4597 var2, KillEffects.Snapshot var3, int var4, int var5) {
      class_591 var6 = this.model(var3.slim);
      class_4588 var7 = Draw.buffer(var2, Draw.entityLayer(var3.skin));
      var1.method_22903();
      var1.method_22905(-1.0F, -1.0F, 1.0F);
      var1.method_22904(0.0, -1.501, 0.0);

      for (KillEffects.Piece var11 : KillEffects.Piece.values()) {
         float[] var12 = pivot(var11, var3.slim);

         for (class_630 var16 : parts(var6, var11)) {
            reset(var16, var12[0], var12[1], var12[2]);
            var16.method_22699(var1, var7, var4, class_4608.field_21444, var5);
         }
      }

      var1.method_22909();
   }

   void piece(class_4587 var1, class_4597 var2, KillEffects.Snapshot var3, KillEffects.Piece var4, int var5) {
      class_591 var6 = this.model(var3.slim);
      class_4588 var7 = Draw.buffer(var2, Draw.entityLayer(var3.skin));
      float[] var8 = center(var4, var3.slim);
      var1.method_22903();
      var1.method_22905(-1.0F, -1.0F, 1.0F);
      var1.method_22904(-var8[0] / 16.0, -var8[1] / 16.0, -var8[2] / 16.0);

      for (class_630 var12 : parts(var6, var4)) {
         reset(var12, 0.0F, 0.0F, 0.0F);
         var12.method_22698(var1, var7, var5, class_4608.field_21444);
      }

      var1.method_22909();
   }

   static float clamp01(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }

   static float phase(float var0, float var1, float var2) {
      return clamp01((var0 - var1) / var2);
   }

   static float easeOutBack(float var0) {
      float var1 = 1.70158F;
      float var2 = var1 + 1.0F;
      return 1.0F + var2 * (float)Math.pow(var0 - 1.0F, 3.0) + var1 * (float)Math.pow(var0 - 1.0F, 2.0);
   }

   static float easeInBack(float var0) {
      float var1 = 1.70158F;
      float var2 = var1 + 1.0F;
      return var2 * var0 * var0 * var0 - var1 * var0 * var0;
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

   static float spring(float var0, float var1, float var2) {
      return var0 < 0.0F ? 0.0F : (float)(Math.exp(-var2 * var0) * Math.cos(var1 * var0));
   }

   private static Mesh makeEmber() {
      Mesh var0 = new Mesh();
      CosmeticModels.flare(var0, Mesh.v(0.0, 0.0, 0.0), 16.0, -20416);
      CosmeticModels.glowBall(var0, Mesh.v(0.0, 0.0, 0.0), 9.0, -1593876464);
      return var0;
   }

   static void particles(List<KillEffects.Particle> var0, float var1, float var2, class_4597 var3, int var4) {
      Iterator var5 = var0.iterator();

      while (var5.hasNext()) {
         KillEffects.Particle var6 = (KillEffects.Particle)var5.next();
         float var7 = var1 - var6.born;
         if (!(var7 < 0.0F)) {
            if (var7 > var6.life) {
               var5.remove();
            } else {
               float var8 = var7 / var6.life;
               var6.p[0] = var6.p[0] + var6.v[0] * var2;
               var6.p[1] = var6.p[1] + var6.v[1] * var2;
               var6.p[2] = var6.p[2] + var6.v[2] * var2;
               double var9 = var6.kind == 1 ? 0.9 : 0.97;
               var6.v[0] = var6.v[0] * Math.pow(var9, var2 * 20.0);
               var6.v[2] = var6.v[2] * Math.pow(var9, var2 * 20.0);
               if (var6.kind == 2 || var6.kind == 3 || var6.kind == 4) {
                  var6.v[1] = var6.v[1] - (var6.kind == 4 ? 3.0 : 9.0) * var2;
               }

               if (var6.kind == 5 || var6.kind == 6) {
                  var6.v[1] = var6.v[1] + 0.8 * var2;
               }

               float var11;
               Mesh var12;
               if (var6.kind == 0) {
                  var12 = KillModels.bubble();
                  var11 = var6.size * (0.4F + 0.6F * easeOutCubic(Math.min(1.0F, var8 * 3.0F))) * (var8 > 0.9F ? 1.0F + (var8 - 0.9F) * 4.0F : 1.0F);
                  if (var8 > 0.97F) {
                     continue;
                  }
               } else if (var6.kind == 1) {
                  var12 = KillModels.cloud();
                  var11 = var6.size * (var8 < 0.25F ? easeOutBack(var8 / 0.25F) : 1.0F - easeInCubic((var8 - 0.25F) / 0.75F));
               } else if (var6.kind == 3) {
                  var12 = FxModels.shard();
                  var11 = var6.size * (var8 < 0.75F ? 1.0F : 1.0F - (var8 - 0.75F) / 0.25F);
               } else if (var6.kind == 4) {
                  var12 = FxModels.confetti(var6.color);
                  var11 = var6.size * (var8 < 0.85F ? 1.0F : 1.0F - (var8 - 0.85F) / 0.15F);
               } else if (var6.kind == 5) {
                  var12 = FxModels.ash();
                  var11 = var6.size * (0.5F + 0.8F * var8) * (1.0F - var8);
               } else {
                  if (var6.kind == 6) {
                     class_4587 var15 = at(new class_243(var6.p[0], var6.p[1], var6.p[2]));
                     float var16 = var6.size * (1.0F - var8);
                     var15.method_22905(var16, var16, var16);
                     mesh(var15, var3, EMBER, 15728880, 1.0F - var8 * 0.5F);
                     continue;
                  }

                  var12 = KillModels.star();
                  var11 = var6.size * (var8 < 0.15F ? easeOutBack(var8 / 0.15F) : 1.0F - easeInBack((var8 - 0.15F) / 0.85F) * 0.98F);
               }

               if (!(var11 <= 0.002F)) {
                  class_4587 var13 = at(new class_243(var6.p[0], var6.p[1], var6.p[2]));
                  var13.method_22907(new Quaternionf().rotationYXZ(var6.spin * var7, var6.spin * 0.6F * var7, 0.0F));
                  float var14 = var6.kind == 0 ? 1.0F + 0.08F * (float)Math.sin(var7 * 18.0F) : 1.0F;
                  var13.method_22905(var11 * var14, var11 / var14, var11 * var14);
                  mesh(var13, var3, var12, var6.kind != 2 && var6.kind != 4 ? var4 : 15728880, 1.0F - var8);
               }
            }
         }
      }
   }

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

   static final class LimbBurst extends KillEffects.Effect {
      static final float DURATION = 3.4F;
      final List<KillEffects.Particle> parts = new ArrayList<>();
      final KillEffects.Piece[] pieces = KillEffects.Piece.values();
      final double[][] pos = new double[6][];
      final double[][] vel = new double[6][];
      final float[][] axis = new float[6][];
      final float[] angle = new float[6];
      final float[] angVel = new float[6];
      final float[] landedAt = new float[6];
      final float[] lastBounce = new float[6];
      final double ground;
      float lastTime;
      boolean started;

      LimbBurst(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
         this.ground = var1.pos.field_1351;
         double var4 = Math.toRadians(180.0F - var1.bodyYaw);
         double var6 = Math.cos(var4);
         double var8 = Math.sin(var4);

         for (int var10 = 0; var10 < 6; var10++) {
            KillEffects.Piece var11 = this.pieces[var10];
            float[] var12 = KillEffects.pivot(var11, var1.slim);
            float[] var13 = KillEffects.center(var11, var1.slim);
            double var14 = -(var12[0] + var13[0]) / 16.0;
            double var16 = 1.501 - (var12[1] + var13[1]) / 16.0;
            double var18 = var14 * var6;
            double var20 = -var14 * var8;
            this.pos[var10] = new double[]{var1.pos.field_1352 + var18, var1.pos.field_1351 + var16, var1.pos.field_1350 + var20};
            double var22 = var18;
            double var24 = var20;
            double var26 = Math.sqrt(var18 * var18 + var20 * var20);
            if (var26 < 0.05) {
               double var28 = this.rnd.nextDouble() * Math.PI * 2.0;
               var22 = Math.cos(var28);
               var24 = Math.sin(var28);
               var26 = 1.0;
            }

            double var36 = var11 == KillEffects.Piece.BODY ? 1.0 : 2.4 + this.rnd.nextDouble() * 1.3;
            double var30 = var11 == KillEffects.Piece.HEAD ? 7.2 : (var11 == KillEffects.Piece.BODY ? 4.2 : 4.6 + this.rnd.nextDouble() * 1.8);
            this.vel[var10] = new double[]{var22 / var26 * var36 + (this.rnd.nextDouble() - 0.5), var30, var24 / var26 * var36 + (this.rnd.nextDouble() - 0.5)};
            float var32 = this.rnd.nextFloat() - 0.5F;
            float var33 = this.rnd.nextFloat() - 0.5F;
            float var34 = this.rnd.nextFloat() - 0.5F;
            float var35 = (float)Math.sqrt(var32 * var32 + var33 * var33 + var34 * var34) + 1.0E-4F;
            this.axis[var10] = new float[]{var32 / var35, var33 / var35, var34 / var35};
            this.angVel[var10] = (float)Math.toRadians(420 + this.rnd.nextInt(520)) * (this.rnd.nextBoolean() ? 1 : -1);
            this.landedAt[var10] = -1.0F;
            this.lastBounce[var10] = -10.0F;
         }
      }

      @Override
      float duration() {
         return 3.4F;
      }

      static float halfHeight(KillEffects.Piece var0) {
         return var0 == KillEffects.Piece.HEAD ? 0.25F : (var0 == KillEffects.Piece.BODY ? 0.3F : 0.22F);
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, Math.min(0.05F, var3 - this.lastTime));
         this.lastTime = var3;
         int var5 = KillEffects.lightAt(this.s.pos);
         if (!this.started) {
            this.started = true;
            class_243 var6 = this.s.pos.method_1031(0.0, 1.0, 0.0);

            for (int var7 = 0; var7 < 7; var7++) {
               double var8 = (Math.PI * 2) * var7 / 7.0;
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var6.field_1352, var6.field_1351, var6.field_1350},
                        new double[]{Math.cos(var8) * 2.2, 0.3 + this.rnd.nextDouble(), Math.sin(var8) * 2.2},
                        0.0F,
                        0.7F,
                        0.38F + this.rnd.nextFloat() * 0.15F,
                        1.2F,
                        1
                     )
                  );
            }

            for (int var26 = 0; var26 < 10; var26++) {
               double var28 = this.rnd.nextDouble() * Math.PI * 2.0;
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var6.field_1352, var6.field_1351 + 0.2, var6.field_1350},
                        new double[]{Math.cos(var28) * 3.0, 3.0 + this.rnd.nextDouble() * 2.5, Math.sin(var28) * 3.0},
                        0.0F,
                        0.9F,
                        0.13F + this.rnd.nextFloat() * 0.08F,
                        7.0F,
                        2
                     )
                  );
            }
         }

         for (int var25 = 0; var25 < 6; var25++) {
            KillEffects.Piece var27 = this.pieces[var25];
            this.vel[var25][1] = this.vel[var25][1] - 20.0 * var4;
            this.pos[var25][0] = this.pos[var25][0] + this.vel[var25][0] * var4;
            this.pos[var25][1] = this.pos[var25][1] + this.vel[var25][1] * var4;
            this.pos[var25][2] = this.pos[var25][2] + this.vel[var25][2] * var4;
            this.angle[var25] = this.angle[var25] + this.angVel[var25] * var4;
            double var29 = this.ground + halfHeight(var27);
            if (this.pos[var25][1] < var29) {
               this.pos[var25][1] = var29;
               if (this.vel[var25][1] < -1.6) {
                  this.vel[var25][1] = -this.vel[var25][1] * 0.52;
                  this.lastBounce[var25] = var3;
               } else {
                  this.vel[var25][1] = 0.0;
               }

               this.vel[var25][0] = this.vel[var25][0] * 0.62;
               this.vel[var25][2] = this.vel[var25][2] * 0.62;
               this.angVel[var25] = (float)(this.angVel[var25] * 0.55);
               if (this.landedAt[var25] < 0.0F) {
                  this.landedAt[var25] = var3;
               }
            }

            float var10 = 2.55F + var25 * 0.08F;
            float var11 = KillEffects.phase(var3, var10, 0.32F);
            float var12 = var11 <= 0.0F
               ? 1.0F
               : (var11 < 0.35F ? 1.0F + 0.28F * KillEffects.easeOutCubic(var11 / 0.35F) : 1.28F * (1.0F - KillEffects.easeInBack((var11 - 0.35F) / 0.65F)));
            if (!(var11 >= 1.0F) && !(var12 <= 0.001F)) {
               if (var11 > 0.0F && var11 < 0.05F) {
                  this.parts.add(new KillEffects.Particle((double[])this.pos[var25].clone(), new double[]{0.0, 0.6, 0.0}, var3, 0.5F, 0.22F, 1.0F, 1));
               }

               float var13 = KillEffects.spring(var3 - this.lastBounce[var25], 30.0F, 8.0F) * 0.42F;
               double var14 = Math.sqrt(
                  this.vel[var25][0] * this.vel[var25][0] + this.vel[var25][1] * this.vel[var25][1] + this.vel[var25][2] * this.vel[var25][2]
               );
               float var16 = (float)Math.min(0.25, var14 * 0.025);
               class_4587 var17 = KillEffects.at(new class_243(this.pos[var25][0], this.pos[var25][1], this.pos[var25][2]));
               var17.method_22905(var12 * (1.0F + var13 * 0.6F - var16 * 0.3F), var12 * (1.0F - var13 + var16), var12 * (1.0F + var13 * 0.6F - var16 * 0.3F));
               var17.method_22907(new Quaternionf().rotationAxis(this.angle[var25], this.axis[var25][0], this.axis[var25][1], this.axis[var25][2]));
               var17.method_22907(new Quaternionf().rotationY((float)Math.toRadians(180.0F - this.s.bodyYaw)));
               var1.piece(var17, var2, this.s, var27, var5);
               if (var27 == KillEffects.Piece.HEAD && this.landedAt[var25] >= 0.0F && var11 <= 0.0F) {
                  float var18 = var3 - this.landedAt[var25];
                  float var19 = KillEffects.easeOutBack(Math.min(1.0F, var18 / 0.3F));

                  for (int var20 = 0; var20 < 3; var20++) {
                     double var21 = var18 * 6.5 + var20 * Math.PI * 2.0 / 3.0;
                     class_4587 var23 = KillEffects.at(
                        new class_243(
                           this.pos[var25][0] + Math.cos(var21) * 0.38,
                           this.pos[var25][1] + 0.42 + Math.sin(var21 * 2.0) * 0.04,
                           this.pos[var25][2] + Math.sin(var21) * 0.38
                        )
                     );
                     var23.method_22907(new Quaternionf().rotationY((float)var21 * 2.0F));
                     float var24 = 0.09F * var19;
                     var23.method_22905(var24, var24, var24);
                     KillEffects.mesh(var23, var2, KillModels.star(), 15728880, 1.0F);
                  }
               }
            }
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }

   static final class Particle {
      final double[] p;
      final double[] v;
      final float born;
      final float life;
      final float size;
      final float spin;
      final int kind;
      int color;

      Particle(double[] var1, double[] var2, float var3, float var4, float var5, float var6, int var7) {
         this.p = var1;
         this.v = var2;
         this.born = var3;
         this.life = var4;
         this.size = var5;
         this.spin = var6;
         this.kind = var7;
      }

      KillEffects.Particle color(int var1) {
         this.color = var1;
         return this;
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

   static final class Washer extends KillEffects.Effect {
      static final float DURATION = 4.4F;
      static final float MACHINE_SCALE = 1.9F;
      final List<KillEffects.Particle> parts = new ArrayList<>();
      final class_243 base;
      final float yawRad;
      float lastTime;
      float bubbleClock;
      boolean poofed;

      Washer(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
         double var4 = var1.killer.field_1352 - var1.pos.field_1352;
         double var6 = var1.killer.field_1350 - var1.pos.field_1350;
         double var8 = Math.max(1.0E-4, Math.sqrt(var4 * var4 + var6 * var6));
         var4 /= var8;
         var6 /= var8;
         this.base = var1.pos.method_1031(-var4 * 1.35, 0.0, -var6 * 1.35);
         this.yawRad = (float)Math.atan2(-var4, -var6);
      }

      @Override
      float duration() {
         return 4.4F;
      }

      class_243 machinePoint(double[] var1, float var2, double var3, double var5, double var7) {
         double var9 = -var1[0] / 16.0 * var2;
         double var11 = -var1[1] / 16.0 * var2;
         double var13 = var1[2] / 16.0 * var2;
         double var15 = Math.cos(this.yawRad);
         double var17 = Math.sin(this.yawRad);
         return this.base.method_1031(var9 * var15 + var13 * var17 + var3, var11 + var5, -var9 * var17 + var13 * var15 + var7);
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.lastTime);
         this.lastTime = var3;
         int var5 = KillEffects.lightAt(this.base);
         float var6 = KillEffects.phase(var3, 0.0F, 0.55F);
         float var7 = 1.9F * (var6 < 1.0F ? Math.max(0.0F, KillEffects.easeOutBack(var6)) : 1.0F);
         float var8 = (1.0F - KillEffects.easeOutCubic(var6)) * (float) Math.PI * 1.5F;
         float var9 = 0.0F;
         float var10 = KillEffects.phase(var3, 0.3F, 0.35F);
         float var11 = KillEffects.phase(var3, 1.4F, 0.18F);
         var9 = (float)Math.toRadians(-112.0) * (KillEffects.easeOutBack(var10) * (1.0F - var11 * var11));
         float var12 = KillEffects.spring(var3 - 1.58F, 26.0F, 7.0F) * (var3 > 1.58F ? 0.13F : 0.0F);
         float var13 = 1.0F - var12;
         float var14 = 1.0F + var12 * 0.6F;
         float var15 = var3 > 1.6F && var3 < 3.15F
            ? KillEffects.easeInOutSine(KillEffects.phase(var3, 1.6F, 0.6F)) * (1.0F - KillEffects.phase(var3, 2.95F, 0.2F))
            : 0.0F;
         double var16 = var15 * (0.07 * Math.sin(var3 * 57.0) + 0.035 * Math.sin(var3 * 91.0));
         double var18 = var15 * (0.06 * Math.sin(var3 * 63.0 + 1.0) + 0.03 * Math.sin(var3 * 103.0));
         double var20 = var15 * 0.06 * Math.abs(Math.sin(var3 * 31.0));
         float var22 = var15 * (float)Math.toRadians(6.0) * (float)Math.sin(var3 * 47.0);
         float var23 = var15 * (float)Math.toRadians(3.5) * (float)Math.sin(var3 * 39.0);
         float var24 = KillEffects.phase(var3, 3.15F, 0.55F);
         double var25 = var24 > 0.0F && var24 < 1.0F ? Math.sin(Math.PI * var24) * 0.75 : 0.0;
         float var27 = KillEffects.phase(var3, 3.45F, 0.45F);
         float var28 = var27 > 0.0F ? Math.max(0.0F, 1.0F - KillEffects.easeInBack(var27) * 1.0F) : 1.0F;
         float var29 = KillEffects.easeInCubic(var27) * (float) Math.PI * 3.0F;
         float var30 = var7 * var28;
         if (var3 < 1.0F) {
            float var31 = KillEffects.phase(var3, 0.05F, 0.8F);
            class_4587 var32 = KillEffects.at(this.base.method_1031(0.0, 0.03, 0.0));
            float var33 = 0.3F + KillEffects.easeOutCubic(var31) * 3.6F;
            var32.method_22905(var33 * 16.0F, 16.0F, var33 * 16.0F);
            KillEffects.mesh(var32, var2, KillModels.ring(), var5, (1.0F - var31) * 1.2F);
         }

         float var50 = KillEffects.phase(var3, 0.6F, 0.85F);
         if (var3 < 1.45F) {
            class_243 var51 = this.machinePoint(KillModels.DOOR_CENTER, 1.9F, 0.0, 0.0, 0.0);
            double var53 = KillEffects.easeInCubic(var50);
            double var35 = (1.0 - var53) * 0.55 * Math.sin(var53 * Math.PI);
            double var37 = var53 * Math.PI * 5.0;
            double var39 = this.s.pos.field_1352 + (var51.field_1352 - this.s.pos.field_1352) * var53 + Math.cos(var37) * var35;
            double var41 = this.s.pos.field_1351 + (var51.field_1351 - 0.45 - this.s.pos.field_1351) * var53 + Math.sin(var37) * var35 * 0.6;
            double var43 = this.s.pos.field_1350 + (var51.field_1350 - this.s.pos.field_1350) * var53 + Math.sin(var37) * var35;
            float var45 = var50 <= 0.0F ? (float)Math.sin(var3 * 60.0F) * 0.03F * KillEffects.phase(var3, 0.2F, 0.4F) : 0.0F;
            class_4587 var46 = KillEffects.at(new class_243(var39 + var45, var41, var43));
            var46.method_22907(new Quaternionf().rotationY((float)Math.toRadians(180.0F - this.s.bodyYaw) + (float)(var53 * Math.PI * 4.0)));
            var46.method_22907(new Quaternionf().rotationX(-0.25F * KillEffects.phase(var3, 0.25F, 0.3F) * (1.0F - (float)var53) + (float)(var53 * 1.2)));
            float var47 = 1.0F - (float)var53 * 0.84F;
            float var48 = (float)Math.sin(Math.PI * var53);
            var46.method_22905(var47 * (1.0F - var48 * 0.35F), var47 * (1.0F + var48 * 0.7F), var47 * (1.0F - var48 * 0.35F));
            var1.body(var46, var2, this.s, var5);
         }

         class_4587 var52 = KillEffects.at(this.base.method_1031(var16, var20 + var25, var18));
         var52.method_22907(new Quaternionf().rotationY(this.yawRad + var8 + var29));
         var52.method_22907(new Quaternionf().rotationZ(var22).rotateX(var23));
         if (var30 > 0.001F) {
            var52.method_22905(var30 * var14, var30 * var13, var30 * var14);
            KillEffects.mesh(var52, var2, KillModels.body(), var5, 1.0F);
            float var54 = Math.max(0.0F, var3 - 1.5F);
            float var34 = (float)(var54 * var54 * 9.0 + var54 * 4.0);
            double[] var57 = KillModels.DOOR_CENTER;
            var52.method_22903();
            var52.method_22904(-var57[0] / 16.0, -var57[1] / 16.0, (var57[2] + 0.05) / 16.0);
            var52.method_22907(new Quaternionf().rotationZ(-var34));
            KillEffects.mesh(var52, var2, KillModels.drum(), var5, 1.0F);
            if (var3 > 1.3F && var3 < 3.5F) {
               var52.method_22903();
               var52.method_22904(0.1, -0.04, -0.02);
               var52.method_22907(new Quaternionf().rotationZ(var34 * 0.6F).rotateX(var34 * 0.4F));
               var52.method_22905(0.13F, 0.13F, 0.13F);
               var52.method_22904(0.0, -0.9, 0.0);
               var1.body(var52, var2, this.s, var5);
               var52.method_22909();
            }

            var52.method_22909();
            double[] var36 = KillModels.HINGE;
            var52.method_22903();
            var52.method_22904(-var36[0] / 16.0, -var36[1] / 16.0, var36[2] / 16.0);
            var52.method_22907(new Quaternionf().rotationY(var9));
            var52.method_22904(var36[0] / 16.0, var36[1] / 16.0, -var36[2] / 16.0);
            var52.method_22904(-var36[0] / 16.0, -var36[1] / 16.0, var36[2] / 16.0);
            KillEffects.mesh(var52, var2, KillModels.door(), var5, 1.0F);
            var52.method_22909();
         }

         this.bubbleClock += var4;
         boolean var55 = var3 > 0.75F && var3 < 3.3F;
         float var56 = var3 > 1.6F ? 0.035F : 0.07F;

         while (var55 && this.bubbleClock > var56) {
            this.bubbleClock -= var56;
            double var58 = this.rnd.nextDouble() * Math.PI * 2.0;
            double[] var63 = new double[]{
               KillModels.DOOR_CENTER[0] + Math.cos(var58) * 4.4, KillModels.DOOR_CENTER[1] + Math.sin(var58) * 4.4, KillModels.DOOR_CENTER[2] - 0.5
            };
            class_243 var38 = this.machinePoint(var63, 1.9F, var16, var20 + var25, var18);
            double var67 = 0.6 + this.rnd.nextDouble() * 0.8;
            double var69 = Math.cos(this.yawRad);
            double var70 = Math.sin(this.yawRad);
            this.parts
               .add(
                  new KillEffects.Particle(
                     new double[]{var38.field_1352, var38.field_1351, var38.field_1350},
                     new double[]{
                        var70 * -var67 + (this.rnd.nextDouble() - 0.5) * 0.8,
                        0.5 + this.rnd.nextDouble() * 1.1,
                        var69 * -var67 + (this.rnd.nextDouble() - 0.5) * 0.8
                     },
                     var3,
                     0.9F + this.rnd.nextFloat() * 0.8F,
                     0.07F + this.rnd.nextFloat() * 0.09F,
                     this.rnd.nextFloat() * 3.0F,
                     0
                  )
               );
         }

         if (!this.poofed && var3 > 3.75F) {
            this.poofed = true;
            class_243 var59 = this.base.method_1031(0.0, 1.0, 0.0);

            for (int var60 = 0; var60 < 10; var60++) {
               double var64 = (Math.PI * 2) * var60 / 10.0;
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var59.field_1352, var59.field_1351, var59.field_1350},
                        new double[]{Math.cos(var64) * 2.4, 0.4 + this.rnd.nextDouble() * 0.6, Math.sin(var64) * 2.4},
                        var3,
                        0.65F,
                        0.32F + this.rnd.nextFloat() * 0.18F,
                        1.5F,
                        1
                     )
                  );
            }

            for (int var61 = 0; var61 < 26; var61++) {
               double var65 = this.rnd.nextDouble() * Math.PI * 2.0;
               double var68 = 1.5 + this.rnd.nextDouble() * 2.5;
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var59.field_1352, var59.field_1351, var59.field_1350},
                        new double[]{Math.cos(var65) * var68, 1.0 + this.rnd.nextDouble() * 2.5, Math.sin(var65) * var68},
                        var3,
                        0.6F + this.rnd.nextFloat() * 0.4F,
                        0.06F + this.rnd.nextFloat() * 0.08F,
                        4.0F,
                        0
                     )
                  );
            }

            for (int var62 = 0; var62 < 6; var62++) {
               double var66 = this.rnd.nextDouble() * Math.PI * 2.0;
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var59.field_1352, var59.field_1351 + 0.3, var59.field_1350},
                        new double[]{Math.cos(var66) * 2.0, 3.5, Math.sin(var66) * 2.0},
                        var3,
                        0.6F,
                        0.16F,
                        8.0F,
                        2
                     )
                  );
            }
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }
}
