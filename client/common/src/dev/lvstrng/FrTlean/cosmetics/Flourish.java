package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.module.modules.vfx.SwordInspect;
import org.joml.Matrix4f;

/**
 * What a hand can do with a sword to show it. A row is a moment: seconds, the way in blocks to the right, up and towards the eye, and the turn in
 * degrees around the same three.
 */
public enum Flourish {
   /** Brought in front of the eye flat, one side, then the other. */
   TURN_OVER(
      1.25,
      new double[][]{
         {0.00, 0.00, 0.00, 0.00, 0, 0, 0},
         {0.45, -0.22, 0.08, -0.32, 4, 58, 34},
         {0.90, -0.34, 0.14, -0.42, 0, 84, 52},
         {1.25, -0.36, 0.15, -0.43, 0, 90, 54},
         {1.65, -0.36, 0.15, -0.43, 0, 96, 54},
         {2.25, -0.36, 0.15, -0.43, 0, 270, 54},
         {2.75, -0.34, 0.14, -0.42, 0, 280, 50},
         {3.20, -0.14, 0.05, -0.18, 0, 340, 18},
         {3.55, 0.00, 0.00, 0.00, 0, 360, 0}
      }
   ),
   /** Around a finger through the guard, three times. */
   FINGER_SPIN(
      0.95,
      new double[][]{
         {0.00, 0.00, 0.00, 0.00, 0, 0, 0},
         {0.20, -0.06, 0.05, -0.20, 24, -10, 0},
         {0.42, -0.16, 0.16, -0.42, -130, -24, 0},
         {0.70, -0.20, 0.20, -0.48, -430, -30, 0},
         {0.95, -0.20, 0.20, -0.48, -710, -30, 0},
         {1.20, -0.16, 0.16, -0.42, -950, -22, 0},
         {1.50, -0.05, 0.04, -0.12, -1104, -6, 0},
         {1.75, 0.00, 0.00, 0.00, -1080, 0, 0}
      }
   ),
   /** Thrown up turning, caught by the grip. */
   TOSS(
      0.8,
      new double[][]{
         {0.00, 0.00, 0.00, 0.00, 0, 0, 0},
         {0.22, -0.04, -0.14, -0.10, 18, 0, 0},
         {0.45, -0.18, 0.20, -0.45, -130, -30, 0},
         {0.80, -0.26, 0.42, -0.60, -380, -50, 0},
         {1.15, -0.20, 0.20, -0.45, -630, -30, 0},
         {1.40, -0.05, -0.12, -0.10, -738, 0, 0},
         {1.60, 0.00, -0.03, 0.00, -714, 0, 0},
         {1.85, 0.00, 0.00, 0.00, -720, 0, 0}
      }
   ),
   /** Upright before the face, then swept down to the side. */
   SALUTE(
      1.05,
      new double[][]{
         {0.00, 0.00, 0.00, 0.00, 0, 0, 0},
         {0.45, -0.36, 0.06, -0.34, -20, 60, 0},
         {0.80, -0.46, 0.10, -0.40, -20, 86, 0},
         {1.30, -0.46, 0.10, -0.40, -20, 90, 0},
         {1.60, -0.30, 0.12, -0.35, -30, 60, -40},
         {1.85, -0.02, -0.02, -0.25, -50, 20, -50},
         {2.25, 0.02, -0.04, -0.12, -24, 6, -20},
         {2.70, 0.00, 0.00, 0.00, 0, 0, 0}
      }
   ),
   /** Once around its own length while it leans over. */
   ORBIT(
      1.2,
      new double[][]{
         {0.00, 0.00, 0.00, 0.00, 0, 0, 0},
         {0.40, -0.22, 0.08, -0.30, -12, 50, 10},
         {0.85, -0.34, 0.12, -0.42, -18, 150, 16},
         {1.30, -0.36, 0.13, -0.43, -18, 240, 16},
         {1.75, -0.26, 0.09, -0.32, -12, 325, 10},
         {2.10, -0.08, 0.03, -0.10, -4, 364, 2},
         {2.40, 0.00, 0.00, 0.00, 0, 360, 0}
      }
   ),
   /** Held along the eye to see whether the blade is straight. */
   BLADE_CHECK(
      1.1,
      new double[][]{
         {0.00, 0.00, 0.00, 0.00, 0, 0, 0},
         {0.50, -0.30, 0.20, -0.20, -70, -8, 0},
         {0.90, -0.36, 0.24, -0.24, -84, -10, 0},
         {1.20, -0.36, 0.24, -0.24, -84, -10, 0},
         {1.60, -0.36, 0.24, -0.26, -84, -10, 90},
         {2.05, -0.35, 0.23, -0.26, -82, -10, 96},
         {2.40, -0.18, 0.12, -0.14, -36, -4, 30},
         {2.80, 0.00, 0.00, 0.00, 0, 0, 0}
      }
   );

   /** Where the hand holds it, seen from where the game places the picture of the sword. */
   private static final float GRIP_X = 0.07F;
   private static final float GRIP_Y = -0.09F;
   private static final float GRIP_Z = -0.03F;
   private final double rest;
   private final double[][] rows;

   Flourish(double rest, double[][] rows) {
      this.rest = rest;
      this.rows = rows;
   }

   public static Flourish of(SwordInspect.Move move) {
      return values()[Math.max(0, move.ordinal() - 1)];
   }

   public double length() {
      return this.rows[this.rows.length - 1][0];
   }

   /** The moment in which it is seen best. */
   public double rest() {
      return this.rest;
   }

   /** A curve through all rows that never stops in between. */
   private double value(double time, int part) {
      int i = 0;

      while (i < this.rows.length - 2 && this.rows[i + 1][0] <= time) {
         i++;
      }

      double from = this.rows[i][0];
      double span = this.rows[i + 1][0] - from;
      double t = Math.max(0.0, Math.min(1.0, (time - from) / span));
      double a = this.rows[i][part];
      double b = this.rows[i + 1][part];
      double in = this.slope(i, part) * span;
      double out = this.slope(i + 1, part) * span;
      double t2 = t * t;
      double t3 = t2 * t;
      return (2 * t3 - 3 * t2 + 1) * a + (t3 - 2 * t2 + t) * in + (-2 * t3 + 3 * t2) * b + (t3 - t2) * out;
   }

   private double slope(int i, int part) {
      if (i == 0 || i == this.rows.length - 1) {
         return 0.0;
      }

      double before = (this.rows[i][part] - this.rows[i - 1][part]) / (this.rows[i][0] - this.rows[i - 1][0]);
      double after = (this.rows[i + 1][part] - this.rows[i][part]) / (this.rows[i + 1][0] - this.rows[i][0]);
      // At a turning point it rests; elsewhere the gentler of the two sides keeps it from swinging past.
      return before * after <= 0.0 ? 0.0 : 2.0 * before * after / (before + after);
   }

   /** Weight lets it go back to where the hand is, from 1 to 0. */
   public Matrix4f at(double time, double weight, double reach, boolean left) {
      double full = weight * reach;
      float side = left ? -1.0F : 1.0F;
      float x = (float)(this.value(time, 1) * full) * side;
      float y = (float)(this.value(time, 2) * full);
      float z = (float)(this.value(time, 3) * full);
      float rx = turn(this.value(time, 4), weight);
      float ry = turn(this.value(time, 5), weight) * side;
      float rz = turn(this.value(time, 6), weight) * side;
      return new Matrix4f()
         .translate(x + GRIP_X * side, y + GRIP_Y, z + GRIP_Z)
         .rotateY(ry)
         .rotateX(rx)
         .rotateZ(rz)
         .translate(-GRIP_X * side, -GRIP_Y, -GRIP_Z);
   }

   private static float turn(double degrees, double weight) {
      // On its way back it takes the short way round.
      return (float)Math.toRadians(weight >= 1.0 ? degrees : Math.IEEEremainder(degrees, 360.0) * weight);
   }
}
