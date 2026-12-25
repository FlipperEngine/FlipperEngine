package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.module.modules.cosmetics.KillEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.class_243;
import net.minecraft.class_4587;
import net.minecraft.class_4597.class_4598;
import org.joml.Quaternionf;

final class MoreKillEffects {
   static final int BRIGHT = 15728880;

   private MoreKillEffects() {
   }

   static KillEffects.Effect create(KillEffect.Kind var0, KillEffects.Snapshot var1, long var2) {
      return (KillEffects.Effect)(switch (var0) {
         case LIGHTNING -> new MoreKillEffects.Lightning(var1, var2);
         case ROCKET -> new MoreKillEffects.Rocket(var1, var2);
         case BLACK_HOLE -> new MoreKillEffects.BlackHole(var1, var2);
         case ICE_SHATTER -> new MoreKillEffects.IceShatter(var1, var2);
         case BALLOONS -> new MoreKillEffects.Balloons(var1, var2);
         case GRAVE -> new MoreKillEffects.Grave(var1, var2);
         default -> new MoreKillEffects.Anvil(var1, var2);
      });
   }

   static class_4587 victim(KillEffects.Snapshot var0, class_243 var1) {
      class_4587 var2 = KillEffects.at(var1);
      var2.method_22907(new Quaternionf().rotationY((float)Math.toRadians(180.0F - var0.bodyYaw())));
      return var2;
   }

   static int lerpColor(int var0, int var1, float var2) {
      var2 = KillEffects.clamp01(var2);
      int var3 = var0 >> 16 & 0xFF;
      int var4 = var0 >> 8 & 0xFF;
      int var5 = var0 & 0xFF;
      int var6 = var1 >> 16 & 0xFF;
      int var7 = var1 >> 8 & 0xFF;
      int var8 = var1 & 0xFF;
      return 0xFF000000 | (int)(var3 + (var6 - var3) * var2) << 16 | (int)(var4 + (var7 - var4) * var2) << 8 | (int)(var5 + (var8 - var5) * var2);
   }

   static void burst(
      List<KillEffects.Particle> var0, Random var1, class_243 var2, float var3, int var4, double var5, double var7, float var9, float var10, int var11
   ) {
      for (int var12 = 0; var12 < var4; var12++) {
         double var13 = var1.nextDouble() * Math.PI * 2.0;
         double var15 = var5 * (0.5 + var1.nextDouble() * 0.8);
         KillEffects.Particle var17 = new KillEffects.Particle(
            new double[]{var2.field_1352, var2.field_1351, var2.field_1350},
            new double[]{Math.cos(var13) * var15, var7 * (0.4 + var1.nextDouble() * 0.9), Math.sin(var13) * var15},
            var3,
            var9 * (0.7F + var1.nextFloat() * 0.6F),
            var10 * (0.7F + var1.nextFloat() * 0.6F),
            2.0F + var1.nextFloat() * 6.0F,
            var11
         );
         var0.add(var17.color(var1.nextInt(5)));
      }
   }

   static Mesh bolt(Random var0, double var1) {
      Mesh var3 = new Mesh();
      byte var4 = 14;
      double[][] var5 = new double[var4 + 1][];

      for (int var6 = 0; var6 <= var4; var6++) {
         double var7 = (double)var6 / var4;
         double var9 = var6 != 0 && var6 != var4 ? 1.0 : 0.0;
         var5[var6] = Mesh.v(
            (var0.nextDouble() - 0.5) * 22.0 * var9 * Math.sin(Math.PI * var7) * 0.8,
            var1 * 16.0 * var7,
            (var0.nextDouble() - 0.5) * 22.0 * var9 * Math.sin(Math.PI * var7) * 0.8
         );
      }

      for (int var16 = 0; var16 < 2; var16++) {
         double var17 = var16 == 0 ? 3.2 : 0.9;
         int var18 = var16 == 0 ? 1616551167 : -722689;
         int var10 = var16 == 0 ? 5938431 : 1623777535;

         for (int var11 = 0; var11 < 2; var11++) {
            double[] var12 = var11 == 0 ? Mesh.v(var17, 0.0, 0.0) : Mesh.v(0.0, 0.0, var17);

            for (int var13 = 0; var13 < var4; var13++) {
               double[] var14 = var5[var13];
               double[] var15 = var5[var13 + 1];
               var3.halo(Mesh.sub(var14, var12), var14, var15, var10, var18, var18);
               var3.halo(Mesh.sub(var14, var12), var15, Mesh.sub(var15, var12), var10, var18, var10);
               var3.halo(var14, Mesh.add(var14, var12), Mesh.add(var15, var12), var18, var10, var10);
               var3.halo(var14, Mesh.add(var15, var12), var15, var18, var10, var18);
            }
         }
      }

      return var3;
   }

   static class_4587 KillEffects_victim(KillEffects.Snapshot var0, class_243 var1) {
      return victim(var0, var1);
   }

   static final class Anvil extends KillEffects.Effect {
      final List<KillEffects.Particle> parts = new ArrayList<>();
      float last;
      boolean hit;
      boolean popped;

      Anvil(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
      }

      @Override
      float duration() {
         return 3.4F;
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.last);
         this.last = var3;
         int var5 = KillEffects.lightAt(this.s.pos());
         float var6 = 0.62F;
         float var7 = KillEffects.phase(var3, 0.0F, var6);
         float var8 = KillEffects.phase(var3, 2.65F, 0.5F);
         float var9 = var8 <= 0.0F ? 1.0F : 1.0F - KillEffects.easeInBack(var8);
         if (var8 >= 1.0F) {
            if (!this.popped) {
               this.popped = true;
               MoreKillEffects.burst(this.parts, this.rnd, this.s.pos().method_1031(0.0, 0.4, 0.0), var3, 6, 1.4, 0.6, 0.6F, 0.3F, 1);
            }

            KillEffects.particles(this.parts, var3, var4, var2, var5);
         } else {
            float var10 = var3 < var6 ? 0.0F : 1.0F;
            float var11 = KillEffects.spring(var3 - var6, 22.0F, 6.0F);
            float var12 = var3 < var6 ? 1.0F : Math.max(0.06F, 0.1F + var11 * 0.12F);
            float var13 = var3 < var6 ? 1.0F : 1.55F - var11 * 0.2F;
            class_4587 var14 = MoreKillEffects.victim(this.s, this.s.pos().method_1031(var3 < var6 ? Math.sin(var3 * 40.0) * 0.02 * var7 : 0.0, 0.0, 0.0));
            if (var3 < var6) {
               var14.method_22907(new Quaternionf().rotationX(-0.3F * var7));
            }

            var14.method_22905(var13 * var9, var12 * var9, var13 * var9);
            var1.body(var14, var2, this.s, var5);
            double var15;
            if (var3 < var6) {
               var15 = 1.9 + 14.0 * (1.0 - var7 * var7);
            } else {
               float var17 = var3 - var6;
               var15 = 0.12 + Math.max(0.0, Math.sin(Math.min(Math.PI, var17 * 9.0)) * 0.35 * Math.exp(-var17 * 3.0));
            }

            class_4587 var25 = KillEffects.at(this.s.pos().method_1031(0.0, var15, 0.0));
            var25.method_22907(new Quaternionf().rotationY((float)Math.toRadians(-this.s.bodyYaw())).rotateZ(var3 < var6 ? 0.15F * (1.0F - var7) : 0.0F));
            float var18 = 1.6F * var9;
            var25.method_22905(var18, var18, var18);
            KillEffects.mesh(var25, var2, FxModels.anvil(), var5, 1.0F);
            if (!this.hit && var3 >= var6) {
               this.hit = true;
               MoreKillEffects.burst(this.parts, this.rnd, this.s.pos().method_1031(0.0, 0.2, 0.0), var3, 10, 2.6, 0.5, 0.8F, 0.3F, 1);
               MoreKillEffects.burst(this.parts, this.rnd, this.s.pos().method_1031(0.0, 0.5, 0.0), var3, 8, 3.0, 3.0, 0.9F, 0.14F, 2);
            }

            if (var3 >= var6 && var3 < var6 + 0.7F) {
               float var19 = KillEffects.phase(var3, var6, 0.7F);
               class_4587 var20 = KillEffects.at(this.s.pos().method_1031(0.0, 0.05, 0.0));
               float var21 = (0.3F + KillEffects.easeOutCubic(var19) * 3.2F) * 16.0F;
               var20.method_22905(var21, 16.0F, var21);
               KillEffects.mesh(var20, var2, KillModels.ring(), 15728880, 1.0F - var19);
            }

            if (var3 > var6 + 0.25F && var8 <= 0.0F) {
               float var26 = var3 - var6 - 0.25F;

               for (int var27 = 0; var27 < 3; var27++) {
                  double var28 = var26 * 6.0 + var27 * Math.PI * 2.0 / 3.0;
                  class_4587 var23 = KillEffects.at(this.s.pos().method_1031(Math.cos(var28) * 0.5, 0.55 + Math.sin(var28 * 2.0) * 0.05, Math.sin(var28) * 0.5));
                  var23.method_22907(new Quaternionf().rotationY((float)var28 * 2.0F));
                  float var24 = 0.11F * KillEffects.easeOutBack(Math.min(1.0F, var26 / 0.3F));
                  var23.method_22905(var24, var24, var24);
                  KillEffects.mesh(var23, var2, KillModels.star(), 15728880, 1.0F);
               }
            }

            KillEffects.particles(this.parts, var3, var4, var2, var5);
         }
      }
   }

   static final class Balloons extends KillEffects.Effect {
      final List<KillEffects.Particle> parts = new ArrayList<>();
      final double[][] offsets = new double[5][];
      final boolean[] popped = new boolean[5];
      float last;
      boolean gone;

      Balloons(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);

         for (int var4 = 0; var4 < 5; var4++) {
            double var5 = (Math.PI * 2) * var4 / 5.0 + this.rnd.nextDouble() * 0.4;
            this.offsets[var4] = new double[]{Math.cos(var5) * 0.55, 2.55 + this.rnd.nextDouble() * 0.6, Math.sin(var5) * 0.55};
         }
      }

      @Override
      float duration() {
         return 5.0F;
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.last);
         this.last = var3;
         int var5 = KillEffects.lightAt(this.s.pos());
         float var6 = KillEffects.phase(var3, 0.9F, 3.0F);
         double var7 = 0.4 * var6 + 10.0 * var6 * var6 * var6;
         double var9 = 0.25 * Math.sin(var3 * 2.2) * Math.min(1.0, var6 * 3.0);
         class_243 var11 = this.s.pos().method_1031(var9, var7, var9 * 0.6);
         if (!this.gone) {
            class_4587 var12 = MoreKillEffects.victim(this.s, var11);
            var12.method_22907(new Quaternionf().rotationZ((float)(var9 * 0.4)));
            var1.body(var12, var2, this.s, var5);
         }

         class_243 var24 = var11.method_1031(0.0, 1.55, 0.0);

         for (int var13 = 0; var13 < 5; var13++) {
            if (!this.popped[var13]) {
               float var14 = 3.7F + var13 * 0.13F;
               if (var3 >= var14) {
                  this.popped[var13] = true;
                  class_243 var15 = var11.method_1031(this.offsets[var13][0], this.offsets[var13][1] + 0.4, this.offsets[var13][2]);
                  MoreKillEffects.burst(this.parts, this.rnd, var15, var3, 18, 2.4, 2.0, 1.4F, 0.08F, 4);
                  MoreKillEffects.burst(this.parts, this.rnd, var15, var3, 4, 1.5, 1.0, 0.4F, 0.1F, 6);
                  if (var13 == 4) {
                     this.gone = true;
                     MoreKillEffects.burst(this.parts, this.rnd, var11.method_1031(0.0, 1.0, 0.0), var3, 30, 3.0, 2.5, 1.6F, 0.1F, 4);
                     MoreKillEffects.burst(this.parts, this.rnd, var11.method_1031(0.0, 1.0, 0.0), var3, 6, 1.2, 0.5, 0.7F, 0.3F, 1);
                  }
               } else {
                  float var25 = KillEffects.easeOutBack(KillEffects.phase(var3, 0.1F + var13 * 0.12F, 0.5F));
                  if (!(var25 <= 0.01F)) {
                     double var16 = 0.06 * Math.sin(var3 * 3.0 + var13);
                     class_243 var18 = var11.method_1031(this.offsets[var13][0], this.offsets[var13][1] + var16, this.offsets[var13][2]);
                     class_4587 var19 = KillEffects.at(var18);
                     var19.method_22907(new Quaternionf().rotationZ((float)(this.offsets[var13][0] * 0.4)).rotateX((float)(this.offsets[var13][2] * 0.4)));
                     float var20 = 1.05F * var25;
                     var19.method_22905(var20, var20, var20);
                     KillEffects.mesh(var19, var2, FxModels.balloon(var13), var5, 1.0F);
                     Mesh var21 = new Mesh();
                     double[] var22 = Mesh.v(0.0, 0.0, 0.0);
                     double[] var23 = Mesh.v(
                        -(var24.field_1352 - var18.field_1352) * 16.0,
                        -(var24.field_1351 - var18.field_1351) * 16.0,
                        (var24.field_1350 - var18.field_1350) * 16.0
                     );
                     CosmeticModels.tube(
                        var21,
                        new double[][]{var22, Mesh.mul(Mesh.add(var22, var23), 0.5), var23},
                        new double[]{0.12, 0.12, 0.12},
                        5,
                        Mesh.v(1.0, 0.0, 0.0),
                        KillModels.CLOUD
                     );
                     KillEffects.mesh(KillEffects.at(var18), var2, var21, var5, 0.0F);
                  }
               }
            }
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }

   static final class BlackHole extends KillEffects.Effect {
      final List<KillEffects.Particle> parts = new ArrayList<>();
      float last;
      float sparkClock;
      boolean flashed;

      BlackHole(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
      }

      @Override
      float duration() {
         return 4.0F;
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.last);
         this.last = var3;
         int var5 = KillEffects.lightAt(this.s.pos());
         class_243 var6 = this.s.pos().method_1031(0.0, 3.0, 0.0);
         float var7 = KillEffects.easeOutBack(KillEffects.phase(var3, 0.0F, 0.65F));
         float var8 = KillEffects.phase(var3, 2.7F, 0.45F);
         float var9 = 1.7F * var7 * (1.0F - KillEffects.easeInBack(var8)) * (1.0F + 0.04F * (float)Math.sin(var3 * 12.0));
         if (var9 > 0.01F) {
            class_4587 var10 = KillEffects.at(var6);
            var10.method_22907(new Quaternionf().rotationX(0.35F).rotateY(var3 * 2.4F));
            var10.method_22905(var9, var9, var9);
            KillEffects.mesh(var10, var2, FxModels.blackHole(), 15728880, 1.0F);
         }

         this.sparkClock += var4;

         while (var3 > 0.3F && var3 < 2.7F && this.sparkClock > 0.03F) {
            this.sparkClock -= 0.03F;
            double var24 = this.rnd.nextDouble() * Math.PI * 2.0;
            double var12 = 3.5;
            class_243 var14 = var6.method_1031(Math.cos(var24) * var12, (this.rnd.nextDouble() - 0.5) * 1.2, Math.sin(var24) * var12);
            double var15 = 4.6;
            this.parts
               .add(
                  new KillEffects.Particle(
                     new double[]{var14.field_1352, var14.field_1351, var14.field_1350},
                     new double[]{-Math.cos(var24) * var15 + Math.sin(var24) * 1.5, 0.0, -Math.sin(var24) * var15 - Math.cos(var24) * 1.5},
                     var3,
                     0.7F,
                     0.07F,
                     1.0F,
                     6
                  )
               );
         }

         float var25 = KillEffects.easeOutCubic(KillEffects.phase(var3, 0.3F, 0.6F));
         float var11 = KillEffects.phase(var3, 1.0F, 1.5F);
         if (var11 < 1.0F) {
            double var26 = KillEffects.easeInCubic(var11);
            class_243 var28 = this.s.pos().method_1031(0.0, var25 * 0.6, 0.0);
            double var30 = (1.0 - var26) * 0.9 * Math.min(1.0, var11 * 4.0);
            double var17 = var26 * Math.PI * 6.0;
            class_243 var19 = new class_243(
               var28.field_1352 + (var6.field_1352 - var28.field_1352) * var26 + Math.cos(var17) * var30,
               var28.field_1351 + (var6.field_1351 - 0.9 - var28.field_1351) * var26,
               var28.field_1350 + (var6.field_1350 - var28.field_1350) * var26 + Math.sin(var17) * var30
            );
            float var20 = var11 <= 0.0F ? (float)Math.sin(var3 * 50.0) * 0.03F * var25 : 0.0F;
            class_4587 var21 = MoreKillEffects.victim(this.s, var19.method_1031(var20, 0.0, 0.0));
            var21.method_22907(new Quaternionf().rotationY((float)(var26 * Math.PI * 6.0)).rotateX((float)(var26 * 1.4)));
            float var22 = 1.0F - (float)var26 * 0.95F;
            float var23 = (float)var26 * 2.2F;
            var21.method_22905(var22 / (1.0F + var23 * 0.6F), var22 * (1.0F + var23), var22 / (1.0F + var23 * 0.6F));
            var1.body(var21, var2, this.s, var5, MoreKillEffects.lerpColor(-1, -5209857, (float)var26));
         }

         if (var3 > 3.1F) {
            float var27 = KillEffects.phase(var3, 3.1F, 0.8F);
            if (!this.flashed) {
               this.flashed = true;
               MoreKillEffects.burst(this.parts, this.rnd, var6, var3, 24, 6.0, 1.0, 0.6F, 0.1F, 6);
            }

            class_4587 var13 = KillEffects.at(var6);
            float var29 = 5.0F * KillEffects.easeOutCubic(var27);
            var13.method_22905(var29, var29, var29);
            KillEffects.mesh(var13, var2, KillEffects.EMBER, 15728880, 1.0F - var27);
            class_4587 var31 = KillEffects.at(var6);
            float var16 = (0.5F + KillEffects.easeOutCubic(var27) * 5.0F) * 16.0F;
            var31.method_22907(new Quaternionf().rotationX(0.35F));
            var31.method_22905(var16, 16.0F, var16);
            KillEffects.mesh(var31, var2, KillModels.ring(), 15728880, 1.0F - var27);
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }

   static final class Grave extends KillEffects.Effect {
      final List<KillEffects.Particle> parts = new ArrayList<>();
      final class_243 stone;
      final float yawRad;
      float last;
      float dustClock;

      Grave(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
         double var4 = var1.killer().field_1352 - var1.pos().field_1352;
         double var6 = var1.killer().field_1350 - var1.pos().field_1350;
         double var8 = Math.max(1.0E-4, Math.sqrt(var4 * var4 + var6 * var6));
         var4 /= var8;
         var6 /= var8;
         this.stone = var1.pos().method_1031(-var4 * 0.95, 0.0, -var6 * 0.95);
         this.yawRad = (float)Math.atan2(-var4, -var6);
      }

      @Override
      float duration() {
         return 4.6F;
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.last);
         this.last = var3;
         int var5 = KillEffects.lightAt(this.s.pos());
         float var6 = KillEffects.easeOutBack(KillEffects.phase(var3, 0.0F, 0.6F));
         float var7 = KillEffects.easeInCubic(KillEffects.phase(var3, 3.9F, 0.6F));
         double var8 = -1.4 + 1.4 * var6 - 1.6 * var7;
         class_4587 var10 = KillEffects.at(this.stone.method_1031(0.0, var8, 0.0));
         var10.method_22907(new Quaternionf().rotationY(this.yawRad).rotateZ(0.08F * (1.0F - var6)));
         var10.method_22905(1.3F, 1.3F, 1.3F);
         KillEffects.mesh(var10, var2, FxModels.tombstone(), var5, 1.0F);
         float var11 = KillEffects.easeOutBack(KillEffects.phase(var3, 0.15F, 0.5F)) * (1.0F - var7);
         if (var11 > 0.01F) {
            class_4587 var12 = KillEffects.at(this.s.pos().method_1031(0.0, -0.05, 0.0));
            var12.method_22907(new Quaternionf().rotationY(this.yawRad));
            var12.method_22905(var11, var11, var11);
            KillEffects.mesh(var12, var2, FxModels.mound(), var5, 1.0F);
         }

         float var21 = KillEffects.phase(var3, 0.6F, 1.3F);
         if (var21 < 1.0F) {
            double var13 = -2.2 * KillEffects.easeInCubic(var21);
            double var15 = var21 > 0.0F ? 0.05 * Math.sin(var3 * 30.0) : 0.0;
            class_4587 var17 = MoreKillEffects.victim(this.s, this.s.pos().method_1031(var15, var13, 0.0));
            var1.body(var17, var2, this.s, var5);
            this.dustClock += var4;

            while (var21 > 0.0F && this.dustClock > 0.07F) {
               this.dustClock -= 0.07F;
               double var18 = this.rnd.nextDouble() * Math.PI * 2.0;
               class_243 var20 = this.s.pos().method_1031(Math.cos(var18) * 0.5, 0.1, Math.sin(var18) * 0.5);
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var20.field_1352, var20.field_1351, var20.field_1350},
                        new double[]{Math.cos(var18) * 0.8, 0.5, Math.sin(var18) * 0.8},
                        var3,
                        0.8F,
                        0.16F,
                        1.0F,
                        5
                     )
                  );
            }
         }

         float var22 = KillEffects.phase(var3, 1.8F, 2.2F);
         if (var22 > 0.0F && var22 < 1.0F) {
            double var14 = 0.2 + 3.6 * KillEffects.easeOutCubic(var22);
            double var16 = 0.3 * Math.sin(var3 * 3.2);
            float var23 = 0.9F
               * KillEffects.easeOutBack(Math.min(1.0F, var22 * 4.0F))
               * (var22 > 0.75F ? 1.0F - KillEffects.easeInBack((var22 - 0.75F) / 0.25F) : 1.0F);
            if (var23 > 0.01F) {
               class_4587 var19 = KillEffects.at(this.s.pos().method_1031(var16, var14, 0.0));
               var19.method_22907(new Quaternionf().rotationY(this.yawRad + (float)Math.sin(var3 * 1.7) * 0.4F).rotateZ((float)(var16 * 0.3)));
               var19.method_22905(var23, var23 * (1.0F + 0.05F * (float)Math.sin(var3 * 6.0)), var23);
               KillEffects.mesh(var19, var2, FxModels.ghost(), 15728880, 1.0F);
            }
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }

   static final class IceShatter extends KillEffects.Effect {
      final List<KillEffects.Particle> parts = new ArrayList<>();
      float last;
      boolean shattered;
      float frostClock;

      IceShatter(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
      }

      @Override
      float duration() {
         return 3.6F;
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.last);
         this.last = var3;
         int var5 = KillEffects.lightAt(this.s.pos());
         float var6 = KillEffects.phase(var3, 0.0F, 0.75F);
         float var7 = KillEffects.phase(var3, 1.15F, 0.4F);
         if (var3 < 1.55F) {
            double var8 = var7 * var7 * 0.05 * Math.sin(var3 * 95.0);
            class_4587 var10 = MoreKillEffects.victim(this.s, this.s.pos().method_1031(var8, 0.0, 0.0));
            var1.body(var10, var2, this.s, var5, MoreKillEffects.lerpColor(-1, -7549953, KillEffects.easeOutCubic(var6)));
            class_4587 var11 = KillEffects.at(this.s.pos().method_1031(var8, 0.0, 0.0));
            float var12 = KillEffects.easeOutBack(var6);
            var11.method_22905(1.0F + 0.02F * var7, Math.max(0.001F, var12), 1.0F + 0.02F * var7);
            KillEffects.mesh(var11, var2, FxModels.iceBlock(), var5, 1.0F + var7);
            this.frostClock += var4;

            while (this.frostClock > 0.05F) {
               this.frostClock -= 0.05F;
               class_243 var13 = this.s
                  .pos()
                  .method_1031((this.rnd.nextDouble() - 0.5) * 1.4, this.rnd.nextDouble() * 2.0 * var12, (this.rnd.nextDouble() - 0.5) * 1.4);
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var13.field_1352, var13.field_1351, var13.field_1350}, new double[]{0.0, 0.3, 0.0}, var3, 0.6F, 0.04F, 1.0F, 0
                     )
                  );
            }
         } else if (!this.shattered) {
            this.shattered = true;

            for (int var14 = 0; var14 < 30; var14++) {
               double var9 = this.rnd.nextDouble() * Math.PI * 2.0;
               double var18 = 2.0 + this.rnd.nextDouble() * 3.0;
               class_243 var19 = this.s
                  .pos()
                  .method_1031((this.rnd.nextDouble() - 0.5) * 1.0, 0.2 + this.rnd.nextDouble() * 1.9, (this.rnd.nextDouble() - 0.5) * 1.0);
               this.parts
                  .add(
                     new KillEffects.Particle(
                        new double[]{var19.field_1352, var19.field_1351, var19.field_1350},
                        new double[]{Math.cos(var9) * var18, 2.0 + this.rnd.nextDouble() * 3.5, Math.sin(var9) * var18},
                        var3,
                        1.4F + this.rnd.nextFloat() * 0.6F,
                        0.25F + this.rnd.nextFloat() * 0.3F,
                        6.0F + this.rnd.nextFloat() * 8.0F,
                        3
                     )
                  );
            }

            MoreKillEffects.burst(this.parts, this.rnd, this.s.pos().method_1031(0.0, 1.0, 0.0), var3, 8, 1.6, 0.6, 0.8F, 0.3F, 1);
            MoreKillEffects.burst(this.parts, this.rnd, this.s.pos().method_1031(0.0, 1.0, 0.0), var3, 14, 3.0, 2.0, 0.6F, 0.08F, 6);
         }

         if (var3 >= 1.55F && var3 < 2.3F) {
            float var15 = KillEffects.phase(var3, 1.55F, 0.6F);
            class_4587 var16 = KillEffects.at(this.s.pos().method_1031(0.0, 0.05, 0.0));
            float var17 = (0.4F + KillEffects.easeOutCubic(var15) * 3.5F) * 16.0F;
            var16.method_22905(var17, 16.0F, var17);
            KillEffects.mesh(var16, var2, KillModels.ring(), 15728880, 1.0F - var15);
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }

   static final class Lightning extends KillEffects.Effect {
      final List<KillEffects.Particle> parts = new ArrayList<>();
      final float[] strikes = new float[]{0.55F, 0.86F, 1.16F};
      float last;
      long boltSeed;
      boolean crumbled;
      int emberIndex;

      Lightning(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
         this.boltSeed = var2;
      }

      @Override
      float duration() {
         return 3.6F;
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.last);
         this.last = var3;
         int var5 = KillEffects.lightAt(this.s.pos());
         float var6 = KillEffects.phase(var3, 0.0F, 0.45F);
         float var7 = KillEffects.phase(var3, 2.8F, 0.6F);
         float var8 = 1.7F * KillEffects.easeOutBack(var6) * (1.0F - KillEffects.easeInBack(var7));
         if (var8 > 0.01F) {
            class_4587 var9 = KillEffects.at(this.s.pos().method_1031(Math.sin(var3 * 3.0) * 0.08, 7.0 + Math.sin(var3 * 5.0) * 0.05, 0.0));
            var9.method_22907(new Quaternionf().rotationY(var3 * 0.4F));
            var9.method_22905(var8, var8, var8);
            KillEffects.mesh(var9, var2, FxModels.stormCloud(), var5, 1.0F);
         }

         float var19 = 0.0F;

         for (float var13 : this.strikes) {
            float var14 = var3 - var13;
            if (var14 >= 0.0F && var14 < 0.22F) {
               var19 = Math.max(var19, 1.0F - var14 / 0.22F);
               long var15 = (long)(var14 / 0.05F);
               class_4587 var17 = KillEffects.at(this.s.pos().method_1031(0.0, 6.4, 0.0));
               KillEffects.mesh(
                  var17, var2, MoreKillEffects.bolt(new Random(this.boltSeed + (long)(var13 * 1000.0F) + var15), 4.6), 15728880, 1.0F - var14 / 0.3F
               );
               class_4587 var18 = KillEffects.at(this.s.pos().method_1031(0.0, 1.6, 0.0));
               var18.method_22905(1.6F, 1.6F, 1.6F);
               KillEffects.mesh(var18, var2, KillEffects.EMBER, 15728880, 1.0F - var14 / 0.22F);
               if (var14 < var4 + 0.001F) {
                  MoreKillEffects.burst(this.parts, this.rnd, this.s.pos().method_1031(0.0, 1.5, 0.0), var3, 10, 2.5, 2.5, 0.5F, 0.07F, 6);
               }
            }
         }

         float var20 = KillEffects.phase(var3, 0.55F, 0.75F);
         int var21 = MoreKillEffects.lerpColor(-1, -14277082, KillEffects.easeOutCubic(var20));
         float var22 = KillEffects.phase(var3, 1.5F, 1.0F);
         if (var22 < 1.0F) {
            float var23 = var19 > 0.0F ? (float)Math.sin(var3 * 90.0) * 0.06F * var19 : 0.0F;
            class_4587 var24 = MoreKillEffects.KillEffects_victim(this.s, this.s.pos().method_1031(var23, 0.0, 0.0));
            float var25 = 1.0F - KillEffects.easeInCubic(var22);
            var24.method_22905(1.0F + var22 * 0.25F, Math.max(0.001F, var25), 1.0F + var22 * 0.25F);
            var1.body(var24, var2, this.s, Math.max(var5, var19 > 0.5F ? 15728880 : var5), var21);
            if (var22 > 0.0F) {
               while (this.emberIndex < (int)(var22 * 40.0F)) {
                  this.emberIndex++;
                  class_243 var16 = this.s
                     .pos()
                     .method_1031((this.rnd.nextDouble() - 0.5) * 0.6, 1.8 * var25 * this.rnd.nextDouble(), (this.rnd.nextDouble() - 0.5) * 0.6);
                  this.parts
                     .add(
                        new KillEffects.Particle(
                           new double[]{var16.field_1352, var16.field_1351, var16.field_1350},
                           new double[]{(this.rnd.nextDouble() - 0.5) * 0.5, 0.5 + this.rnd.nextDouble(), (this.rnd.nextDouble() - 0.5) * 0.5},
                           var3,
                           1.2F,
                           this.rnd.nextBoolean() ? 0.12F : 0.06F,
                           1.0F,
                           this.rnd.nextBoolean() ? 5 : 6
                        )
                     );
               }
            }
         } else if (!this.crumbled) {
            this.crumbled = true;
            MoreKillEffects.burst(this.parts, this.rnd, this.s.pos().method_1031(0.0, 0.3, 0.0), var3, 8, 1.0, 0.6, 1.2F, 0.22F, 5);
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }

   static final class Rocket extends KillEffects.Effect {
      final List<KillEffects.Particle> parts = new ArrayList<>();
      float last;
      float smokeClock;
      boolean boom;

      Rocket(KillEffects.Snapshot var1, long var2) {
         super(var1, var2);
      }

      @Override
      float duration() {
         return 4.8F;
      }

      @Override
      void render(KillEffects var1, class_4598 var2) {
         float var3 = this.time;
         float var4 = Math.max(0.0F, var3 - this.last);
         this.last = var3;
         int var5 = KillEffects.lightAt(this.s.pos());
         double var6 = 2.1059375;
         float var8 = KillEffects.easeOutBack(KillEffects.phase(var3, 0.0F, 0.55F));
         double var9 = -var6 + var8 * var6;
         float var11 = var3 > 0.6F && var3 < 1.6F ? KillEffects.phase(var3, 0.6F, 0.4F) : 0.0F;
         double var12 = var3 > 1.6F ? 7.5 * Math.pow(var3 - 1.6F, 2.0) : 0.0;
         double var14 = var11 * 0.04 * Math.sin(var3 * 70.0);
         double var16 = var11 * 0.04 * Math.sin(var3 * 83.0);
         double var18 = var3 > 1.6F ? 0.08 * Math.sin(var3 * 9.0) * Math.min(1.0, (double)(var3 - 1.6F)) : 0.0;
         class_243 var20 = this.s.pos().method_1031(var14, var9 + var12, var16);
         boolean var21 = var3 < 3.5F;
         if (var21) {
            class_4587 var22 = KillEffects.at(var20);
            var22.method_22907(new Quaternionf().rotationZ((float)var18));
            var22.method_22905(1.15F, 1.15F, 1.15F);
            KillEffects.mesh(var22, var2, FxModels.rocket(), var5, 1.0F);
            class_4587 var23 = KillEffects.at(var20.method_1031(0.0, var6 - 0.05, 0.0));
            var23.method_22907(new Quaternionf().rotationZ((float)var18));
            var23.method_22907(new Quaternionf().rotationY((float)Math.toRadians(180.0F - this.s.bodyYaw())));
            var1.body(var23, var2, this.s, var5);
            if (var3 > 0.6F) {
               float var24 = 0.8F + 0.25F * (float)Math.sin(var3 * 40.0) + (var3 > 1.6F ? 0.6F : 0.0F);
               class_4587 var25 = KillEffects.at(var20.method_1031(0.0, -0.2, 0.0));
               var25.method_22905(var24 * 1.2F, var24 * 2.2F, var24 * 1.2F);
               KillEffects.mesh(var25, var2, KillEffects.EMBER, 15728880, 1.0F);
            }
         }

         this.smokeClock += var4;
         float var28 = var3 > 1.6F ? 0.025F : 0.06F;

         while (var21 && var3 > 0.6F && this.smokeClock > var28) {
            this.smokeClock -= var28;
            class_243 var29 = var20.method_1031(0.0, -0.25, 0.0);
            double var32 = this.rnd.nextDouble() * Math.PI * 2.0;
            double var26 = var3 > 1.6F ? 0.6 : 1.6;
            this.parts
               .add(
                  new KillEffects.Particle(
                     new double[]{var29.field_1352, var29.field_1351, var29.field_1350},
                     new double[]{Math.cos(var32) * var26, var3 > 1.6F ? -1.5 : 0.2, Math.sin(var32) * var26},
                     var3,
                     1.0F + this.rnd.nextFloat() * 0.6F,
                     0.25F + this.rnd.nextFloat() * 0.2F,
                     1.0F,
                     1
                  )
               );
            this.parts
               .add(
                  new KillEffects.Particle(
                     new double[]{var29.field_1352, var29.field_1351, var29.field_1350},
                     new double[]{Math.cos(var32) * 0.8, -2.0, Math.sin(var32) * 0.8},
                     var3,
                     0.4F,
                     0.08F,
                     1.0F,
                     6
                  )
               );
         }

         if (!this.boom && var3 >= 3.5F) {
            this.boom = true;
            class_243 var30 = var20.method_1031(0.0, var6, 0.0);
            MoreKillEffects.burst(this.parts, this.rnd, var30, var3, 40, 5.0, 3.0, 1.2F, 0.12F, 4);
            MoreKillEffects.burst(this.parts, this.rnd, var30, var3, 16, 4.0, 3.0, 1.0F, 0.2F, 2);
            MoreKillEffects.burst(this.parts, this.rnd, var30, var3, 20, 6.0, 2.0, 0.7F, 0.1F, 6);
         }

         if (this.boom && var3 < 3.9F) {
            float var31 = KillEffects.phase(var3, 3.5F, 0.4F);
            class_4587 var33 = KillEffects.at(var20.method_1031(0.0, var6, 0.0));
            float var34 = 6.0F * KillEffects.easeOutCubic(var31);
            var33.method_22905(var34, var34, var34);
            KillEffects.mesh(var33, var2, KillEffects.EMBER, 15728880, 1.0F - var31);
         }

         KillEffects.particles(this.parts, var3, var4, var2, var5);
      }
   }
}
