package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import java.awt.Color;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_332;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_7833;
import org.joml.Matrix4f;

public final class RenderUtils {
   private RenderUtils() {
   }

   private static class_4184 camera() {
      return FrTlean.mc.field_1773.method_19418();
   }

   public static class_243 getCameraPos() {
      return Mc.camPos(camera());
   }

   /** Moves the stack from the world's axes to the camera's. */
   public static void toCamera(class_4587 matrices) {
      matrices.method_22907(class_7833.field_40714.rotationDegrees(camera().method_19329()));
      matrices.method_22907(class_7833.field_40716.rotationDegrees(camera().method_19330() + 180.0F));
   }

   private static Matrix4f matrix(class_4587 matrices) {
      return matrices.method_23760().method_23761();
   }

   private static double[][] corners(double x, double y, double x2, double y2, double radius) {
      return new double[][]{{x2 - radius, y2 - radius}, {x2 - radius, y + radius}, {x + radius, y + radius}, {x + radius, y2 - radius}};
   }

   public static void renderRoundedQuad(class_4587 matrices, Color color, double x, double y, double x2, double y2, double radius, double samples) {
      int steps = (int)Math.ceil(samples);
      float[] points = new float[(steps + 1) * 8];
      int at = 0;

      for (double[] corner : corners(x, y, x2, y2, radius)) {
         int turn = at / ((steps + 1) * 2);

         for (int i = 0; i <= steps; i++) {
            double angle = Math.toRadians(turn * 90.0 + Math.min(90.0, i * 90.0 / samples));
            points[at++] = (float)(corner[0] + Math.sin(angle) * radius);
            points[at++] = (float)(corner[1] + Math.cos(angle) * radius);
         }
      }

      Draw.fan(matrix(matrices), points, at / 2, color);
   }

   public static void renderRoundedOutline(
      class_332 context, Color color, double x, double y, double x2, double y2, double radius, double width, double samples
   ) {
      int steps = (int)Math.ceil(samples);
      float[] points = new float[(steps + 1) * 16 + 4];
      int at = 0;

      for (double[] corner : corners(x, y, x2, y2, radius)) {
         int turn = at / ((steps + 1) * 4);

         for (int i = 0; i <= steps; i++) {
            double angle = Math.toRadians(turn * 90.0 + Math.min(90.0, i * 90.0 / samples));
            points[at++] = (float)(corner[0] + Math.sin(angle) * radius);
            points[at++] = (float)(corner[1] + Math.cos(angle) * radius);
            points[at++] = (float)(corner[0] + Math.sin(angle) * (radius + width));
            points[at++] = (float)(corner[1] + Math.cos(angle) * (radius + width));
         }
      }

      System.arraycopy(points, 0, points, at, 4);
      Draw.strip(matrix(Draw.pose(context)), points, at / 2 + 2, color);
   }

   public static void renderCircle(class_4587 matrices, Color color, double x, double y, double radius, int segments) {
      int step = 360 / Math.max(4, Math.min(360, segments));
      float[] points = new float[(360 / step + 1) * 2];
      int at = 0;

      for (int angle = 0; angle < 360; angle += step) {
         points[at++] = (float)(x + Math.sin(Math.toRadians(angle)) * radius);
         points[at++] = (float)(y + Math.cos(Math.toRadians(angle)) * radius);
      }

      Draw.fan(matrix(matrices), points, at / 2, color);
   }

   public static void renderStar(class_4587 matrices, Color color, double x, double y, double radius) {
      float[] points = new float[24];
      points[0] = (float)x;
      points[1] = (float)y;

      for (int i = 0; i <= 10; i++) {
         double angle = Math.toRadians(-90.0 - i * 36.0);
         double reach = i % 2 == 0 ? radius : radius * 0.45;
         points[i * 2 + 2] = (float)(x + Math.cos(angle) * reach);
         points[i * 2 + 3] = (float)(y + Math.sin(angle) * reach);
      }

      Draw.fan(matrix(matrices), points, 12, color);
   }

   public static void renderFilledBox(class_4587 matrices, float x, float y, float z, float x2, float y2, float z2, Color color) {
      float[] points = {
         x, y, z, x, y, z, x, y, z, x, y, z2, x, y2, z, x, y2, z2, x, y2, z2, x, y, z2, x2, y2, z2, x2, y, z2,
         x2, y, z2, x2, y, z, x2, y2, z2, x2, y2, z, x2, y2, z, x2, y, z, x, y2, z, x, y, z, x, y, z, x2, y, z,
         x, y, z2, x2, y, z2, x2, y, z2, x, y2, z, x, y2, z, x, y2, z2, x2, y2, z, x2, y2, z2, x2, y2, z2, x2, y2, z2
      };
      Draw.worldStrip(matrix(matrices), points, points.length / 3, color);
   }

   public static void renderLine(class_4587 matrices, Color color, class_243 start, class_243 end, float width) {
      Draw.worldLine(matrix(matrices), start, end, color, width);
   }

   public static void renderTracer(class_4587 matrices, Color color, class_243 start, class_243 end) {
      class_243 camera = getCameraPos();
      matrices.method_22903();
      toCamera(matrices);
      renderLine(matrices, color, start.method_1020(camera), end.method_1020(camera), 1.0F);
      matrices.method_22909();
   }

   public static void renderBlockOutline(class_4587 matrices, class_2338 pos, Color color) {
      class_243 origin = new class_243(pos.method_10263(), pos.method_10264(), pos.method_10260()).method_1020(getCameraPos());
      matrices.method_22903();
      toCamera(matrices);

      for (int corner = 0; corner < 8; corner++) {
         for (int axis = 1; axis < 8; axis <<= 1) {
            if ((corner & axis) == 0) {
               renderLine(matrices, color, corner(origin, corner), corner(origin, corner | axis), 1.0F);
            }
         }
      }

      matrices.method_22909();
   }

   private static class_243 corner(class_243 origin, int corner) {
      return origin.method_1031(corner & 1, corner >> 1 & 1, corner >> 2 & 1);
   }

   public static void renderCircle3D(class_4587 matrices, Color color, class_243 center, double radius, double yOffset) {
      class_243 middle = center.method_1020(getCameraPos()).method_1031(0.0, yOffset, 0.0);
      matrices.method_22903();
      toCamera(matrices);
      class_243 last = middle.method_1031(radius, 0.0, 0.0);

      for (int i = 1; i <= 48; i++) {
         double angle = Math.toRadians(i * 7.5);
         class_243 next = middle.method_1031(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
         renderLine(matrices, color, last, next, 1.0F);
         last = next;
      }

      matrices.method_22909();
   }
}
