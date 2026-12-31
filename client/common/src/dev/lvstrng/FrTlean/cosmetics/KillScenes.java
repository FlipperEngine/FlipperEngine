package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4608;
import net.minecraft.class_4587.class_4665;
import net.minecraft.class_4597.class_4598;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What happens to somebody the player killed. */
final class KillScenes {
   private KillScenes() {
   }

   /** From the one who died towards the one who did it, flat. */
   private static class_243 towards(KillEffects.Snapshot s) {
      double x = s.killer().field_1352 - s.pos().field_1352;
      double z = s.killer().field_1350 - s.pos().field_1350;
      double far = Math.sqrt(x * x + z * z);
      return far < 1.0E-3 ? new class_243(0.0, 0.0, 1.0) : new class_243(x / far, 0.0, z / far);
   }

   /** The top of the block under this place, or the place itself when there is none near. */
   private static double ground(class_243 from) {
      for (int down = 0; down < 12; down++) {
         class_2338 at = class_2338.method_49637(from.field_1352, from.field_1351 + 0.1 - down, from.field_1350);
         class_265 shape = FrTlean.mc.field_1687.method_8320(at).method_26220(FrTlean.mc.field_1687, at);
         if (!shape.method_1110()) {
            double top = at.method_10264() + shape.method_1105(class_2350.class_2351.field_11052);
            if (top <= from.field_1351 + 0.3) {
               return top;
            }
         }
      }

      return from.field_1351;
   }

   private static double mix(double a, double b, double t) {
      return a + (b - a) * t;
   }

   private static class_243 mix(class_243 a, class_243 b, double t) {
      return new class_243(mix(a.field_1352, b.field_1352, t), mix(a.field_1351, b.field_1351, t), mix(a.field_1350, b.field_1350, t));
   }

   private static float smooth(float now, float from, float length) {
      return KillEffects.easeInOutSine(KillEffects.phase(now, from, length));
   }

   abstract static class Scene extends KillEffects.Effect {
      final List<KillEffects.Particle> small = new ArrayList<>();
      final class_243 towards;
      final double floor;
      private float before;
      private float clock;

      Scene(KillEffects.Snapshot s, long seed) {
         super(s, seed);
         this.towards = towards(s);
         this.floor = ground(s.pos());
      }

      @Override
      final void render(KillEffects engine, class_4598 buffers) {
         float step = this.time - this.before;
         this.before = this.time;
         int light = KillEffects.lightAt(this.s.pos());
         this.play(engine, buffers, this.time, step, light);
         KillEffects.particles(this.small, this.time, step, buffers, light);
      }

      abstract void play(KillEffects engine, class_4598 buffers, float t, float step, int light);

      /** How many things to throw in this frame when so many come in a second. */
      int due(float step, float perSecond) {
         this.clock += step * perSecond;
         int count = (int)this.clock;
         this.clock -= count;
         return count;
      }

      double any(double wide) {
         return (this.rnd.nextDouble() * 2.0 - 1.0) * wide;
      }

      void smoke(class_243 at, class_243 speed, float life, float size) {
         this.small.add(new KillEffects.Particle(KillEffects.Sort.SMOKE, at, speed, this.time, life, size, 1.2F, 0, 0.0));
      }

      void spark(class_243 at, class_243 speed, float life, float size, int color) {
         this.small.add(new KillEffects.Particle(KillEffects.Sort.SPARK, at, speed, this.time, life, size, 3.0F, color, 0.0));
      }

      void ring(class_4598 buffers, class_243 at, float since, float lasts, float wide, int color) {
         float t = KillEffects.phase(this.time, since, lasts);
         if (t > 0.0F && t < 1.0F) {
            class_4587 pose = KillEffects.at(at);
            float size = wide * (0.15F + 0.85F * KillEffects.easeOutCubic(t));
            pose.method_22905(size, 1.0F, size);
            KillEffects.mesh(pose, buffers, KillModels.ring(color), KillEffects.FULL_BRIGHT, (1.0F - t) * 0.9F);
         }
      }
   }

   /** The shuttle glides in from the side, stops over him, takes him with both hands, pulls him up to its chest twice and leaves with him. */
   static final class Shuttle extends Scene {
      private static final float COMES = 1.25F;
      private static final float GRABS = 1.80F;
      private static final float LIFTS = 2.45F;
      private static final float LEAVES = 3.55F;
      /** How high it stands over his feet, in sixteenths. */
      private static final double OVER = 41.0;
      private final class_243 base;
      private final class_243 ahead;
      private final float yaw;
      private boolean stopped;
      private boolean lit;

      Shuttle(KillEffects.Snapshot s, long seed) {
         super(s, seed);
         KillModels.shuttle();
         KillModels.upperArm();
         KillModels.foreArm();
         double way = this.rnd.nextBoolean() ? 1.0 : -1.0;
         // Across the view, so all of it is seen
         this.ahead = new class_243(this.towards.field_1350 * way, 0.0, -this.towards.field_1352 * way);
         this.yaw = (float)Math.atan2(-this.ahead.field_1352, -this.ahead.field_1350);
         this.base = s.pos().method_1019(this.ahead.method_1021(KillModels.SHOULDER[2] / 16.0)).method_1031(0.0, OVER / 16.0, 0.0);
      }

      @Override
      float duration() {
         return 5.4F;
      }

      @Override
      void play(KillEffects engine, class_4598 buffers, float t, float step, int light) {
         float left = (float)Math.pow(1.0F - KillEffects.phase(t, 0.0F, COMES), 2.2);
         float up = Math.max(0.0F, t - LEAVES);
         double fast = up * up * up * 5.0 + up * up * 1.6;
         float grab = smooth(t, COMES - 0.15F, GRABS - COMES + 0.15F);
         float lift = smooth(t, GRABS + 0.05F, LIFTS - GRABS - 0.05F);
         float calm = 1.0F - KillEffects.phase(t, COMES - 0.2F, 0.2F) * (1.0F - KillEffects.phase(t, GRABS + 0.1F, 0.4F));
         float shake = KillEffects.phase(t, LEAVES - 0.4F, 0.3F) * (1.0F - KillEffects.phase(up, 0.0F, 0.6F)) * 0.02F;
         float burn = Math.max(left, KillEffects.phase(t, LEAVES - 0.4F, 0.3F));
         class_243 at = this.base
            .method_1019(this.ahead.method_1021(-left * 17.0 + fast * 0.85 - 0.35 * Math.exp(-Math.pow((t - LEAVES) / 0.22, 2.0))))
            .method_1031(this.any(shake), left * 6.5 + fast * 0.75 + Math.sin(t * 2.4) * 0.05 * calm * (1.0F - left) + this.any(shake), this.any(shake));
         // Nose down on the way in, up while it brakes, and up again when it leaves
         float brake = (float)Math.exp(-Math.pow((t - COMES * 0.72F) / 0.26F, 2.0));
         float pitch = -0.30F * left + 0.34F * brake + 0.62F * smooth(t, LEAVES - 0.25F, 0.8F);
         float bank = 0.55F * left * (1.0F - left) * 2.0F + 0.10F * (float)Math.sin(t * 1.7F) * calm * (1.0F - left);
         class_4587 pose = KillEffects.at(at);
         pose.method_22907(new Quaternionf().rotationY(this.yaw).rotateX(pitch).rotateZ(bank));
         KillEffects.mesh(pose, buffers, KillModels.shuttle(), light, 1.0F);
         this.flames(buffers, pose, 0.22F + 0.78F * burn, t);

         // Two pulls up to the chest
         float reps = t > LIFTS && t < LEAVES ? (float)Math.pow(Math.sin(Math.PI * (t - LIFTS) / (LEAVES - LIFTS) * 2.0), 2.0) : 0.0F;
         double middleY = mix(15.0 - OVER, -17.0 + reps * 4.0, lift);
         double middleZ = KillModels.SHOULDER[2] + 1.0 * lift;
         float flex = 1.0F + 0.16F * Math.max(reps, lift * (1.0F - lift) * 3.0F);

         for (int side = -1; side <= 1; side += 2) {
            Vector3f shoulder = new Vector3f((float)(side * KillModels.SHOULDER[0]), (float)KillModels.SHOULDER[1], (float)KillModels.SHOULDER[2]);
            Vector3f rests = new Vector3f(side * 11.5F, -20.0F, -2.0F - 5.0F * (1.0F - left));
            // First at his ribs, then around his chest
            Vector3f holds = new Vector3f((float)(side * mix(6.0, 5.6, lift)), (float)(middleY + mix(4.5, -0.6, lift)), (float)(middleZ - 3.0 * lift));
            this.arm(buffers, pose, shoulder, rests.lerp(holds, grab), side, flex, light);
         }

         class_4587 his;
         if (t < GRABS) {
            his = KillEffects.at(this.s.pos());
            his.method_22907(new Quaternionf().rotationY((float)Math.toRadians(180.0F - this.s.bodyYaw())));
         } else {
            his = pose;
            his.method_22903();
            his.method_22904(0.0, middleY / 16.0, middleZ / 16.0);
            his.method_22907(new Quaternionf().rotationX(-lift * (float)Math.PI / 2.0F));
            float own = (float)Math.toRadians(180.0F - this.s.bodyYaw()) - this.yaw;
            own -= (float)(Math.PI * 2.0) * Math.round(own / (float)(Math.PI * 2.0));
            his.method_22907(new Quaternionf().rotationY(own * (1.0F - lift)));
            his.method_22904(0.0, -15.0 / 16.0, 0.0);
         }

         engine.body(his, buffers, this.s, light, Math.max(grab * 0.5F, lift * 0.8F));
         this.dust(t, step, at, burn);
         this.ring(buffers, new class_243(this.s.pos().field_1352, this.floor + 0.04, this.s.pos().field_1350), COMES - 0.35F, 0.7F, 3.6F, 0xBFD4FF);
         this.ring(buffers, new class_243(this.s.pos().field_1352, this.floor + 0.04, this.s.pos().field_1350), LEAVES - 0.1F, 0.7F, 4.4F, 0xFF9A50);
      }

      private void flames(class_4598 buffers, class_4587 pose, float burn, float t) {
         for (double[] engine : KillModels.ENGINES) {
            pose.method_22903();
            pose.method_22904(engine[0] / 16.0, engine[1] / 16.0, 25.6 / 16.0);
            pose.method_22907(new Quaternionf().rotationX((float)-Math.PI / 2.0F));
            float flicker = 0.88F + 0.12F * (float)Math.sin(t * 71.0F + engine[0] * 3.0);
            pose.method_22905(0.70F + 0.25F * burn, burn * flicker * 1.8F, 0.70F + 0.25F * burn);
            KillEffects.mesh(pose, buffers, KillModels.flame(), KillEffects.FULL_BRIGHT, burn);
            pose.method_22909();
         }
      }

      private void dust(float t, float step, class_243 at, float burn) {
         if (!this.stopped && t > COMES - 0.35F) {
            this.stopped = true;
            this.blast(16, 3.2);
         }

         if (!this.lit && t > LEAVES - 0.2F) {
            this.lit = true;
            this.blast(20, 4.0);
         }

         if (burn > 0.3F) {
            class_243 tail = at.method_1019(this.ahead.method_1021(-2.1));

            for (int i = this.due(step, 24.0F); i > 0; i--) {
               this.smoke(
                  tail.method_1031(this.any(0.2), this.any(0.2), this.any(0.2)), this.ahead.method_1021(-2.0).method_1031(this.any(0.4), this.any(0.4), this.any(0.4)), 0.8F,
                  0.17F + this.rnd.nextFloat() * 0.12F
               );
            }
         }
      }

      private void blast(int count, double fast) {
         for (int i = 0; i < count; i++) {
            double a = Math.PI * 2.0 * (i + this.rnd.nextDouble() * 0.6) / count;
            double speed = fast * (0.6 + this.rnd.nextDouble() * 0.5);
            this.smoke(
               new class_243(this.s.pos().field_1352, this.floor + 0.15, this.s.pos().field_1350), new class_243(Math.cos(a) * speed, 0.3 + this.rnd.nextDouble() * 0.5, Math.sin(a) * speed),
               0.8F + this.rnd.nextFloat() * 0.4F, 0.18F + this.rnd.nextFloat() * 0.12F
            );
         }
      }

      /** From the shoulder to the hand, with the elbow to the outside. */
      private void arm(class_4598 buffers, class_4587 pose, Vector3f shoulder, Vector3f hand, int side, float flex, int light) {
         float upper = (float)KillModels.UPPER;
         float fore = (float)KillModels.FORE - 0.5F;
         Vector3f along = new Vector3f(hand).sub(shoulder);
         float far = Math.max(2.0F, Math.min(upper + fore - 0.05F, along.length()));
         along.normalize();
         float cos = Math.max(-1.0F, Math.min(1.0F, (upper * upper + far * far - fore * fore) / (2.0F * upper * far)));
         Vector3f out = new Vector3f(side, -0.55F, 0.35F);
         out.sub(new Vector3f(along).mul(out.dot(along))).normalize();
         Vector3f elbow = new Vector3f(shoulder).add(new Vector3f(along).mul(cos * upper)).add(new Vector3f(out).mul((float)Math.sqrt(1.0F - cos * cos) * upper));
         Vector3f end = new Vector3f(shoulder).add(new Vector3f(along).mul(far));
         this.limb(buffers, pose, KillModels.upperArm(), shoulder, elbow, out, flex, light);
         this.limb(buffers, pose, KillModels.foreArm(), elbow, end, out, 1.0F, light);
      }

      /** A half of an arm hangs down from its joint with its front to -z; here it points to the next joint, its front away from the elbow. */
      private void limb(class_4598 buffers, class_4587 pose, Mesh mesh, Vector3f from, Vector3f to, Vector3f back, float thick, int light) {
         Vector3f up = new Vector3f(from).sub(to).normalize();
         Vector3f behind = new Vector3f(back).sub(new Vector3f(up).mul(back.dot(up))).normalize();
         Vector3f right = new Vector3f(up).cross(behind);
         pose.method_22903();
         pose.method_34425(new Matrix4f(
            right.x, right.y, right.z, 0.0F, up.x, up.y, up.z, 0.0F, behind.x, behind.y, behind.z, 0.0F, from.x / 16.0F, from.y / 16.0F, from.z / 16.0F, 1.0F
         ));
         class_4665 entry = pose.method_23760();
         entry.method_23762().mul(new Matrix3f(right, up, behind));
         pose.method_22905(thick, 1.0F, thick);
         KillEffects.mesh(pose, buffers, mesh, light, 1.0F);
         pose.method_22909();
      }
   }

   /** Gold climbs up his body, then the statue tips over like the heavy thing it is, bounces, slides and crumbles away. */
   static final class Statue extends Scene {
      private static final float FROZEN = 0.65F;
      private static final int GOLD = 0xFFC84A;
      private static final double PULL = 20.0;
      private final List<Cell> cells = new ArrayList<>();
      private double y;
      private double fall;
      private double tilt = 0.02;
      private double turning = 0.30;
      private double slide;
      private double sliding;
      private double spin;
      private double spinning;
      private float hitAt = -1.0F;
      private float restsAt = -1.0F;

      /** One pixel of the skin, or of what is worn over it: its corners, its side, whether the corners run the other way round, and a number of its own. */
      private record Cell(Vector3f[] at, float[] uv, Vector3f side, boolean turned, float own, boolean worn) {
      }

      Statue(KillEffects.Snapshot s, long seed) {
         super(s, seed);
         this.y = s.pos().field_1351;
         Vfx.Box[] boxes = Vfx.boxes(s.slim());
         KillEffects.Piece[] pieces = KillEffects.Piece.values();

         for (int i = 0; i < 6; i++) {
            float[] at = KillEffects.pivot(pieces[i], s.slim());
            this.box(boxes[i], at, Stage.SKIN[i][0], Stage.SKIN[i][1], 0.0F, false);
            this.box(boxes[i], at, Stage.SKIN[i][2], Stage.SKIN[i][3], i == 0 ? 0.5F : 0.25F, true);
         }
      }

      private void box(Vfx.Box box, float[] pivot, int u, int v, float loose, boolean worn) {
         float w = box.w();
         float h = box.h();
         float d = box.d();
         Vector3f low = new Vector3f(pivot[0] + box.x() - loose, pivot[1] + box.y() - loose, pivot[2] + box.z() - loose);
         Vector3f size = new Vector3f(w + 2.0F * loose, h + 2.0F * loose, d + 2.0F * loose);
         // The corner a side starts at, where its picture runs to the right, and where it runs down
         this.side(low, size, 0, 0, 0, 1, 0, 0, 0, 1, 0, u + d, v + d, w, h, 0, 0, -1, worn);
         this.side(low, size, 1, 0, 1, -1, 0, 0, 0, 1, 0, u + d + w + d, v + d, w, h, 0, 0, 1, worn);
         this.side(low, size, 0, 0, 1, 0, 0, -1, 0, 1, 0, u, v + d, d, h, -1, 0, 0, worn);
         this.side(low, size, 1, 0, 0, 0, 0, 1, 0, 1, 0, u + d + w, v + d, d, h, 1, 0, 0, worn);
         this.side(low, size, 0, 0, 1, 1, 0, 0, 0, 0, -1, u + d, v, w, d, 0, -1, 0, worn);
         this.side(low, size, 0, 1, 1, 1, 0, 0, 0, 0, -1, u + d + w, v, w, d, 0, 1, 0, worn);
      }

      private void side(
         Vector3f low, Vector3f size, int sx, int sy, int sz, int rx, int ry, int rz, int dx, int dy, int dz, float u, float v, float wide, float high, int nx, int ny, int nz, boolean worn
      ) {
         Vector3f start = new Vector3f(low).add(size.x * sx, size.y * sy, size.z * sz);
         Vector3f right = new Vector3f(size.x * rx, size.y * ry, size.z * rz);
         Vector3f down = new Vector3f(size.x * dx, size.y * dy, size.z * dz);
         // The game leaves away light that is seen from behind
         boolean turned = new Vector3f(right).cross(down).dot(nx, ny, nz) > 0.0F;

         for (int i = 0; i < wide; i++) {
            for (int j = 0; j < high; j++) {
               Vector3f[] at = new Vector3f[4];

               for (int k = 0; k < 4; k++) {
                  float a = (i + (k == 0 || k == 3 ? 0 : 1)) / wide;
                  float b = (j + (k < 2 ? 1 : 0)) / high;
                  at[k] = new Vector3f(start).add(new Vector3f(right).mul(a)).add(new Vector3f(down).mul(b));
               }

               this.cells.add(new Cell(
                  at, new float[]{(u + i) / 64.0F, (v + j + 1) / 64.0F, (u + i + 1) / 64.0F, (v + j) / 64.0F}, new Vector3f(nx, ny, nz), turned, this.rnd.nextFloat(), worn
               ));
            }
         }
      }

      @Override
      float duration() {
         return 5.0F;
      }

      /** Where a corner of the model is, seen from the place the feet stand on. */
      private Matrix4f place(boolean turned) {
         class_243 away = this.towards.method_1021(-1.0);
         Matrix4f m = new Matrix4f();
         m.translate((float)(away.field_1352 * this.slide), 0.0F, (float)(away.field_1350 * this.slide));
         if (turned) {
            m.rotateY((float)this.spin);
            m.rotate((float)this.tilt, new Vector3f((float)away.field_1350, 0.0F, (float)-away.field_1352).normalize());
         }

         return m.rotateY((float)Math.toRadians(180.0F - this.s.bodyYaw())).scale(-0.9375F / 16.0F, -0.9375F / 16.0F, 0.9375F / 16.0F).translate(0.0F, -24.0F, 0.0F);
      }

      private void move(float step) {
         // Small steps, so a slow computer sees the same fall
         for (float left = step; left > 0.0F; left -= 0.004F) {
            double dt = Math.min(left, 0.004F);
            if (this.y > this.floor) {
               this.fall += PULL * dt;
               this.y = Math.max(this.floor, this.y - this.fall * dt);
               continue;
            }

            if (this.restsAt < 0.0F) {
               this.turning += 1.5 * PULL / 1.87 * Math.sin(this.tilt) * dt;
               this.tilt += this.turning * dt;
               if (this.tilt >= Math.PI / 2.0) {
                  this.tilt = Math.PI / 2.0;
                  this.hit(this.turning);
                  this.turning *= -0.30;
                  if (this.turning > -0.45) {
                     this.restsAt = this.time;
                  }
               }
            }

            this.slide += this.sliding * dt;
            this.spin += this.spinning * dt;
            double rub = Math.exp(-4.2 * dt);
            this.sliding *= rub;
            this.spinning *= rub;
         }
      }

      private void hit(double hard) {
         boolean first = this.hitAt < 0.0F;
         if (first) {
            this.hitAt = this.time;
            this.sliding = 1.9;
            this.spinning = this.rnd.nextBoolean() ? 1.5 : -1.5;
         }

         int many = first ? 22 : 7;

         for (int i = 0; i < many; i++) {
            double along = 0.2 + this.rnd.nextDouble() * 1.6;
            class_243 at = this.s.pos().method_1019(this.towards.method_1021(-along - this.slide)).method_1031(this.any(0.3), 0.0, this.any(0.3));
            at = new class_243(at.field_1352, this.floor + 0.08, at.field_1350);
            this.spark(at, new class_243(this.any(2.4), 1.0 + this.rnd.nextDouble() * hard * 0.35, this.any(2.4)), 0.35F + this.rnd.nextFloat() * 0.3F, 0.10F, GOLD);
            this.smoke(at, new class_243(this.any(2.0), 0.4, this.any(2.0)), 0.6F + this.rnd.nextFloat() * 0.3F, 0.13F + this.rnd.nextFloat() * 0.08F);
            if (first && i % 2 == 0) {
               this.crumb(at, new class_243(this.any(2.2), 2.2 + this.rnd.nextDouble() * 2.0, this.any(2.2)));
            }
         }
      }

      private void crumb(class_243 at, class_243 speed) {
         float size = 0.022F + this.rnd.nextFloat() * 0.02F;
         this.small.add(new KillEffects.Particle(KillEffects.Sort.CRUMB, at, speed, this.time, 0.9F + this.rnd.nextFloat() * 0.5F, size, 7.0F, 0, this.floor + size));
      }

      @Override
      void play(KillEffects engine, class_4598 buffers, float t, float step, int light) {
         if (t > FROZEN) {
            this.move(step);
         }

         Matrix4f place = this.place(true);
         // The lowest corner stands on the ground, however far he has tipped
         float lowest = Float.MAX_VALUE;

         for (Cell cell : this.cells) {
            if (!cell.worn()) {
               for (Vector3f corner : cell.at()) {
                  lowest = Math.min(lowest, place.transformPosition(new Vector3f(corner)).y);
               }
            }
         }

         Matrix4f world = new Matrix4f().translate(0.0F, -lowest, 0.0F).mul(place);
         class_243 origin = new class_243(this.s.pos().field_1352, this.y, this.s.pos().field_1350);
         class_4587 pose = KillEffects.at(origin);
         Matrix4f view = pose.method_23760().method_23761();
         class_4588 skin = Draw.buffer(buffers, Draw.meshLayer(this.s.skin()));
         Canvas.Pen shine = KillEffects.halo();
         float climbs = KillEffects.phase(t, 0.0F, FROZEN - 0.1F) * 36.0F;
         float gone = this.restsAt < 0.0F ? 0.0F : KillEffects.phase(t, this.restsAt + 0.55F, 0.95F);
         // A stroke of light runs over him now and then, along the ground while he falls
         float stroke = (float)((t * 1.25) % 2.0) * 2.4F - 1.2F;
         Vector3f normal = new Vector3f();
         Vector3f[] seen = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
         int thrown = 0;

         for (Cell cell : this.cells) {
            float height = 24.0F - (cell.at()[0].y + cell.at()[2].y) * 0.5F;
            // From the feet up when he goes
            float when = 0.12F + cell.own() * 0.50F + height / 32.0F * 0.36F;
            if (gone > when) {
               continue;
            }

            float gold = KillEffects.clamp01((climbs - height - cell.own() * 3.0F) / 2.0F);
            float edge = Math.max(0.0F, 1.0F - Math.abs(climbs - height - 1.5F) / 3.0F) * (climbs < 35.9F ? 1.0F : 0.0F);
            world.transformDirection(cell.side(), normal).normalize();
            Vector3f middle = world.transformPosition(new Vector3f(cell.at()[0]).add(cell.at()[2]).mul(0.5F));

            for (int k = 0; k < 4; k++) {
               world.transformPosition(cell.at()[k], seen[k]);
            }

            // What a smooth metal shows: bright above, a dark line at the horizon, warm from below. Every pixel is hammered a little differently.
            float bent = normal.y + (cell.own() - 0.5F) * 0.34F + middle.y * 0.12F;
            float sky = KillEffects.clamp01(bent * 0.7F + 0.45F);
            float dark = (float)Math.exp(-Math.pow((bent + 0.12F) / 0.20F, 2.0)) * 0.35F;
            float metal = 0.30F + 0.70F * sky - dark;
            float over = (middle.x * (float)this.towards.field_1350 - middle.z * (float)this.towards.field_1352) * 0.8F + middle.y * 0.55F - 0.4F - stroke;
            float glint = (float)Math.exp(-over * over / 0.012F) * 0.85F + (cell.own() > 0.985F ? 0.5F * KillEffects.clamp01((float)Math.sin(t * 5.0F + cell.own() * 900.0F)) : 0.0F);
            int base = Mesh.blend(0xFFFFFFFF, Mesh.blend(0xFF7A4A0C, 0xFFFFD070, metal), gold);
            float[] uv = cell.uv();

            for (int k = 0; k < 4; k++) {
               Vector3f p = view.transformPosition(new Vector3f(seen[k]));
               skin.method_23919(p.x, p.y, p.z, base, k == 0 || k == 3 ? uv[0] : uv[2], k < 2 ? uv[1] : uv[3], class_4608.field_21444, light, normal.x, normal.y, normal.z);
            }

            if (cell.worn()) {
               continue;
            }

            float bright = 0.45F + 0.55F * Math.max(light & 0xFFFF, light >>> 16) / 240.0F;
            float red = gold * (0.34F + 0.44F * metal + glint) * bright + edge * 0.9F;
            float green = gold * (0.19F + 0.31F * metal + glint * 0.9F) * bright + edge * 0.7F;
            float blue = gold * (0.01F + 0.08F * metal + glint * 0.6F) * bright + edge * 0.25F;
            if (red > 0.01F) {
               int argb = 0xFF000000 | Math.round(255.0F * Math.min(1.0F, red)) << 16 | Math.round(255.0F * Math.min(1.0F, green)) << 8 | Math.round(255.0F * Math.min(1.0F, blue));
               // Just over what is worn, so a jacket and hair turn to gold as well
               float out = height > 24.0F ? 0.034F : 0.019F;

               for (int k = 0; k < 4; k++) {
                  Vector3f p = view.transformPosition(new Vector3f(seen[cell.turned() ? 3 - k : k]).add(normal.x * out, normal.y * out, normal.z * out));
                  shine.add(p.x, p.y, p.z, 0.5F, 0.5F, argb);
               }
            }

            if (gone > 0.0F && gone > when - 0.03F && thrown < 3 && cell.own() > 0.5F) {
               thrown++;
               class_243 at = origin.method_1031(middle.x, middle.y, middle.z);
               if (thrown == 1) {
                  this.crumb(at, new class_243(this.any(0.7), 0.6 + this.rnd.nextDouble(), this.any(0.7)));
               } else {
                  this.spark(at, new class_243(this.any(0.3), 0.7 + this.rnd.nextDouble() * 0.9, this.any(0.3)), 0.6F + this.rnd.nextFloat() * 0.5F, 0.06F, GOLD);
               }
            }
         }

         this.ring(buffers, new class_243(this.s.pos().field_1352, this.floor + 0.04, this.s.pos().field_1350), 0.0F, 0.6F, 1.6F, GOLD);
         if (this.hitAt >= 0.0F) {
            class_243 lies = this.s.pos().method_1019(this.towards.method_1021(-1.1));
            this.ring(buffers, new class_243(lies.field_1352, this.floor + 0.04, lies.field_1350), this.hitAt, 0.5F, 2.2F, GOLD);
         }
      }
   }

   /** The Doll floats down and stays in the air behind him, over his head, where she can be seen. The two chrome eyes around her go to his left and right, take hold of him, and all of them leave upwards. */
   static final class Eyes extends Scene {
      private static final float LANDS = 1.0F;
      private static final float THERE = 1.9F;
      private static final float LIFTS = 2.3F;
      private static final float LEAVES = 3.9F;
      private static final int LIGHT = 0xDDE8FF;
      /** How far her feet stay over the ground. */
      private static final double FLOATS = 2.10;
      private final DollPose.In in = new DollPose.In();
      private final class_243 stands;
      private DollPose doll;
      private boolean held;
      private boolean closed;

      Eyes(KillEffects.Snapshot s, long seed) {
         super(s, seed);
         Doll.load();
         ChromeEye.load();
         class_243 behind = s.pos().method_1019(this.towards.method_1021(-0.85));
         this.stands = new class_243(behind.field_1352, s.pos().field_1351 + FLOATS, behind.field_1350);
      }

      @Override
      float duration() {
         return 5.5F;
      }

      @Override
      void play(KillEffects engine, class_4598 buffers, float t, float step, int light) {
         class_243 side = new class_243(this.towards.field_1350, 0.0, -this.towards.field_1352);
         float leave = KillEffects.phase(t, LEAVES, 1.5F);
         double away = leave * leave * leave * 15.0;
         float close = 1.0F - KillEffects.easeInCubic(KillEffects.phase(t, 4.9F, 0.55F));
         this.her(buffers, t, away, close, light);

         float lift = smooth(t, LIFTS, 1.2F);
         double hang = lift * 1.05 + Math.sin(t * 2.2) * 0.05 * lift + away;
         class_243 him = this.s.pos().method_1031(0.0, hang, 0.0);
         class_4587 his = KillEffects.at(him);
         his.method_22904(0.0, 0.95, 0.0);
         his.method_22907(new Quaternionf().rotationY((float)Math.toRadians(180.0F - this.s.bodyYaw()) + (float)Math.pow(KillEffects.phase(t, LIFTS + 0.4F, 3.0F), 2.0) * 9.0F));
         his.method_22907(new Quaternionf().rotationX(-0.28F * lift));
         float size = 0.25F + 0.75F * close;
         his.method_22905(size, size, size);
         his.method_22904(0.0, -0.95, 0.0);
         engine.body(his, buffers, this.s, light, Math.max(lift, smooth(t, THERE, 0.3F) * 0.5F));

         float go = smooth(t, 1.2F, THERE - 1.2F);
         float open = smooth(t, 0.35F, 0.45F) * (1.0F - 0.95F * (float)Math.exp(-Math.pow((t - 2.05F) / 0.07F, 2.0))) * (1.0F - smooth(t, 4.75F, 0.3F));
         float hold = smooth(t, THERE + 0.2F, 0.25F) * close;

         for (int which = -1; which <= 1; which += 2) {
            double turn = t * 2.6 + (which < 0 ? Math.PI : 0.0);
            class_243 her = this.stands.method_1031(Math.cos(turn) * 1.05, 0.75 + Math.sin(t * 2.0 + which) * 0.10 + 4.2 * Math.pow(1.0F - KillEffects.phase(t, 0.0F, LANDS), 2.0), Math.sin(turn) * 1.05);
            class_243 his2 = him.method_1019(side.method_1021(which * (1.25 - 0.12 * lift))).method_1019(this.towards.method_1021(0.10)).method_1031(0.0, 1.05 + Math.sin(t * 3.0 + which) * 0.04, 0.0);
            // Around him in a bow, not through him
            class_243 at = mix(her, his2, go).method_1019(side.method_1021(which * Math.sin(go * Math.PI) * 0.55)).method_1031(0.0, Math.sin(go * Math.PI) * 0.35, 0.0);
            class_243 out = new class_243(Math.cos(turn), 0.0, Math.sin(turn));
            class_243 looks = mix(mix(out, this.towards, 0.6), mix(side.method_1021(-which), this.towards, 0.62), go).method_1029();
            class_4587 pose = KillEffects.at(at);
            pose.method_22907(new Quaternionf().rotationY((float)Math.atan2(-looks.field_1352, -looks.field_1350)));
            float wide = (0.95F + 0.35F * go) * smooth(t, 0.0F, 0.35F) * Math.max(0.02F, close);
            pose.method_22905(wide, wide, wide);
            ChromeEye.draw(pose, buffers, open);
            if (hold > 0.02F) {
               class_243 from = at.method_1019(looks.method_1021(0.16));

               for (double grip : new double[]{0.55, 1.0, 1.4}) {
                  this.ray(buffers, from, him.method_1031(0.0, grip, 0.0).method_1019(side.method_1021(which * 0.22)), 0.045F, hold * (0.75F + 0.25F * (float)Math.sin(t * 23.0F + grip * 9.0)));
               }
            }

            if (t < 4.9F) {
               for (int i = this.due(step, 16.0F); i > 0; i--) {
                  this.spark(at.method_1031(this.any(0.35), this.any(0.25), this.any(0.35)), new class_243(this.any(0.2), -0.3, this.any(0.2)), 0.5F, 0.05F, LIGHT);
               }
            }
         }

         if (!this.held && t > THERE + 0.2F) {
            this.held = true;
            this.puff(new class_243(this.s.pos().field_1352, this.floor, this.s.pos().field_1350), 10, 1.8);
         }

         if (!this.closed && t > 5.3F) {
            this.closed = true;

            for (int i = 0; i < 18; i++) {
               this.spark(him.method_1031(0.0, 1.0, 0.0), new class_243(this.any(3.0), this.any(3.0), this.any(3.0)), 0.2F, 0.16F, LIGHT);
            }
         }

         this.ring(buffers, new class_243(this.s.pos().field_1352, this.floor + 0.04, this.s.pos().field_1350), THERE + 0.2F, 0.7F, 2.4F, LIGHT);
         this.ring(buffers, new class_243(this.s.pos().field_1352, this.floor + 0.04, this.s.pos().field_1350), LEAVES, 0.7F, 3.2F, LIGHT);
      }

      private void puff(class_243 at, int count, double fast) {
         for (int i = 0; i < count; i++) {
            double a = Math.PI * 2.0 * i / count;
            this.smoke(at.method_1031(0.0, 0.1, 0.0), new class_243(Math.cos(a) * fast, 0.3, Math.sin(a) * fast), 0.7F, 0.14F + this.rnd.nextFloat() * 0.06F);
         }
      }

      private void her(class_4598 buffers, float t, double away, float close, int light) {
         if (this.doll == null) {
            this.doll = Doll.another();
            if (this.doll == null) {
               return;
            }
         }

         float down = KillEffects.phase(t, 0.0F, LANDS);
         float rise = smooth(t, LIFTS, 1.2F);
         double high = 4.2 * Math.pow(1.0F - down, 2.0) + rise * 1.10 + Math.sin(t * 2.2 + 0.6) * 0.05 + away;
         float yaw = (float)Math.atan2(-this.towards.field_1352, -this.towards.field_1350);
         DollPose.In in = this.in;
         in.seconds = System.nanoTime() / 1.0E9;
         in.ground = false;
         in.up = t < LANDS ? -4.5F * (1.0F - down) - 0.3F : t < LIFTS ? 0.0F : t < LEAVES ? 0.5F : 1.4F + (float)away * 0.8F;
         in.bodyYaw = -yaw;
         // Down at him, and up when they leave
         in.headPitch = 0.38F - 0.60F * smooth(t, LEAVES - 0.3F, 0.5F);
         in.headYaw = 0.10F * (float)Math.sin(t * 1.7F);
         class_4587 pose = KillEffects.at(this.stands.method_1031(0.0, high, 0.0));
         pose.method_22907(new Quaternionf().rotationY(yaw));
         float size = smooth(t, 0.0F, 0.25F) * Math.max(0.02F, close);
         pose.method_22905(size, size, size);
         Doll.stand(pose, buffers, light, this.doll, in);
      }

      private void ray(class_4598 buffers, class_243 from, class_243 to, float thick, float bright) {
         class_243 way = to.method_1020(from);
         float far = (float)way.method_1033();
         class_4587 pose = KillEffects.at(from);
         pose.method_22907(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), new Vector3f((float)way.field_1352, (float)way.field_1351, (float)way.field_1350).normalize()));
         pose.method_22905(thick * 16.0F, far, thick * 16.0F);
         KillEffects.mesh(pose, buffers, KillModels.ray(), KillEffects.FULL_BRIGHT, bright);
      }
   }
}
