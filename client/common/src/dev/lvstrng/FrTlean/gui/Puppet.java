package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1044;
import net.minecraft.class_332;
import net.minecraft.class_8685;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The player's own skin: walks in from the right, stops beside the buttons and turns round. Everything is worked out as a handful of flat picture pieces:
 * about forty of them per frame, far less than the moving background the game draws here itself.
 */
final class Puppet {
   /** How far the thighs swing at full pace, in degrees, and how long a leg is in skin pixels. */
   private static final double STRIDE = 34.0;
   private static final double LEG = 12.0;
   /** Skin pixels per second */
   private static final double PACE = 31.0;
   private static final Picture SHADOW = new Picture("gui/halo.png");

   /** One hanging joint: pulled towards where the hand wants it, swinging past and settling. */
   static final class Joint {
      double at;
      double speed;

      void step(double target, double pull, double drag, double delta) {
         this.speed += ((target - this.at) * pull - this.speed * drag) * delta;
         this.at += this.speed * delta;
      }
   }

   record Face(float depth, float[] quad, int tint) {
   }

   private final Joint turn = new Joint();
   private final Joint lookX = new Joint();
   private final Joint lookY = new Joint();
   private final Joint wave = new Joint();
   private final Joint lean = new Joint();
   private double time;
   /** Skin pixels left to walk; below nothing on the first frame. */
   private double left = -1.0;
   private double speed = PACE;
   private double phase;
   private double arrived = -1.0;
   private double at = 1.0;

   /** Where they are, from -1 (left) to 1 (right). */
   double side() {
      return this.at;
   }

   private void update(double delta, double lookX, double lookY) {
      this.time += delta;
      if (this.left > 0.0) {
         // Slows down over the last two steps; the legs go exactly as fast as the ground, so no foot slides.
         double wanted = PACE * Math.min(1.0, 0.16 + this.left / 26.0);
         this.speed += (wanted - this.speed) * (1.0 - Math.exp(-9.0 * delta));
         double moved = Math.min(this.left, this.speed * delta);
         this.left -= moved;
         this.phase += moved * Math.PI / (2.0 * LEG * Math.sin(Math.toRadians(STRIDE)));
      } else {
         this.speed *= Math.exp(-11.0 * delta);
         if (this.arrived < 0.0) {
            this.arrived = this.time;
         }
      }

      double since = this.arrived < 0.0 ? -1.0 : this.time - this.arrived;
      boolean walks = this.left > 9.0;
      boolean waves = since > 0.55 && since < 2.5;

      for (double rest = delta; rest > 0.0; rest -= 0.008) {
         double step = Math.min(rest, 0.008);
         this.turn.step(walks ? -74.0 : -9.0 + 9.0 * lookX, 34.0, 10.0, step);
         this.lookX.step(walks ? 0.0 : 34.0 * lookX, 60.0, 13.0, step);
         this.lookY.step(walks ? 3.0 : 20.0 * lookY, 60.0, 13.0, step);
         this.wave.step(waves ? 1.0 : 0.0, 70.0, 13.0, step);
         this.lean.step(this.speed / PACE * 5.0, 60.0, 8.0, step);
      }
   }

   static double smooth(double t) {
      return t * t * (3.0 - 2.0 * t);
   }

   /**
    * Call between Draw.begin and Draw.end.
    *
    * @param x where they stop, in pixels of the window
    * @param lookX what they look at once they are there, from -1 to 1 on either side of them
    */
   void draw(class_332 context, double delta, float width, float height, float x, double lookX, double lookY) {
      float unit = height * 0.0146F;
      if (this.left == -1.0) {
         this.left = (width - x) / unit + 9.0;
      }

      this.update(delta, lookX, lookY);
      class_8685 skin = Mc.ownSkin();
      class_1044 texture = FrTlean.mc.method_1531().method_4619(Mc.skinTexture(skin));
      float ground = height * 0.88F;
      float cx = x + (float)this.left * unit;
      this.at = cx / width * 2.0 - 1.0;
      double pace = Math.min(1.0, this.speed / PACE);
      double breath = Math.sin(this.time * 1.7);
      double[] thigh = new double[2];
      double[] knee = new double[2];
      double low = 0.0;

      for (int i = 0; i < 2; i++) {
         double turned = this.phase + i * Math.PI;
         thigh[i] = Math.sin(turned) * STRIDE * pace;
         // The knee gives while the foot is off the ground and comes forward.
         knee[i] = Math.max(0.0, Math.cos(turned)) * 46.0 * pace;
         double reach = 6.0 * Math.cos(Math.toRadians(thigh[i])) + 6.0 * Math.cos(Math.toRadians(thigh[i] - knee[i]));
         low = Math.max(low, reach);
      }

      // The lower foot is always the one that stands on the ground.
      Matrix4f root = new Matrix4f()
         .translate(cx, ground, 0.0F)
         .scale(unit)
         .rotateX(radians(-7.0))
         .rotateY(radians(this.turn.at))
         .translate(0.0F, (float)(-low - 6.0), 0.0F);
      float arm = Mc.slim(skin) ? 3.0F : 4.0F;
      Matrix4f body = new Matrix4f(root).translate(0.0F, 6.0F, 0.0F).rotateX(radians(-this.lean.at)).translate(0.0F, -6.0F + 0.10F * (float)breath, 0.0F);
      Matrix4f head = new Matrix4f(body).translate(0.0F, -6.0F, 0.0F).rotateY(radians(this.lookX.at)).rotateX(radians(-this.lookY.at + this.lean.at * 0.6));
      List<Face> faces = new ArrayList<>(60);
      box(faces, head, -4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, 0, 0, 32, 0, 0.5F);
      box(faces, body, -4.0F, -6.0F, -2.0F, 8.0F, 12.0F, 4.0F, 16, 16, 16, 32, 0.25F);

      for (int i = 0; i < 2; i++) {
         float side = i == 0 ? -1.0F : 1.0F;
         double up = i == 0 ? this.wave.at : 0.0;
         double out = 3.0 + 1.6 * breath + up * (146.0 + 17.0 * Math.sin(this.time * 10.5));
         double forward = -Math.sin(this.phase + i * Math.PI) * 30.0 * pace * (1.0 - up);
         Matrix4f part = new Matrix4f(body).translate(side * (4.0F + arm / 2.0F), -4.0F, 0.0F).rotateZ(radians(-side * out)).rotateX(radians(forward));
         box(faces, part, -arm / 2.0F, -2.0F, -2.0F, arm, 12.0F, 4.0F, i == 0 ? 40 : 32, i == 0 ? 16 : 48, i == 0 ? 40 : 48, i == 0 ? 32 : 48, 0.25F);
         Matrix4f upper = new Matrix4f(root).translate(side * 2.0F, 6.0F, 0.0F).rotateX(radians(thigh[i]));
         Hanger.leg(faces, upper, i, 0.0F);
         Hanger.leg(faces, new Matrix4f(upper).translate(0.0F, 6.0F, 0.0F).rotateX(radians(-knee[i])), i, 6.0F);
      }

      faces.sort((a, b) -> Float.compare(a.depth(), b.depth()));
      SHADOW.draw(context, cx - unit * 12.0F, ground - unit * 2.6F, unit * 24.0F, unit * 5.2F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0x8C000000);
      float[] corners = new float[faces.size() * 16];
      int[] tints = new int[faces.size()];

      for (int i = 0; i < tints.length; i++) {
         System.arraycopy(faces.get(i).quad(), 0, corners, i * 16, 16);
         tints[i] = faces.get(i).tint();
      }

      Draw.quads(context, Draw.pose(context).method_23760().method_23761(), texture, corners, tints);
   }

   static float radians(double degrees) {
      return (float)Math.toRadians(degrees);
   }

   /** The visible sides of one body part, and of the loose layer worn over it. */
   static void box(
      List<Face> faces, Matrix4f part, float x, float y, float z, float w, float h, float d, int u, int v, int overU, int overV, float loose
   ) {
      float depth = part.transformPosition(new Vector3f(x + w / 2.0F, y + h / 2.0F, z + d / 2.0F)).z;
      sides(faces, part, x, y, z, w, h, d, w, h, d, u, v, depth);
      sides(faces, part, x - loose, y - loose, z - loose, w + loose * 2.0F, h + loose * 2.0F, d + loose * 2.0F, w, h, d, overU, overV, depth + 0.01F);
   }

   static void sides(
      List<Face> faces, Matrix4f part, float x, float y, float z, float w, float h, float d, float tw, float th, float td, float u, float v, float depth
   ) {
      float x2 = x + w;
      float y2 = y + h;
      float z2 = z + d;
      // The front of the skin looks towards the viewer, which is +z here.
      side(faces, part, depth, 1.00F, x, y, z2, x2, y, z2, x2, y2, z2, x, y2, z2, u + td, v + td, tw, th);
      side(faces, part, depth, 0.62F, x2, y, z, x, y, z, x, y2, z, x2, y2, z, u + td * 2.0F + tw, v + td, tw, th);
      side(faces, part, depth, 0.80F, x, y, z, x, y, z2, x, y2, z2, x, y2, z, u, v + td, td, th);
      side(faces, part, depth, 0.72F, x2, y, z2, x2, y, z, x2, y2, z, x2, y2, z2, u + td + tw, v + td, td, th);
      side(faces, part, depth, 1.00F, x, y, z, x2, y, z, x2, y, z2, x, y, z2, u + td, v, tw, td);
      side(faces, part, depth, 0.52F, x, y2, z2, x2, y2, z2, x2, y2, z, x, y2, z, u + td + tw, v, tw, td);
   }

   private static void side(
      List<Face> faces, Matrix4f part, float depth, float light,
      float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
      float u, float v, float w, float h
   ) {
      Vector3f a = part.transformPosition(new Vector3f(ax, ay, az));
      Vector3f b = part.transformPosition(new Vector3f(bx, by, bz));
      Vector3f c = part.transformPosition(new Vector3f(cx, cy, cz));
      if ((b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x) <= 0.0F) {
         return;
      }

      Vector3f e = part.transformPosition(new Vector3f(dx, dy, dz));
      float left = u / 64.0F;
      float right = (u + w) / 64.0F;
      float top = v / 64.0F;
      float bottom = (v + h) / 64.0F;
      int grey = Math.round(255.0F * light);
      faces.add(
         new Face(
            depth, new float[]{e.x, e.y, left, bottom, c.x, c.y, right, bottom, b.x, b.y, right, top, a.x, a.y, left, top},
            0xFF000000 | grey << 16 | grey << 8 | grey
         )
      );
   }
}
