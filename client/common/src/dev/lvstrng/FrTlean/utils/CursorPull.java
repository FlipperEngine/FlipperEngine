package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.Random;
import net.minecraft.class_332;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * Moves the mouse cursor to a point the way a hand does: a short reaction, one main stroke with a bell shaped speed that lands a little off,
 * then small corrections. Now and then the main stroke lands on a wrong spot first. As soon as the player really moves the mouse, it is his.
 */
public final class CursorPull {
   /** An average way in the inventory (80 pixels to a 16 pixel slot) in bits, see Fitts' law. */
   private static final double AVERAGE_WAY = Math.log(80.0 / 16.0 + 1.0) / Math.log(2.0);
   private static final float[] ARROW = {0.0F, 0.0F, 0.0F, 17.0F, 3.9F, 13.4F, 6.4F, 19.2F, 8.9F, 18.1F, 6.5F, 12.5F, 11.8F, 12.2F};
   /** The desktop leaves the cursor where it is as long as it is visible (Wayland does), so it is hidden on the way and drawn here instead. */
   private static boolean stubborn;
   private static CursorPull hiding;
   private final Random random = new Random();
   private int refused;
   private int frames;
   private double frameTime;
   private boolean running;
   private long last;
   private double time;
   // Where the hand is, in window coordinates.
   private double x;
   private double y;
   // What the player's own mouse added to the way.
   private double pushX;
   private double pushY;
   /** How far his hand has gone since the start, in inventory pixels. */
   private double hand;
   private double[] lastReal;
   private double sentX;
   private double sentY;
   // The stroke: from a point in the window to a point near the target, in inventory pixels from it.
   private double fromX;
   private double fromY;
   private double endX;
   private double endY;
   private double bend;
   private double wait;
   private double took;
   private double length;
   private boolean started;
   private double average;
   private double shakePhase;

   public void stop() {
      this.running = false;
      if (hiding == this) {
         hiding = null;
         if (FrTlean.mc.field_1755 != null) {
            // Showing it again also puts the desktop's own cursor where the way ended.
            GLFW.glfwSetInputMode(FrTlean.mc.method_22683().method_4490(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
         }
      }
   }

   /** Draws the cursor while the desktop's own one is hidden. */
   public static void drawCursor(class_332 context) {
      CursorPull pull = hiding;
      if (pull == null) {
         return;
      }

      Draw.begin(context);
      Matrix4f place = new Matrix4f(Draw.pose(context).method_23760().method_23761())
         .translate((float)(pull.sentX * pixels()), (float)(pull.sentY * pixels()), 0.0F)
         .scale((float)Math.max(1.0, pixels()));

      for (int i = 0; i < 8; i++) {
         double angle = Math.PI / 4.0 * i;
         arrow(new Matrix4f(place).translate((float)Math.cos(angle) * 1.2F, (float)Math.sin(angle) * 1.2F, 0.0F), Color.WHITE);
      }

      arrow(place, Color.BLACK);
      Draw.end(context);
   }

   /** Two shapes, because a fan can only fill what its first corner sees. */
   private static void arrow(Matrix4f place, Color color) {
      Draw.fan(place, new float[]{ARROW[0], ARROW[1], ARROW[2], ARROW[3], ARROW[4], ARROW[5], ARROW[10], ARROW[11], ARROW[12], ARROW[13]}, 5, color);
      Draw.fan(place, new float[]{ARROW[4], ARROW[5], ARROW[6], ARROW[7], ARROW[8], ARROW[9], ARROW[10], ARROW[11]}, 4, color);
   }

   /** Framebuffer pixels per window coordinate. */
   private static double pixels() {
      return (double)FrTlean.mc.method_22683().method_4489() / Math.max(1, FrTlean.mc.method_22683().method_4480());
   }

   public boolean running() {
      return this.running;
   }

   /**
    * Starts the way to a new target. Call once per target.
    *
    * @param average how long the main stroke of an average way takes, in milliseconds
    * @param reaction how much of that passes before the hand moves at all; 0 when it knew already where to go
    * @param wrong a spot it lands on by mistake first, in inventory pixels from the target, or null
    */
   public void aim(double targetX, double targetY, double average, double reaction, double[] wrong) {
      if (!this.running) {
         this.running = true;
         this.hand = 0.0;
         this.pushX = 0.0;
         this.pushY = 0.0;
         this.x = HumanCursor.mouseX();
         this.y = HumanCursor.mouseY();
         this.lastReal = HumanCursor.real();
         this.sentX = this.lastReal[0];
         this.sentY = this.lastReal[1];
         this.last = System.nanoTime();
         this.shakePhase = this.random.nextDouble() * 10.0;
         this.refused = 0;
         this.frames = 0;
         if (stubborn) {
            this.hide();
         }
      }

      this.average = average / 1000.0;
      double unit = unit();
      double wayX = (targetX - this.x) / unit;
      double wayY = (targetY - this.y) / unit;
      if (wrong != null) {
         this.stroke(wayX, wayY, wrong[0] + this.near(2.0), wrong[1] + this.near(2.0), this.average * reaction * this.around(1.0, 0.2));
      } else {
         // Faster strokes scatter more, mostly along the way, and more often stop short than go too far.
         double far = Math.hypot(wayX, wayY);
         double along = far < 1.0 ? 0.0 : (-0.04 + this.random.nextGaussian() * 0.06) * far;
         double side = far < 1.0 ? 0.0 : this.random.nextGaussian() * 0.03 * far;
         double dirX = far < 1.0 ? 0.0 : wayX / far;
         double dirY = far < 1.0 ? 0.0 : wayY / far;
         this.stroke(wayX, wayY, dirX * along - dirY * side, dirY * along + dirX * side, this.average * reaction * this.around(1.0, 0.2));
      }
   }

   private void hide() {
      hiding = this;
      GLFW.glfwSetInputMode(FrTlean.mc.method_22683().method_4490(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
   }

   private static double unit() {
      return Math.max(0.5, HumanCursor.guiToWindowX());
   }

   private double near(double spread) {
      return Math.max(-2.0 * spread, Math.min(2.0 * spread, this.random.nextGaussian() * spread));
   }

   private double around(double middle, double spread) {
      return Math.max(0.2 * middle, middle + this.near(spread));
   }

   /** The next stroke, from where the hand is now. The way to the target and the end are in inventory pixels. */
   private void stroke(double wayX, double wayY, double endX, double endY, double wait) {
      double far = Math.hypot(wayX + endX, wayY + endY);
      double bits = Math.log(far / 16.0 + 1.0) / Math.log(2.0);
      this.length = this.average * (0.3 + 0.7 * bits / AVERAGE_WAY) * this.around(1.0, 0.09);
      this.endX = endX;
      this.endY = endY;
      this.bend = this.near(0.07) * far;
      this.wait = wait;
      this.took = 0.0;
      this.started = false;
   }

   /**
    * One frame of movement.
    *
    * @param resistance how far the player has to move his hand to get the mouse back: 0 at the slightest move, 1 never
    * @param shake in inventory pixels
    * @return how far the cursor is from the target once the hand has settled there, in inventory pixels; while it is on its way, a lot
    */
   public double step(double targetX, double targetY, double resistance, double shake) {
      long now = System.nanoTime();
      this.frameTime = (now - this.last) / 1.0E9;
      // Opening the inventory costs a long frame, and the way must be seen all the same: it takes three frames at least.
      double delta = Math.min(this.frames < 2 ? 0.016 : Math.max(0.024, this.length * 0.4), this.frameTime);
      this.last = now;
      this.time += delta;
      double unit = unit();
      double[] real = HumanCursor.real();
      // Some desktops do not let programs move the cursor; then it is still where it was, plus what the hand did.
      boolean moved = Math.hypot(real[0] - this.sentX, real[1] - this.sentY) <= Math.hypot(real[0] - this.lastReal[0], real[1] - this.lastReal[1]);
      if (this.frames++ > 0 && Math.hypot(this.sentX - this.lastReal[0], this.sentY - this.lastReal[1]) > 3.0) {
         this.refused = moved ? 0 : this.refused + 1;
         if (this.refused >= 2 && hiding == null) {
            stubborn = true;
            this.hide();
         }
      }

      double handX = real[0] - (moved ? this.sentX : this.lastReal[0]);
      double handY = real[1] - (moved ? this.sentY : this.lastReal[1]);
      this.hand += Math.hypot(handX, handY) / unit;
      if (resistance < 0.995 && this.hand > 2.0 + 60.0 * resistance) {
         // He wants to go somewhere: the mouse goes on from here with his hand alone.
         if (!moved) {
            HumanCursor.set(this.sentX + handX, this.sentY + handY);
         }

         this.stop();
         return Double.MAX_VALUE;
      }

      this.pushX += handX * (1.0 - resistance);
      this.pushY += handY * (1.0 - resistance);
      this.lastReal = real;
      this.took += delta;
      if (!this.started && this.took >= this.wait) {
         this.started = true;
         this.took -= this.wait;
         this.fromX = this.x;
         this.fromY = this.y;
      }

      boolean settled = false;
      if (this.started) {
         double part = Math.min(1.0, this.took / this.length);
         // Minimum jerk: the speed of a reaching hand is a smooth bell.
         double done = part * part * part * (10.0 + part * (part * 6.0 - 15.0));
         double aimX = targetX + this.endX * unit;
         double aimY = targetY + this.endY * unit;
         double wayX = aimX - this.fromX;
         double wayY = aimY - this.fromY;
         double way = Math.max(1.0E-6, Math.hypot(wayX, wayY));
         double side = this.bend * unit * Math.sin(Math.PI * done) / way;
         this.x = this.fromX + wayX * done - wayY * side;
         this.y = this.fromY + wayY * done + wayX * side;
         if (part >= 1.0) {
            double off = Math.hypot(this.endX, this.endY);
            if (off > 6.0) {
               // Beside the slot. The eye needs a moment to see it, longer when it is another slot.
               double see = off > 12.0 ? this.around(0.28, 0.06) : this.around(0.10, 0.03);
               double over = this.took - this.length;
               this.stroke(-this.endX, -this.endY, this.near(1.8), this.near(1.8), this.average * see);
               // A slow frame must not make the whole way slower.
               this.took = over;
            } else {
               settled = true;
            }
         }
      }

      // The tremor of a hand is 8 to 12 swings a second, and it swells and fades.
      double t = this.time + this.shakePhase;
      double tremble = shake * unit * (0.75 + 0.25 * Math.sin(t * 5.3));
      double shownX = this.x + this.pushX + tremble * (0.6 * Math.sin(t * 54.0) + 0.4 * Math.sin(t * 71.0 + 1.0));
      double shownY = this.y + this.pushY + tremble * (0.6 * Math.sin(t * 61.0 + 2.0) + 0.4 * Math.sin(t * 75.0));
      this.sentX = Math.rint(shownX);
      this.sentY = Math.rint(shownY);
      HumanCursor.set(this.sentX, this.sentY);
      return settled ? Math.hypot(targetX - shownX, targetY - shownY) / unit : Double.MAX_VALUE;
   }
}
