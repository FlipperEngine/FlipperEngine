package flipperv2.rt;

/**
 * Leans everything that is drawn flat back into space, as if the menu were a sheet hanging in front of the player. Works in window pixels: the
 * version's own Draw sends every corner through here while it is on.
 */
public final class Warp {
   public static boolean on;
   private static double middleX;
   private static double middleY;
   private static double far = 1.0;
   private static double sinYaw;
   private static double cosYaw = 1.0;
   private static double sinPitch;
   private static double cosPitch = 1.0;
   private static double wide = 1.0;
   private static double tall = 1.0;
   private static double lift;

   private Warp() {
   }

   /** Angles in degrees; distance is how many pixels the eye is away from the sheet; wide and tall stretch it around its middle first. */
   public static void set(double x, double y, double distance, double yaw, double pitch, double stretchX, double stretchY) {
      middleX = x;
      middleY = y;
      far = Math.max(1.0, distance);
      sinYaw = Math.sin(Math.toRadians(yaw));
      cosYaw = Math.cos(Math.toRadians(yaw));
      sinPitch = Math.sin(Math.toRadians(pitch));
      cosPitch = Math.cos(Math.toRadians(pitch));
      wide = Math.max(0.01, stretchX);
      tall = Math.max(0.01, stretchY);
      lift = 0.0;
      on = Math.abs(yaw) > 0.01 || Math.abs(pitch) > 0.01 || Math.abs(wide - 1.0) > 1.0E-4 || Math.abs(tall - 1.0) > 1.0E-4;
   }

   /** How far what comes next stands out of the sheet, in pixels. */
   public static void lift(double pixels) {
      lift = pixels;
   }

   private static double depth(double x, double y) {
      return Math.max(0.05, 1.0 - ((y * sinPitch + lift * cosPitch) * cosYaw - x * sinYaw) / far);
   }

   public static float x(float x, float y) {
      double dx = (x - middleX) * wide;
      double dy = (y - middleY) * tall;
      return (float)(middleX + (dx * cosYaw + (dy * sinPitch + lift * cosPitch) * sinYaw) / depth(dx, dy));
   }

   public static float y(float x, float y) {
      double dx = (x - middleX) * wide;
      double dy = (y - middleY) * tall;
      return (float)(middleY + (dy * cosPitch - lift * sinPitch) / depth(dx, dy));
   }

   /** The place on the sheet that is seen at this pixel. */
   public static double[] under(double x, double y) {
      double u = x - middleX;
      double v = y - middleY;
      double a = cosYaw - u * sinYaw / far;
      double b = sinPitch * sinYaw + u * sinPitch * cosYaw / far;
      double c = -v * sinYaw / far;
      double d = cosPitch + v * sinPitch * cosYaw / far;
      double whole = a * d - b * c;
      return Math.abs(whole) < 1.0E-6
         ? new double[]{x, y}
         : new double[]{middleX + (u * d - b * v) / whole / wide, middleY + (a * v - c * u) / whole / tall};
   }
}
