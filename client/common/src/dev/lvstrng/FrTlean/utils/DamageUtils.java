package dev.lvstrng.FrTlean.utils;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import java.util.function.BiFunction;
import net.minecraft.class_1280;
import net.minecraft.class_1282;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_1893;
import net.minecraft.class_1922;
import net.minecraft.class_1934;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3965;
import net.minecraft.class_5134;
import net.minecraft.class_640;
import net.minecraft.class_6880;
import net.minecraft.class_746;
import net.minecraft.class_8103;
import net.minecraft.class_9304;

public class DamageUtils {
   public static final DamageUtils.RaycastFactory HIT_FACTORY = (context, blockPos) -> {
      class_2680 class_2680 = FrTlean.mc.field_1687.method_8320(blockPos);
      return class_2680.method_26204().method_9520() < 600.0F
         ? null
         : class_2680.method_26220(FrTlean.mc.field_1687, blockPos).method_1092(context.start(), context.end(), blockPos);
   };

   private static final class_1304[] ARMOR = {class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};

   private DamageUtils() {
   }

   /** Whether this crystal or respawn anchor going off would kill the player. A totem in the off hand, or in the slot he sets it off with, takes the blow. */
   public static boolean killsMe(class_243 center, boolean anchor, int slot) {
      class_746 me = FrTlean.mc.field_1724;
      if (me.method_6079().method_31574(class_1802.field_8288) || slot >= 0 && me.method_31548().method_5438(slot).method_31574(class_1802.field_8288)) {
         return false;
      }

      float damage = blastDamage(center, anchor);
      return damage > 0.0F && damage + 0.5F >= me.method_6032() + me.method_6067();
   }

   private static float blastDamage(class_243 center, boolean anchor) {
      // The anchor itself is gone before the blast is worked out; every other block still shields.
      class_2338 gone = anchor ? class_2338.method_49638(center) : null;
      return explosionDamage(FrTlean.mc.field_1724, center, anchor ? 10.0F : 12.0F, false, (ray, pos) -> pos.equals(gone)
         ? null
         : FrTlean.mc.field_1687.method_8320(pos).method_26220(FrTlean.mc.field_1687, pos).method_1092(ray.start(), ray.end(), pos));
   }

   public static float crystalDamage(
      class_1309 target, class_243 targetPos, class_238 targetBox, class_243 explosionPos, DamageUtils.RaycastFactory raycastFactory
   ) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 12.0F, raycastFactory);
   }

   public static float anchorDamage(
      class_1309 target, class_243 targetPos, class_238 targetBox, class_243 explosionPos, DamageUtils.RaycastFactory raycastFactory
   ) {
      return explosionDamage(target, targetPos, targetBox, explosionPos, 10.0F, raycastFactory);
   }

   public static float explosionDamage(
      class_1309 target, class_243 targetPos, class_238 targetBox, class_243 explosionPos, float power, DamageUtils.RaycastFactory raycastFactory
   ) {
      double d0 = distance(
         targetPos.field_1352, targetPos.field_1351, targetPos.field_1350, explosionPos.field_1352, explosionPos.field_1351, explosionPos.field_1350
      );
      if (d0 > power) {
         return 0.0F;
      } else {
         double d1 = getExposure(explosionPos, targetBox, raycastFactory);
         double d2 = (1.0 - d0 / power) * d1;
         float f = (float)((d2 * d2 + d2) / 2.0 * 7.0 * power + 1.0);
         return calculateReductions(f, target, FrTlean.mc.field_1687.method_48963().method_48807(null));
      }
   }

   public static double distance(double x1, double y1, double z1, double x2, double y2, double z2) {
      return Math.sqrt(squaredDistance(x1, y1, z1, x2, y2, z2));
   }

   public static double distanceTo(class_1297 entity) {
      return distanceTo(entity.method_23317(), entity.method_23318(), entity.method_23321());
   }

   public static double distanceTo(class_2338 blockPos) {
      return distanceTo(blockPos.method_10263(), blockPos.method_10264(), blockPos.method_10260());
   }

   public static double distanceTo(class_243 vec3d) {
      return distanceTo(vec3d.method_10216(), vec3d.method_10214(), vec3d.method_10215());
   }

   public static double distanceTo(double x, double y, double z) {
      return Math.sqrt(squaredDistanceTo(x, y, z));
   }

   public static double squaredDistanceTo(class_1297 entity) {
      return squaredDistanceTo(entity.method_23317(), entity.method_23318(), entity.method_23321());
   }

   public static double squaredDistanceTo(class_2338 blockPos) {
      return squaredDistanceTo(blockPos.method_10263(), blockPos.method_10264(), blockPos.method_10260());
   }

   public static double squaredDistanceTo(double x, double y, double z) {
      return squaredDistance(FrTlean.mc.field_1724.method_23317(), FrTlean.mc.field_1724.method_23318(), FrTlean.mc.field_1724.method_23321(), x, y, z);
   }

   public static double squaredDistance(double x1, double y1, double z1, double x2, double y2, double z2) {
      double d0 = x1 - x2;
      double d1 = y1 - y2;
      double d2 = z1 - z2;
      return org.joml.Math.fma(d0, d0, org.joml.Math.fma(d1, d1, d2 * d2));
   }

   public static float crystalDamage(class_1309 target, class_243 crystal, boolean predictMovement, class_2338 obsidianPos) {
      return overridingExplosionDamage(target, crystal, 12.0F, predictMovement, obsidianPos, class_2246.field_10540.method_9564());
   }

   public static float crystalDamage(class_1309 target, class_243 crystal) {
      return explosionDamage(target, crystal, 12.0F, false);
   }

   public static float anchorDamage(class_1309 target, class_243 anchor) {
      return overridingExplosionDamage(target, anchor, 10.0F, false, class_2338.method_49638(anchor), class_2246.field_10124.method_9564());
   }

   private static float overridingExplosionDamage(
      class_1309 target, class_243 explosionPos, float power, boolean predictMovement, class_2338 overridePos, class_2680 overrideState
   ) {
      return explosionDamage(target, explosionPos, power, predictMovement, getOverridingHitFactory(overridePos, overrideState));
   }

   private static float explosionDamage(class_1309 target, class_243 explosionPos, float power, boolean predictMovement) {
      return explosionDamage(target, explosionPos, power, predictMovement, HIT_FACTORY);
   }

   public static class_1934 getGameMode(class_1657 player) {
      class_640 class_640 = FrTlean.mc.method_1562().method_2871(player.method_5667());
      return class_640 == null ? class_1934.field_9219 : class_640.method_2958();
   }

   private static float explosionDamage(
      class_1309 target, class_243 explosionPos, float power, boolean predictMovement, DamageUtils.RaycastFactory raycastFactory
   ) {
      if (target == null) {
         return 0.0F;
      } else if (target instanceof class_1657 class_1657 && getGameMode(class_1657) == class_1934.field_9220) {
         return 0.0F;
      } else {
         class_243 class_243 = predictMovement ? Mc.pos(target).method_1019(target.method_18798()) : Mc.pos(target);
         class_238 class_238 = target.method_5829();
         if (predictMovement) {
            class_238 = class_238.method_997(target.method_18798());
         }

         return explosionDamage(target, class_243, class_238, explosionPos, power, raycastFactory);
      }
   }

   public static DamageUtils.RaycastFactory getOverridingHitFactory(class_2338 overridePos, class_2680 overrideState) {
      return (context, blockPos) -> {
         class_2680 class_2680;
         if (blockPos.equals(overridePos)) {
            class_2680 = overrideState;
         } else {
            class_2680 = FrTlean.mc.field_1687.method_8320(blockPos);
            if (class_2680.method_26204().method_9520() < 600.0F) {
               return null;
            }
         }

         return class_2680.method_26220(FrTlean.mc.field_1687, blockPos).method_1092(context.start(), context.end(), blockPos);
      };
   }

   public static float calculateReductions(float damage, class_1309 entity, class_1282 damageSource) {
      if (damageSource.method_5514()) {
         switch (FrTlean.mc.field_1687.method_8407()) {
            case field_5805:
               damage = Math.min(damage / 2.0F + 1.0F, damage);
               break;
            case field_5807:
               damage *= 1.5F;
         }
      }

      damage = class_1280.method_5496(entity, damage, damageSource, getArmor(entity), (float)entity.method_45325(class_5134.field_23725));
      damage = resistanceReduction(entity, damage);
      damage = protectionReduction(entity, damage, damageSource);
      return Math.max(damage, 0.0F);
   }

   private static float getArmor(class_1309 entity) {
      return (float)Math.floor(entity.method_45325(class_5134.field_23724));
   }

   private static float protectionReduction(class_1309 player, float damage, class_1282 source) {
      if (!source.method_48789(class_8103.field_42249)) {
         return class_1280.method_5497(damage, 0.0F);
      }

      int points = 0;
      for (class_1304 slot : ARMOR) {
         class_9304 enchantments = player.method_6118(slot).method_58657();
         for (class_6880<class_1887> kind : enchantments.method_57534()) {
            points += kind.method_40225(class_1893.field_9111) ? enchantments.method_57536(kind) : kind.method_40225(class_1893.field_9107) ? 2 * enchantments.method_57536(kind) : 0;
         }
      }

      return class_1280.method_5497(damage, points);
   }

   private static float resistanceReduction(class_1309 player, float damage) {
      class_1293 class_1293 = player.method_6112(class_1294.field_5907);
      if (class_1293 != null) {
         int i = class_1293.method_5578() + 1;
         damage *= 1.0F - i * 0.2F;
      }

      return Math.max(damage, 0.0F);
   }

   private static float getExposure(class_243 source, class_238 box, DamageUtils.RaycastFactory raycastFactory) {
      double d0 = box.field_1320 - box.field_1323;
      double d1 = box.field_1325 - box.field_1322;
      double d2 = box.field_1324 - box.field_1321;
      double d3 = 1.0 / (d0 * 2.0 + 1.0);
      double d4 = 1.0 / (d1 * 2.0 + 1.0);
      double d5 = 1.0 / (d2 * 2.0 + 1.0);
      if (d3 > 0.0 && d4 > 0.0 && d5 > 0.0) {
         int i = 0;
         int j = 0;
         double d6 = (1.0 - Math.floor(1.0 / d3) * d3) * 0.5;
         double d7 = (1.0 - Math.floor(1.0 / d5) * d5) * 0.5;
         d3 *= d0;
         d4 *= d1;
         d5 *= d2;
         double d8 = box.field_1323 + d6;
         double d9 = box.field_1322;
         double d10 = box.field_1321 + d7;
         double d11 = box.field_1320 + d6;
         double d12 = box.field_1325;
         double d13 = box.field_1324 + d7;

         for (double d14 = d8; d14 <= d11; d14 += d3) {
            for (double d15 = d9; d15 <= d12; d15 += d4) {
               for (double d16 = d10; d16 <= d13; d16 += d5) {
                  class_243 class_243 = new class_243(d14, d15, d16);
                  if (raycast(new DamageUtils.ExposureRaycastContext(class_243, source), raycastFactory) == null) {
                     i++;
                  }

                  j++;
               }
            }
         }

         return (float)i / j;
      } else {
         return 0.0F;
      }
   }

   private static class_3965 raycast(DamageUtils.ExposureRaycastContext context, DamageUtils.RaycastFactory raycastFactory) {
      return (class_3965)class_1922.method_17744(context.start, context.end, context, raycastFactory, ctx -> null);
   }

   public record ExposureRaycastContext(class_243 start, class_243 end) {
   }

   @FunctionalInterface
   public interface RaycastFactory extends BiFunction<DamageUtils.ExposureRaycastContext, class_2338, class_3965> {
   }
}
