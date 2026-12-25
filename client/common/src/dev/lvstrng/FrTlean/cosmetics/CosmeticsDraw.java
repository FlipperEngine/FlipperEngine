package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.PlayerShare;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import flipperv2.rt.Draw;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.class_1304;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4608;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_742;
import net.minecraft.class_4587.class_4665;

public final class CosmeticsDraw {
   static final class_2960 WHITE = class_2960.method_60655("flipperv2", "textures/cosmetics/white.png");
   private static final int FULL_BRIGHT = 15728880;

   /** Hands geometry to the game, which may draw it now or later in the frame. */
   public interface Out {
      void draw(class_4587 pose, class_1921 layer, BiConsumer<class_4665, class_4588> geometry);
   }

   public void render(class_4587 var1, Out var2, int var3, class_742 var4, class_591 var11, float var5, float var6, float var8, float var9, float var10) {
      if (var4.method_5767()) {
         return;
      }

      Vfx.onPlayer(var1, var2, var4, var11);

      if (var4 != FrTlean.mc.field_1724) {
         Characters.Who other = PlayerShare.skinFor(var4);
         if (other != null) {
            this.character(var1, var2, var3, other, var5, var6, var8, var9, var10);
         }

         return;
      }

      if (!Cosmetic.anyOn()) {
         return;
      }

      Cosmetic.Kind kind = Cosmetic.character();
      if (kind == Cosmetic.Kind.DOLL) {
         Doll.draw(var1, var2, var3, var4, var11);
         return;
      }

      if (kind != null) {
         Characters.Who who = switch (kind) {
            case TETO -> Characters.Who.TETO;
            case ALIEN -> Characters.Who.ALIEN;
            case DUCK -> Characters.Who.DUCK;
            default -> Characters.Who.MIKU;
         };
         this.character(var1, var2, var3, who, var5, var6, var8, var9, var10);
         return;
      }

      boolean helmet = !var4.method_6118(class_1304.field_6169).method_7960();
      float crownScale = helmet ? 1.13F : 1.0F;

      for (int pass = 0; pass < 2; pass++) {
         if (Cosmetic.isOn(Cosmetic.Kind.KORBLOX)) {
            this.draw(var1, var2, var11.field_3392, CosmeticModels.korblox(), var3, 1.0F, pass);
         }

         if (Cosmetic.isOn(Cosmetic.Kind.TIX_HELM)) {
            this.draw(var1, var2, var11.field_3398, CosmeticModels.helm(), var3, helmet ? 1.11F : 1.0F, pass);
         }

         if (Cosmetic.isOn(Cosmetic.Kind.RED_CROWN)) {
            this.draw(var1, var2, var11.field_3398, CosmeticModels.crown(), var3, crownScale, pass);
         }

         if (Cosmetic.isOn(Cosmetic.Kind.STAR_CROWN)) {
            this.draw(var1, var2, var11.field_3398, CosmeticModels.stars(), var3, crownScale, pass);
         }
      }
   }

   private void character(class_4587 var1, Out var2, int var3, Characters.Who var4, float var5, float var6, float var7, float var8, float var9) {
      List<Characters.Placed> var12 = Characters.pose(var4, var5, var6, var7, var8, var9);
      var2.draw(var1, Draw.meshLayer(WHITE), (var10, var11) -> characterBody(var10, var11, var12, var3));
      if (var12.stream().anyMatch(placed -> !placed.mesh().haloPos.isEmpty())) {
         var2.draw(var1, Draw.glowLayer(WHITE), (var10, var26) -> characterHalo(var10, var26, var12));
      }
   }

   private static void characterBody(class_4665 var10, class_4588 var11, List<Characters.Placed> var12, int var3) {
      for (Characters.Placed var14 : var12) {
         Mesh var15 = var14.mesh();
         double[] var16 = var14.m();

         for (int var17 = 0; var17 < var15.pos.size(); var17++) {
            float[] var18 = var15.pos.get(var17);
            float[] var19 = var15.nrm.get(var17);
            int[] var20 = var15.col.get(var17);
            int var21 = var15.glow.get(var17) ? 15728880 : var3;

            for (int var22 = 0; var22 < 4; var22++) {
               int var23 = Math.min(var22, 2);
               double[] var24 = Characters.Mat.point(var16, var18[var23 * 3], var18[var23 * 3 + 1], var18[var23 * 3 + 2]);
               double[] var25 = Characters.Mat.dir(var16, var19[var23 * 3], var19[var23 * 3 + 1], var19[var23 * 3 + 2]);
               var11.method_56824(var10, (float)var24[0] / 16.0F, (float)var24[1] / 16.0F, (float)var24[2] / 16.0F)
                  .method_39415(var20[var23])
                  .method_22913(0.5F, 0.5F)
                  .method_22922(class_4608.field_21444)
                  .method_60803(var21)
                  .method_60831(var10, (float)var25[0], (float)var25[1], (float)var25[2]);
            }
         }
      }

   }

   private static void characterHalo(class_4665 var10, class_4588 var26, List<Characters.Placed> var12) {
      for (Characters.Placed var28 : var12) {
         Mesh var29 = var28.mesh();
         double[] var30 = var28.m();

         for (int var31 = 0; var31 < var29.haloPos.size(); var31++) {
            float[] var32 = var29.haloPos.get(var31);
            int[] var33 = premultiply(var29.haloCol.get(var31));

            for (int var34 = 0; var34 < 4; var34++) {
               int var35 = Math.min(var34, 2);
               double[] var36 = Characters.Mat.point(var30, var32[var35 * 3], var32[var35 * 3 + 1], var32[var35 * 3 + 2]);
               var26.method_56824(var10, (float)var36[0] / 16.0F, (float)var36[1] / 16.0F, (float)var36[2] / 16.0F)
                  .method_39415(var33[var35])
                  .method_22913(0.5F, 0.5F)
                  .method_22922(class_4608.field_21444)
                  .method_60803(15728880)
                  .method_60831(var10, 0.0F, -1.0F, 0.0F);
            }
         }
      }
   }

   private void draw(class_4587 var1, Out var2, class_630 var3, Mesh var4, int var5, float var6, int pass) {
      if (var3.field_3665 && (pass != 1 || !var4.haloPos.isEmpty())) {
         var1.method_22903();
         var3.method_22703(var1);
         if (var6 != 1.0F) {
            var1.method_22905(var6, var6, var6);
         }

         if (pass == 0) {
            var2.draw(var1, Draw.meshLayer(WHITE), (pose, out) -> solid(pose, out, var4, var5));
         } else {
            var2.draw(var1, Draw.glowLayer(WHITE), (pose, out) -> halo(pose, out, var4));
         }

         var1.method_22909();
      }
   }

   private static void solid(class_4665 pose, class_4588 out, Mesh mesh, int light) {
      for (int i = 0; i < mesh.pos.size(); i++) {
         int glow = mesh.glow.get(i) ? FULL_BRIGHT : light;

         for (int corner : new int[]{0, 1, 2, 2}) {
            vertex(out, pose, mesh.pos.get(i), mesh.nrm.get(i), mesh.col.get(i), corner, glow);
         }
      }
   }

   private static void halo(class_4665 pose, class_4588 out, Mesh mesh) {
      float[] normal = new float[]{0.0F, -1.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, -1.0F, 0.0F};

      for (int i = 0; i < mesh.haloPos.size(); i++) {
         int[] color = premultiply(mesh.haloCol.get(i));

         for (int corner : new int[]{0, 1, 2, 2}) {
            vertex(out, pose, mesh.haloPos.get(i), normal, color, corner, FULL_BRIGHT);
         }
      }
   }

   private static int[] premultiply(int[] var0) {
      int[] var1 = new int[3];

      for (int var2 = 0; var2 < 3; var2++) {
         float var3 = (var0[var2] >>> 24) / 255.0F;
         int var4 = (int)((var0[var2] >> 16 & 0xFF) * var3);
         int var5 = (int)((var0[var2] >> 8 & 0xFF) * var3);
         int var6 = (int)((var0[var2] & 0xFF) * var3);
         var1[var2] = 0xFF000000 | var4 << 16 | var5 << 8 | var6;
      }

      return var1;
   }

   private static void vertex(class_4588 var0, class_4665 var1, float[] var2, float[] var3, int[] var4, int var5, int var6) {
      var0.method_56824(var1, var2[var5 * 3] / 16.0F, var2[var5 * 3 + 1] / 16.0F, var2[var5 * 3 + 2] / 16.0F)
         .method_39415(var4[var5])
         .method_22913(0.5F, 0.5F)
         .method_22922(class_4608.field_21444)
         .method_60803(var6)
         .method_60831(var1, var3[var5 * 3], var3[var5 * 3 + 1], var3[var5 * 3 + 2]);
   }
}
