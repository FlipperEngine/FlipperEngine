package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.AnimationPreview;
import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1044;
import net.minecraft.class_332;
import net.minecraft.class_8685;
import org.joml.Matrix4f;

/** The player holding on to a line of the menu. Lengths are in skin pixels, with the line at y = 0 and down being positive. */
final class Hanger {
   private final Puppet.Joint swing = new Puppet.Joint();
   private final Puppet.Joint turn = new Puppet.Joint();
   private final Puppet.Joint drop = new Puppet.Joint();
   /** Right arm, left arm, right leg, left leg: outwards and forwards in degrees; then the knees. */
   private final Puppet.Joint[] out = joints(4);
   private final Puppet.Joint[] lift = joints(4);
   private final Puppet.Joint[] knee = joints(2);
   private AnimationPreview.Pose pose;
   private double time;
   private float left;
   private float top;
   private float unit = 1.0F;

   private static Puppet.Joint[] joints(int count) {
      Puppet.Joint[] result = new Puppet.Joint[count];

      for (int i = 0; i < count; i++) {
         result[i] = new Puppet.Joint();
      }

      return result;
   }

   boolean contains(double x, double y) {
      return this.pose != null && Math.abs(x - this.left) < 13.0F * this.unit && y > this.top + 4.0F && y < this.top + 52.0F * this.unit;
   }

   void push(double x) {
      this.swing.speed += (x < this.left ? -1.0 : 1.0) * 150.0;
      this.turn.speed += (x < this.left ? 1.0 : -1.0) * 260.0;
   }

   void hide() {
      this.pose = null;
   }

   private void update(AnimationPreview.Pose pose, double delta, double look) {
      if (this.pose != pose) {
         if (this.pose == null) {
            this.drop.at = -60.0;
         }

         this.pose = pose;
         this.time = 0.0;
         this.swing.speed += 60.0;
      }

      this.time += delta;
      double t = this.time;
      double[] arms = {0.0, 0.0, 0.0, 0.0};
      double[] legs = {3.0 + 2.0 * Math.sin(t * 1.7), 3.0 - 2.0 * Math.sin(t * 1.7), 7.0 * Math.sin(t * 2.1), -7.0 * Math.sin(t * 2.1)};
      double[] knees = {12.0, 12.0};
      double facing = 22.0 * look;
      double lean = 3.5 * Math.sin(t * 1.5);
      double low = 0.0;
      switch (pose) {
         case Two_Hands -> {
            arms = new double[]{174.0, 174.0, 0.0, 0.0};
            // Tries a pull-up now and then, and runs out of strength.
            double cycle = t % 7.0;
            double pull = cycle > 4.6 ? Math.sin((cycle - 4.6) / 2.4 * Math.PI) : 0.0;
            low = -4.6 * pull;
            arms[0] = arms[1] = 174.0 - 34.0 * pull;
            if (pull > 0.2) {
               legs[2] = 34.0 * Math.sin(t * 11.0);
               legs[3] = -legs[2];
               knees[0] = knees[1] = 45.0;
            }
         }
         case One_Hand -> {
            boolean other = (int)(t / 5.0) % 2 == 1;
            double wave = 118.0 + 22.0 * Math.sin(t * 8.0);
            arms = other ? new double[]{wave, 178.0, 0.0, 0.0} : new double[]{178.0, wave, 0.0, 0.0};
            lean = (other ? -1.0 : 1.0) * (9.0 + 4.0 * Math.sin(t * 2.0));
            facing += (other ? -1.0 : 1.0) * 18.0;
         }
         case Swing -> {
            lean = 0.0;
            double phase = Math.sin(t * 2.2);
            facing = 58.0;
            arms = new double[]{14.0, 14.0, 128.0, 128.0};
            legs = new double[]{2.0, 2.0, 84.0, 84.0};
            knees = new double[]{52.0 - 46.0 * phase, 52.0 - 46.0 * phase};
            lean = 24.0 * Math.sin(t * 2.2 + 0.5);
         }
         case Upside_Down -> {
            facing += 14.0 * Math.sin(t * 0.8);
            arms = new double[]{16.0 + 7.0 * Math.sin(t * 1.9), 16.0 - 7.0 * Math.sin(t * 1.9), 172.0 + 8.0 * Math.sin(t * 2.6), 172.0 - 8.0 * Math.sin(t * 2.6)};
            legs = new double[]{4.0, 4.0, 0.0, 0.0};
            knees = new double[]{118.0, 118.0};
            lean = 7.0 * Math.sin(t * 1.3);
         }
         case Rope_Climb -> {
            // Hand over hand to the top, then slides all the way down.
            double cycle = t % 8.0;
            boolean slides = cycle > 6.4;
            low = slides ? 20.0 * Puppet.smooth(Math.min(1.0, (cycle - 6.4) / 1.1)) : 20.0 * (1.0 - cycle / 6.4);
            double step = slides ? 0.0 : Math.sin(t * 6.0);
            arms = new double[]{27.0, 27.0, 150.0 + 22.0 * step, 150.0 - 22.0 * step};
            legs = new double[]{-9.0, -9.0, 52.0 - 20.0 * step, 52.0 + 20.0 * step};
            knees = new double[]{74.0 - 20.0 * step, 74.0 + 20.0 * step};
            facing = 60.0 + 8.0 * look;
         }
         case Tangled -> {
            // Caught by one foot, spinning on the rope and trying to reach it.
            double cycle = t % 6.0;
            double reach = cycle > 3.6 ? Math.sin((cycle - 3.6) / 2.4 * Math.PI) : 0.0;
            facing = 40.0 * Math.sin(t * 0.9);
            arms = new double[]{30.0 + 14.0 * Math.sin(t * 7.0), 30.0 - 14.0 * Math.sin(t * 7.0), 130.0 - 95.0 * reach, 150.0 - 105.0 * reach};
            legs = new double[]{0.0, 38.0 + 8.0 * Math.sin(t * 2.0), 0.0, 25.0};
            knees = new double[]{0.0, 70.0};
            lean = 10.0 * Math.sin(t * 1.1) + 5.0 * Math.sin(t * 7.0) * reach;
         }
      }

      for (double rest = delta; rest > 0.0; rest -= 0.008) {
         double step = Math.min(rest, 0.008);
         this.swing.step(lean, 22.0, 2.0, step);
         this.turn.step(facing, 24.0, 4.0, step);
         this.drop.step(low, 60.0, 12.0, step);

         for (int i = 0; i < 4; i++) {
            this.out[i].step(i < 2 ? arms[i] : legs[i - 2], 90.0, 13.0, step);
            this.lift[i].step(i < 2 ? arms[i + 2] : legs[i], 90.0, 13.0, step);
         }

         this.knee[0].step(knees[0], 90.0, 13.0, step);
         this.knee[1].step(knees[1], 90.0, 13.0, step);
      }
   }

   /** Call between Draw.begin and Draw.end. (x, y) is the spot on the line, look the side they turn to from -1 to 1. */
   void draw(class_332 context, AnimationPreview.Pose wanted, double delta, float x, float y, float unit, double look, Color ink) {
      this.update(wanted, delta, look);
      this.left = x;
      this.top = y;
      this.unit = unit;
      Matrix4f flat = Draw.pose(context).method_23760().method_23761();
      class_8685 skin = Mc.ownSkin();
      class_1044 texture = FrTlean.mc.method_1531().method_4619(Mc.skinTexture(skin));
      float arm = Mc.slim(skin) ? 3.0F : 4.0F;
      boolean inverted = wanted == AnimationPreview.Pose.Upside_Down || wanted == AnimationPreview.Pose.Tangled;
      boolean rope = wanted == AnimationPreview.Pose.Rope_Climb || wanted == AnimationPreview.Pose.Tangled || wanted == AnimationPreview.Pose.Swing;
      // How far below the line the middle of the body is.
      float low = (float)this.drop.at + switch (wanted) {
         case Swing -> 34.0F;
         case Upside_Down -> 12.4F;
         case Rope_Climb -> 13.0F;
         case Tangled -> 31.0F;
         case One_Hand -> 18.6F;
         default -> 18.4F;
      };
      Matrix4f line = new Matrix4f(flat).translate(x, y, 0.0F).scale(unit).rotateZ(Puppet.radians(this.swing.at));
      Matrix4f root = new Matrix4f().translate(x, y, 0.0F).scale(unit).rotateZ(Puppet.radians(this.swing.at));
      if (wanted == AnimationPreview.Pose.One_Hand) {
         float side = this.out[0].at > this.out[1].at ? 1.0F : -1.0F;
         root.translate(side * 5.5F, 0.0F, 0.0F);
      } else if (wanted == AnimationPreview.Pose.Tangled) {
         root.translate(-2.0F, 0.0F, 0.0F);
      } else if (wanted == AnimationPreview.Pose.Rope_Climb) {
         root.translate(-5.6F, 0.0F, 0.0F);
      }

      root.translate(0.0F, low, 0.0F).rotateX(Puppet.radians(-6.0)).rotateY(Puppet.radians(this.turn.at));
      if (inverted) {
         root.rotateZ((float)Math.PI);
      }

      Matrix4f head = new Matrix4f(root).translate(0.0F, -6.0F, 0.0F);
      head.rotateX(Puppet.radians(wanted == AnimationPreview.Pose.Rope_Climb ? 22.0 : inverted ? -14.0 : 4.0 * Math.sin(this.time * 1.2)));
      head.rotateY(Puppet.radians(12.0 * look));
      List<Puppet.Face> faces = new ArrayList<>(60);
      Puppet.box(faces, head, -4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, 0, 0, 32, 0, 0.5F);
      Puppet.box(faces, root, -4.0F, -6.0F, -2.0F, 8.0F, 12.0F, 4.0F, 16, 16, 16, 32, 0.25F);
      for (int i = 0; i < 2; i++) {
         float side = i == 0 ? -1.0F : 1.0F;
         // Hanging by the hands pulls the shoulders up beside the head.
         float shrug = 5.0F * (float)Math.max(0.0, Math.min(1.0, (this.out[i].at - 125.0) / 45.0));
         Matrix4f part = new Matrix4f(root).translate(side * (4.0F + arm / 2.0F), -4.0F - shrug, 0.0F);
         part.rotateZ(Puppet.radians(this.out[i].at * -side)).rotateX(Puppet.radians(this.lift[i].at));
         Puppet.box(faces, part, -arm / 2.0F, -2.0F, -2.0F, arm, 12.0F, 4.0F, i == 0 ? 40 : 32, i == 0 ? 16 : 48, i == 0 ? 40 : 48, i == 0 ? 32 : 48, 0.25F);
         Matrix4f thigh = new Matrix4f(root).translate(side * 2.0F, 6.0F, 0.0F);
         thigh.rotateZ(Puppet.radians(this.out[i + 2].at * -side)).rotateX(Puppet.radians(this.lift[i + 2].at));
         leg(faces, thigh, i, 0.0F);
         leg(faces, new Matrix4f(thigh).translate(0.0F, 6.0F, 0.0F).rotateX(Puppet.radians(-this.knee[i].at)), i, 6.0F);
      }

      faces.sort((a, b) -> Float.compare(a.depth(), b.depth()));
      float[] corners = new float[faces.size() * 16];
      int[] tints = new int[faces.size()];

      for (int i = 0; i < tints.length; i++) {
         System.arraycopy(faces.get(i).quad(), 0, corners, i * 16, 16);
         tints[i] = faces.get(i).tint();
      }

      if (rope) {
         float reach = wanted == AnimationPreview.Pose.Swing ? 41.5F : wanted == AnimationPreview.Pose.Tangled ? 15.0F : 52.0F;
         if (wanted == AnimationPreview.Pose.Swing) {
            this.cord(line, -5.5F, reach, ink);
            bar(line, -7.5F, reach, 15.0F, 1.6F, ink);
         } else {
            this.cord(line, 0.0F, reach + (wanted == AnimationPreview.Pose.Tangled ? low - 31.0F : 0.0F), ink);
         }
      }

      Draw.quads(context, flat, texture, corners, tints);
      if (wanted == AnimationPreview.Pose.Swing) {
         this.cord(line, 5.5F, 41.5F, ink);
      } else if (wanted == AnimationPreview.Pose.Tangled) {
         for (int i = 0; i < 3; i++) {
            bar(line, -2.8F, low - 18.4F + i * 1.1F, 5.6F, 0.6F, ink);
         }
      }
   }

   /** Half a leg; the picture on the skin is cut at the knee. */
   static void leg(List<Puppet.Face> faces, Matrix4f part, int side, float from) {
      Puppet.box(faces, part, -2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, side == 0 ? 0 : 16, (side == 0 ? 16 : 48) + (int)from, 0, (side == 0 ? 32 : 48) + (int)from, 0.25F);
   }

   private void cord(Matrix4f line, float x, float length, Color ink) {
      float[] points = new float[4 * 9];

      for (int i = 0; i <= 8; i++) {
         float along = i / 8.0F;
         float bend = (float)(Math.sin(along * Math.PI) * this.swing.speed * -0.006);
         points[i * 4] = x + bend + 0.28F;
         points[i * 4 + 1] = along * length;
         points[i * 4 + 2] = x + bend - 0.28F;
         points[i * 4 + 3] = along * length;
      }

      Draw.strip(line, points, 18, ink);
   }

   private static void bar(Matrix4f line, float x, float y, float width, float height, Color ink) {
      Draw.strip(line, new float[]{x + width, y, x, y, x + width, y + height, x, y + height}, 4, ink);
   }
}
