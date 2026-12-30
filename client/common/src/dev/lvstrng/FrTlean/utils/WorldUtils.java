package dev.lvstrng.FrTlean.utils;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Friends;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1675;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_9779;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;

public final class WorldUtils {
   public static boolean isDeadBodyNearby() {
      for (class_1657 player : FrTlean.mc.field_1687.method_18456()) {
         if (player != FrTlean.mc.field_1724 && player.method_29504() && player.method_5858(FrTlean.mc.field_1724) <= 36.0) {
            return true;
         }
      }

      return false;
   }

   /** Someone died next to the player and nobody else is left to fight there. */
   public static boolean isFightOver() {
      return isDeadBodyNearby()
         && FrTlean.mc.field_1687.method_18456().stream()
            .noneMatch(e -> e != FrTlean.mc.field_1724 && !e.method_29504() && !e.method_7325() && e.method_5858(FrTlean.mc.field_1724) <= 144.0);
   }

   public static double distance(class_243 fromVec, class_243 toVec) {
      return Math.sqrt(
         Math.pow(toVec.field_1352 - fromVec.field_1352, 2.0)
            + Math.pow(toVec.field_1351 - fromVec.field_1351, 2.0)
            + Math.pow(toVec.field_1350 - fromVec.field_1350, 2.0)
      );
   }

   public static class_1657 findNearestPlayer(class_1657 toPlayer, float range, boolean seeOnly, boolean excludeFriends) {
      float f = Float.MAX_VALUE;
      class_1657 class_1657 = null;

      for (class_1657 class_1657x : FrTlean.mc.field_1687.method_18456()) {
         float f1 = (float)distance(Mc.pos(toPlayer), Mc.pos(class_1657x));
         if ((
               !excludeFriends
                  || !FrTlean.INSTANCE.getModuleManager().getModule(Friends.class).disableAimAssist.getValue()
                  || !FrTlean.INSTANCE.getFriendManager().isFriend(class_1657x)
            )
            && class_1657x != toPlayer
            && f1 <= range
            && class_1657x.method_6057(toPlayer) == seeOnly
            && f1 < f) {
            f = f1;
            class_1657 = class_1657x;
         }
      }

      return class_1657;
   }

   public static class_243 getPlayerLookVec(float yaw, float pitch) {
      float f = pitch * (float) (Math.PI / 180.0);
      float f1 = -yaw * (float) (Math.PI / 180.0);
      float f2 = class_3532.method_15362(f1);
      float f3 = class_3532.method_15374(f1);
      float f4 = class_3532.method_15362(f);
      float f5 = class_3532.method_15374(f);
      return new class_243(f3 * f4, -f5, f2 * f4);
   }

   public static class_243 getPlayerLookVec(class_1657 player) {
      return getPlayerLookVec(player.method_36454(), player.method_36455());
   }

   public static class_239 getHitResult(double radius) {
      return getHitResult(FrTlean.mc.field_1724, false, FrTlean.mc.field_1724.method_36454(), FrTlean.mc.field_1724.method_36455(), radius);
   }

   public static class_239 getHitResult(class_1657 entity, boolean ignoreInvisibles, float yaw, float pitch, double distance) {
      if (entity != null && FrTlean.mc.field_1687 != null) {
         class_243 class_243 = entity.method_5836(class_9779.field_51956.method_60637(true));
         class_243 class_243x = getPlayerLookVec(yaw, pitch);
         class_243 class_243xx = class_243.method_1031(class_243x.field_1352 * distance, class_243x.field_1351 * distance, class_243x.field_1350 * distance);
         class_239 class_239 = FrTlean.mc.field_1687.method_17742(new class_3959(class_243, class_243xx, class_3960.field_17559, class_242.field_1348, entity));
         double d0 = distance * distance;
         if (class_239 != null) {
            d0 = class_239.method_17784().method_1025(class_243);
         }

         class_243 class_243xxx = class_243.method_1031(class_243x.field_1352 * distance, class_243x.field_1351 * distance, class_243x.field_1350 * distance);
         class_238 class_238 = entity.method_5829().method_18804(class_243x.method_1021(distance)).method_1009(1.0, 1.0, 1.0);
         class_3966 class_3966 = class_1675.method_18075(
            entity,
            class_243,
            class_243xxx,
            class_238,
            entityx -> !entityx.method_7325() && entityx.method_5863() && (!entityx.method_5767() || !ignoreInvisibles),
            d0
         );
         if (class_3966 != null) {
            class_243 class_243xxxx = class_3966.method_17784();
            double d1 = class_243.method_1025(class_243xxxx);
            if (distance > distance && d1 > Math.pow(distance, 2.0) || d1 < d0 || class_239 == null) {
               class_239 = (class_239)(d1 > Math.pow(distance, 2.0)
                  ? class_3965.method_17778(
                     class_243xxxx,
                     class_2350.method_10142(class_243x.field_1352, class_243x.field_1351, class_243x.field_1350),
                     class_2338.method_49638(class_243xxxx)
                  )
                  : class_3966);
            }
         }

         return class_239;
      } else {
         return null;
      }
   }

   public static void placeBlock(class_3965 blockHit, boolean swingHand) {
      class_1269 class_1269 = FrTlean.mc.field_1761.method_2896(FrTlean.mc.field_1724, class_1268.field_5808, blockHit);
      if (class_1269.method_23665()) {
         if (Mc.shouldSwing(class_1269) && swingHand) {
            FrTlean.mc.field_1724.method_6104(class_1268.field_5808);
         }
      }
   }

   /**
    * Whether his shield points away from the player. The game asks only for the direction on the map, and for the head, not for how high one of them stands
    * or how far down he looks. Right above him no direction is away.
    */
   public static boolean isShieldFacingAway(class_1657 player) {
      if (FrTlean.mc.field_1724 == null || player == null) {
         return false;
      }

      class_243 me = Mc.pos(FrTlean.mc.field_1724);
      class_243 him = Mc.pos(player);
      double x = me.field_1352 - him.field_1352;
      double z = me.field_1350 - him.field_1350;
      double far = Math.sqrt(x * x + z * z);
      double yaw = Math.toRadians(player.method_5791());
      return far > 0.35 && (-Math.sin(yaw) * x + Math.cos(yaw) * z) / far < -0.05;
   }

   public static boolean isTool(class_1799 itemStack) {
      return Mc.isDiamondOrNetheriteTool(itemStack);
   }

   public static void hitEntity(class_1297 entity, boolean swingHand) {
      FrTlean.mc.field_1761.method_2918(FrTlean.mc.field_1724, entity);
      if (swingHand) {
         FrTlean.mc.field_1724.method_6104(class_1268.field_5808);
      }
   }
}
