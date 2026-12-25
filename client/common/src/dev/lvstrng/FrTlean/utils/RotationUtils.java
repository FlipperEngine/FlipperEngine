package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.utils.rotation.Rotation;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3532;

public final class RotationUtils {
   public static class_243 getEyesPos(class_1657 player) {
      return RenderUtils.getCameraPos();
   }

   public static class_2338 getCameraBlockPos() {
      return FrTlean.mc.field_1773.method_19418().method_19328();
   }

   public static class_2338 getEyesBlockPos() {
      return new class_2338(
         (int)getEyesPos(FrTlean.mc.field_1724).field_1352,
         (int)getEyesPos(FrTlean.mc.field_1724).field_1351,
         (int)getEyesPos(FrTlean.mc.field_1724).field_1350
      );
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

   public static Rotation getDiff(Rotation rotation1, Rotation rotation2) {
      double d0 = Math.abs(Math.max(rotation1.yaw(), rotation2.yaw()) - Math.min(rotation1.yaw(), rotation2.yaw()));
      double d1 = Math.abs(Math.max(rotation1.pitch(), rotation2.pitch()) - Math.min(rotation1.pitch(), rotation2.pitch()));
      return new Rotation(d0, d1);
   }

   public static Rotation getSmoothRotation(Rotation from, Rotation to, double speed) {
      return new Rotation(
         class_3532.method_17821((float)speed, (float)from.yaw(), (float)to.yaw()),
         class_3532.method_17821((float)speed, (float)from.pitch(), (float)to.pitch())
      );
   }

   public static double getTotalDiff(Rotation rotation1, Rotation rotation2) {
      Rotation rotation = getDiff(rotation1, rotation2);
      return rotation.yaw() + rotation.pitch();
   }

   public static class_243 getClientLookVec() {
      return getPlayerLookVec(FrTlean.mc.field_1724);
   }

   public static Rotation getDirection(class_1297 entity, class_243 vec) {
      double d0 = vec.field_1352 - entity.method_23317();
      double d1 = vec.field_1351 - entity.method_23318();
      double d2 = vec.field_1350 - entity.method_23321();
      double d3 = class_3532.method_15355((float)(d0 * d0 + d2 * d2));
      return new Rotation(class_3532.method_15338(Math.toDegrees(Math.atan2(d2, d0)) - 90.0), -class_3532.method_15338(Math.toDegrees(Math.atan2(d1, d3))));
   }

   public static double getAngleToRotation(Rotation rotation) {
      double d0 = class_3532.method_15393(FrTlean.mc.field_1724.method_36454());
      double d1 = class_3532.method_15393(FrTlean.mc.field_1724.method_36455());
      double d2 = class_3532.method_15338(d0 - rotation.yaw());
      double d3 = class_3532.method_15338(d1 - rotation.pitch());
      return Math.sqrt(d2 * d2 + d3 * d3);
   }
}
