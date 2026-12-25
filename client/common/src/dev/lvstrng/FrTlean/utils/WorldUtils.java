package dev.lvstrng.FrTlean.utils;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Friends;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1675;
import net.minecraft.class_1799;
import net.minecraft.class_1923;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2818;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_9779;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;

public final class WorldUtils {
   public static boolean isDeadBodyNearby() {
      return FrTlean.mc
         .field_1687
         .method_18456()
         .parallelStream()
         .filter(e -> e != FrTlean.mc.field_1724)
         .filter(e -> e.method_5858(FrTlean.mc.field_1724) <= 36.0)
         .anyMatch(class_1309::method_29504);
   }

   /** Someone died next to the player and nobody else is left to fight there. */
   public static boolean isFightOver() {
      return isDeadBodyNearby()
         && FrTlean.mc.field_1687.method_18456().stream()
            .noneMatch(e -> e != FrTlean.mc.field_1724 && !e.method_29504() && !e.method_7325() && e.method_5858(FrTlean.mc.field_1724) <= 144.0);
   }

   public static class_1297 findNearestEntity(class_1657 toPlayer, float radius, boolean seeOnly) {
      float f = Float.MAX_VALUE;
      class_1297 class_1297 = null;

      assert FrTlean.mc.field_1687 != null;

      for (class_1297 class_1297x : FrTlean.mc.field_1687.method_18112()) {
         float f1 = class_1297x.method_5739(toPlayer);
         if (class_1297x != toPlayer && f1 <= radius && FrTlean.mc.field_1724.method_6057(class_1297x) == seeOnly && f1 < f) {
            f = f1;
            class_1297 = class_1297x;
         }
      }

      return class_1297;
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

   public static Stream<class_2818> getLoadedChunks() {
      int i = Math.max(2, FrTlean.mc.field_1690.method_38521()) + 3;
      int j = i * 2 + 1;
      class_1923 class_1923 = FrTlean.mc.field_1724.method_31476();
      class_1923 class_1923x = new class_1923(class_1923.field_9181 - i, class_1923.field_9180 - i);
      class_1923 class_1923xx = new class_1923(class_1923.field_9181 + i, class_1923.field_9180 + i);
      return Stream.<class_1923>iterate(class_1923x, pos -> {
            int k = pos.field_9181;
            int l = pos.field_9180;
            if (++k > class_1923x.field_9181) {
               k = class_1923xx.field_9181;
               l++;
            }

            if (l > class_1923x.field_9180) {
               throw new IllegalStateException("Stream limit didn't work.");
            } else {
               return new class_1923(k, l);
            }
         })
         .limit((long)j * j)
         .filter(c -> FrTlean.mc.field_1687.method_8393(c.field_9181, c.field_9180))
         .map(c -> FrTlean.mc.field_1687.method_8497(c.field_9181, c.field_9180))
         .filter(Objects::nonNull);
   }

   public static boolean isShieldFacingAway(class_1657 player) {
      if (FrTlean.mc.field_1724 != null && player != null) {
         class_243 class_243 = Mc.pos(FrTlean.mc.field_1724);
         class_243 class_243x = Mc.pos(player);
         class_243 class_243xx = class_243.method_1020(class_243x).method_1029();
         float f = player.method_36454();
         float f1 = player.method_36455();
         class_243 class_243xxx = new class_243(
               -Math.sin(Math.toRadians(f)) * Math.cos(Math.toRadians(f1)),
               -Math.sin(Math.toRadians(f1)),
               Math.cos(Math.toRadians(f)) * Math.cos(Math.toRadians(f1))
            )
            .method_1029();
         double d0 = class_243xxx.method_1026(class_243xx);
         return d0 < 0.0;
      } else {
         return false;
      }
   }

   public static boolean isLowTierSword(class_1799 itemStack) {
      if (itemStack == null) {
         return false;
      } else {
         String s = itemStack.method_7909().method_7876();
         return "item.minecraft.wooden_sword".equals(s)
            || "item.minecraft.stone_sword".equals(s)
            || "item.minecraft.iron_sword".equals(s)
            || "item.minecraft.golden_sword".equals(s);
      }
   }

   public static boolean isTool(class_1799 itemStack) {
      return Mc.isDiamondOrNetheriteTool(itemStack);
   }

   public static boolean isCrit(class_1657 player, class_1297 target) {
      return player.method_7261(0.5F) > 0.9F
         && player.field_6017 > 0.0F
         && !player.method_24828()
         && !player.method_6101()
         && !player.method_5869()
         && !player.method_6059(class_1294.field_5919)
         && target instanceof class_1309;
   }

   public static void hitEntity(class_1297 entity, boolean swingHand) {
      FrTlean.mc.field_1761.method_2918(FrTlean.mc.field_1724, entity);
      if (swingHand) {
         FrTlean.mc.field_1724.method_6104(class_1268.field_5808);
      }
   }
}
