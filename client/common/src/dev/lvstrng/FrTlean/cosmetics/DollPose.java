package dev.lvstrng.FrTlean.cosmetics;

/**
 * How the doll stands and moves: small steps in one line, hands behind her back when she has nothing to do, a curtsy when sneaking, hair, skirt and ribbons
 * that swing after her. Only numbers in and matrices out. Lengths are sixteenths of a block; y goes down and her front is -z, as in the game's own models.
 */
public final class DollPose {
   static final int BONES = 43;
   private static final int HIPS = 0;
   private static final int CHEST = 1;
   private static final int HEAD = 2;
   private static final int LEFT_ARM = 3;
   private static final int RIGHT_ARM = 6;
   private static final int LEFT_LEG = 9;
   private static final int RIGHT_LEG = 12;
   private static final int SKIRT = 15;
   private static final int BACK = 23;
   private static final int FRONT = 35;
   private static final int TIE = 39;

   /** The head itself and all that hangs from it. */
   static boolean onHead(int bone) {
      return bone == HEAD || bone >= BACK;
   }
   private static final float GROUND = 24.0F;
   private static final float STEP = 1.3F;

   /** What the player is doing right now. Angles are in radians, speeds in blocks a second seen from the body. */
   public static final class In {
      public double seconds;
      public float limb;
      public float pace;
      public float headYaw;
      public float headPitch;
      public float bodyYaw;
      public float forward;
      public float side;
      public float up;
      public boolean ground;
      public boolean sprint;
      public boolean sneak;
      public boolean sit;
      public boolean flat;
      /** How strongly the legs kick while swimming. */
      public float kick;
      public boolean rightItem;
      public boolean leftItem;
      public float rightHeld;
      public float leftHeld;
      public final float[] rightArm = new float[3];
      public final float[] leftArm = new float[3];
      public float swing;
      public boolean swingRight;
   }

   /** Something that follows with a delay and swings a little past where it should stop. */
   private static final class Spring {
      float at;
      float speed;

      void to(float goal, float quick, float damp, float dt) {
         this.speed += ((goal - this.at) * quick * quick - 2.0F * damp * quick * this.speed) * dt;
         this.at += this.speed * dt;
      }
   }

   private final float[] pivots;
   private final int[] parents;
   private final float[] world = new float[BONES * 12];
   private final float[] turn = new float[12];
   private final float[] spare = new float[12];
   private final Spring[] swings = new Spring[40];
   private final Spring[] flares = new Spring[8];
   private double last = Double.NaN;
   private float lastYaw;
   private float spin;
   private float walks;
   private float runs;
   private float flies;
   private float sinks;
   private float sits;
   private float lies;
   private float kicks;
   private float rightBusy;
   private float leftBusy;
   private float rightHeld;
   private float leftHeld;
   private float forward;
   private float side;
   private float up;

   public DollPose(float[] pivots, int[] parents) {
      this.pivots = pivots;
      this.parents = parents;

      for (int i = 0; i < this.swings.length; i++) {
         this.swings[i] = new Spring();
      }

      for (int i = 0; i < this.flares.length; i++) {
         this.flares[i] = new Spring();
      }
   }

   private static float sin(double value) {
      return (float)Math.sin(value);
   }

   private static float cos(double value) {
      return (float)Math.cos(value);
   }

   private static float clamp(float value, float low, float high) {
      return value < low ? low : Math.min(value, high);
   }

   private static float mix(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static float ease(float now, float goal, float quick, float dt) {
      return now + (goal - now) * (1.0F - (float)Math.exp(-quick * dt));
   }

   /** Turns as the game does: around z, then y, then x. */
   private static void rotation(float[] m, float x, float y, float z) {
      float cx = cos(x);
      float sx = sin(x);
      float cy = cos(y);
      float sy = sin(y);
      float cz = cos(z);
      float sz = sin(z);
      m[0] = cz * cy;
      m[1] = cz * sy * sx - sz * cx;
      m[2] = cz * sy * cx + sz * sx;
      m[4] = sz * cy;
      m[5] = sz * sy * sx + cz * cx;
      m[6] = sz * sy * cx - cz * sx;
      m[8] = -sy;
      m[9] = cy * sx;
      m[10] = cy * cx;
   }

   private static void multiply(float[] a, int i, float[] b, int j, float[] out, int k) {
      for (int row = 0; row < 3; row++) {
         float x = a[i + row * 4];
         float y = a[i + row * 4 + 1];
         float z = a[i + row * 4 + 2];
         float w = a[i + row * 4 + 3];
         out[k + row * 4] = x * b[j] + y * b[j + 4] + z * b[j + 8];
         out[k + row * 4 + 1] = x * b[j + 1] + y * b[j + 5] + z * b[j + 9];
         out[k + row * 4 + 2] = x * b[j + 2] + y * b[j + 6] + z * b[j + 10];
         out[k + row * 4 + 3] = x * b[j + 3] + y * b[j + 7] + z * b[j + 11] + w;
      }
   }

   /** Places a joint on its parent and turns it. */
   private void joint(int bone, float x, float y, float z) {
      rotation(this.turn, x, y, z);
      this.attach(bone, this.parents[bone]);
   }

   private void attach(int bone, int parent) {
      for (int i = 0; i < 3; i++) {
         this.turn[i * 4 + 3] = this.pivots[bone * 3 + i] - (parent < 0 ? 0.0F : this.pivots[parent * 3 + i]);
      }

      if (parent < 0) {
         System.arraycopy(this.turn, 0, this.world, bone * 12, 12);
      } else {
         multiply(this.world, parent * 12, this.turn, 0, this.spare, 0);
         System.arraycopy(this.spare, 0, this.world, bone * 12, 12);
      }
   }

   /** Hangs a joint on its parent's place, but turned on its own: hair falls down however the head is held. */
   private void hang(int bone, float x, float y, float z) {
      this.joint(bone, 0.0F, 0.0F, 0.0F);
      float tx = this.world[bone * 12 + 3];
      float ty = this.world[bone * 12 + 7];
      float tz = this.world[bone * 12 + 11];
      rotation(this.turn, x, y, z);
      System.arraycopy(this.turn, 0, this.world, bone * 12, 12);
      this.world[bone * 12 + 3] = tx;
      this.world[bone * 12 + 7] = ty;
      this.world[bone * 12 + 11] = tz;
   }

   /** Works out every bone and writes, for each, the matrix that carries a place of the standing model to where it is now. */
   public void pose(In in, float[] out) {
      float dt = Double.isNaN(this.last) ? 0.0F : (float)Math.min(0.1, Math.max(0.0, in.seconds - this.last));
      boolean fresh = Double.isNaN(this.last) || in.seconds - this.last > 1.0;
      if (dt > 0.0002F || fresh) {
         if (!fresh) {
            float turned = in.bodyYaw - this.lastYaw;
            turned -= (float)(Math.PI * 2.0 * Math.round(turned / (Math.PI * 2.0)));
            this.spin = ease(this.spin, clamp(turned / dt, -9.0F, 9.0F), 14.0F, dt);
         }

         this.last = in.seconds;
         this.lastYaw = in.bodyYaw;
      } else {
         dt = 0.0F;
      }

      float quick = fresh ? 1000.0F : 1.0F;
      float real = fresh ? 1.0F : dt;
      boolean feet = in.ground && !in.sit && !in.flat;
      this.walks = ease(this.walks, clamp(in.pace * 1.15F, 0.0F, 1.0F), 16.0F * quick, real);
      this.runs = ease(this.runs, in.sprint && in.pace > 0.5F ? 1.0F : 0.0F, 9.0F * quick, real);
      this.flies = ease(this.flies, feet || in.sit || in.flat ? 0.0F : 1.0F, (feet ? 16.0F : 9.0F) * quick, real);
      this.sinks = ease(this.sinks, in.sneak && !in.flat && !in.sit ? 1.0F : 0.0F, 15.0F * quick, real);
      this.sits = ease(this.sits, in.sit ? 1.0F : 0.0F, 18.0F * quick, real);
      this.lies = ease(this.lies, in.flat ? 1.0F : 0.0F, 10.0F * quick, real);
      this.kicks = ease(this.kicks, in.kick, 6.0F * quick, real);
      this.rightBusy = ease(this.rightBusy, in.rightHeld, 18.0F * quick, real);
      this.leftBusy = ease(this.leftBusy, in.leftHeld, 18.0F * quick, real);
      this.rightHeld = ease(this.rightHeld, in.rightItem ? 1.0F : 0.0F, 12.0F * quick, real);
      this.leftHeld = ease(this.leftHeld, in.leftItem ? 1.0F : 0.0F, 12.0F * quick, real);
      this.forward = ease(this.forward, clamp(in.forward, -12.0F, 12.0F), 12.0F * quick, real);
      this.side = ease(this.side, clamp(in.side, -12.0F, 12.0F), 12.0F * quick, real);
      this.up = ease(this.up, clamp(in.up, -30.0F, 12.0F), 12.0F * quick, real);
      float walk = this.walks * (1.0F - this.flies * 0.75F) * (1.0F - this.sits) * (1.0F - this.lies);
      float still = (1.0F - this.walks) * (1.0F - this.flies) * (1.0F - this.sits) * (1.0F - this.lies) * (1.0F - this.sinks);
      float run = this.runs * walk;
      double beat = in.limb * 0.6662 * STEP;
      // Walking backwards the legs go the other way round
      float swing = cos(beat);
      float carry = sin(beat) * (this.forward < -0.8F ? -1.0F : 1.0F);
      float breath = sin(in.seconds * 1.7);
      float slow = sin(in.seconds * 0.55);
      float reach = walk * mix(0.40F, 0.66F, this.runs) * mix(1.0F, 0.6F, this.sinks);
      float hit = in.swing > 0.0F ? sin(Math.sqrt(in.swing) * Math.PI * 2.0) * 0.24F * (in.swingRight ? 1.0F : -1.0F) : 0.0F;
      float lean = 0.03F * walk + 0.13F * run + 0.34F * this.sinks + 0.10F * this.flies * clamp(this.forward / 6.0F, -0.5F, 1.0F);

      // Hips and chest: a soft sway over the leg that stands
      this.joint(HIPS, lean * 0.45F, 0.10F * swing * walk, 0.050F * carry * walk + 0.018F * slow * still);
      float twist = -0.17F * swing * walk + hit;
      this.joint(CHEST, lean * 0.55F + 0.012F * breath + 0.02F * still, twist, -0.062F * carry * walk - 0.014F * slow * still);
      // The head follows the player's look; with nothing to do she lowers it a little and tilts it
      float calm = still * (1.0F - Math.min(1.0F, Math.abs(in.headPitch) * 1.6F));
      this.joint(HEAD, 0.0F, 0.0F, 0.0F);
      rotation(this.turn, clamp(in.headPitch, -1.35F, 1.2F) * 0.94F + 0.13F * calm + 0.02F * run, in.headYaw * 0.97F, 0.045F * calm * (0.6F + 0.4F * slow) + 0.02F * carry * walk);
      this.keep(HEAD);

      this.leg(RIGHT_LEG, -1.0F, swing, carry, reach, walk, run, still);
      this.leg(LEFT_LEG, 1.0F, -swing, -carry, reach, walk, run, still);
      // Her soles stay on the ground: the whole body is set down until the lower foot stands
      float low = Math.max(this.sole(RIGHT_LEG + 2), this.sole(LEFT_LEG + 2));
      float drop = (GROUND - low) * (1.0F - this.flies) * (1.0F - this.sits) * (1.0F - this.lies) + this.sits * 4.6F + this.sinks * -2.0F;
      if (this.flies > 0.0F) {
         drop += this.flies * Math.min(0.0F, GROUND - low);
      }

      for (int i = 0; i < SKIRT; i++) {
         this.world[i * 12 + 7] += drop;
      }

      this.arm(in, RIGHT_ARM, -1.0F, -swing, in.rightArm, this.rightBusy, this.rightHeld, in.swingRight ? in.swing : 0.0F, walk, run, still, breath);
      this.arm(in, LEFT_ARM, 1.0F, swing, in.leftArm, this.leftBusy, this.leftHeld, in.swingRight ? 0.0F : in.swing, walk, run, still, breath);
      this.follow(in, beat, walk, run, still, lean, dt, fresh);

      for (int bone = 0; bone < BONES; bone++) {
         int k = bone * 12;
         float x = this.pivots[bone * 3];
         float y = this.pivots[bone * 3 + 1];
         float z = this.pivots[bone * 3 + 2];
         System.arraycopy(this.world, k, out, k, 12);

         for (int row = 0; row < 3; row++) {
            int r = k + row * 4;
            out[r + 3] -= out[r] * x + out[r + 1] * y + out[r + 2] * z;
         }
      }
   }

   /** Keeps a joint where it is and gives it the turn that was just worked out. */
   private void keep(int bone) {
      int k = bone * 12;

      for (int i = 0; i < 12; i++) {
         if (i % 4 != 3) {
            this.world[k + i] = this.turn[i];
         }
      }
   }

   private void leg(int bone, float s, float swing, float carry, float reach, float walk, float run, float still) {
      float swings = Math.max(0.0F, carry);
      float thigh = swing * reach - 0.10F * run - 0.13F * walk * swings;
      float shin = walk * (0.10F + 0.62F * swings * swings) + run * (0.22F + 0.85F * swings * swings);
      float inward = 0.045F * walk + 0.018F * still;
      float foot = 0.0F;
      float open = 0.0F;
      if (s < 0.0F) {
         // The foot in front, its knee turned to the other one
         thigh += -0.17F * still;
         shin += 0.27F * still;
         inward += 0.052F * still;
         foot += -0.02F * still;
         open += -0.16F * still;
      } else {
         thigh += 0.035F * still;
         shin += 0.02F * still;
         open += 0.10F * still;
      }

      // In the air: one knee up, the other leg trailing
      float air = this.flies;
      thigh += air * (s < 0.0F ? -0.62F : 0.16F);
      shin += air * (s < 0.0F ? 1.05F : 0.55F);
      // A curtsy: one foot behind the other
      thigh += this.sinks * (s < 0.0F ? -0.86F : -0.42F);
      shin += this.sinks * (s < 0.0F ? 1.22F : 1.36F);
      inward += this.sinks * 0.05F;
      thigh = mix(thigh, -1.40F, this.sits);
      shin = mix(shin, 1.32F, this.sits);
      float kick = sin(this.last * 9.0) * s * 0.24F * this.kicks;
      thigh = mix(thigh, kick, this.lies);
      shin = mix(shin, 0.14F + Math.max(0.0F, kick), this.lies);
      this.joint(bone, thigh, open + (this.sits > 0.0F ? -s * 0.10F * this.sits : 0.0F), s * inward);
      this.joint(bone + 1, shin, 0.0F, 0.0F);
      // The foot stays level while it stands, points down when it leaves the ground
      float level = -(thigh + shin) * (1.0F - this.flies) * (1.0F - this.lies) * (1.0F - this.sits);
      float off = walk * swings * 0.55F * Math.max(0.0F, 0.4F + swing);
      this.joint(bone + 2, foot + level * (1.0F - 0.55F * swings * walk) + off + 0.50F * this.flies + 0.75F * this.lies + 0.10F * this.sits, 0.0F, -s * inward);
   }

   /** The lowest point under a shoe. */
   private float sole(int bone) {
      int k = bone * 12;
      float down = GROUND - this.pivots[bone * 3 + 1];
      float middle = this.world[k + 7] + this.world[k + 5] * down;
      return middle + Math.max(this.world[k + 6] * 0.85F, this.world[k + 6] * -2.2F);
   }

   private void arm(In in, int bone, float s, float swing, float[] own, float busy, float held, float hit, float walk, float run, float still, float breath) {
      float free = 1.0F - held;
      // Beside the skirt, elbows a little bent; the hands follow the steps
      float pitch = swing * walk * mix(0.36F, 0.62F, this.runs) - 0.05F - 0.10F * run;
      float out = 0.36F + 0.02F * breath + 0.05F * walk;
      float yaw = 0.0F;
      float bend = -0.26F - 0.20F * walk * (0.5F - 0.5F * swing) - 0.95F * run;
      float inner = -0.10F + 0.34F * run;
      float palm = 0.38F * walk * (1.0F - this.runs);
      // Nothing to do: hands behind her back
      float rest = still * free * (hit > 0.0F ? 0.0F : 1.0F) * (1.0F - busy);
      pitch = mix(pitch, 0.36F, rest);
      out = mix(out, 0.20F, rest);
      bend = mix(bend, 0.14F, rest);
      inner = mix(inner, 0.62F, rest);
      // Something in the hand: carried in front of her
      pitch = mix(pitch, -0.10F + swing * walk * 0.22F, held);
      out = mix(out, 0.30F, held);
      bend = mix(bend, -0.62F - 0.08F * run, held);
      inner = mix(inner, 0.05F, held);
      palm *= free;
      // Jumping lifts the arms, a curtsy holds the skirt, sitting puts the hands on the lap
      out += this.flies * 0.42F * (1.0F - 0.5F * held) + this.flies * clamp(-this.up * 0.03F, 0.0F, 0.6F);
      bend += this.flies * -0.18F;
      pitch = mix(pitch, -0.10F, this.sinks * free);
      out = mix(out, 0.50F, this.sinks * free);
      bend = mix(bend, -0.30F, this.sinks * free);
      inner = mix(inner, 0.10F, this.sinks * free);
      pitch = mix(pitch, -0.52F, this.sits * free);
      out = mix(out, 0.10F, this.sits * free);
      bend = mix(bend, -0.70F, this.sits * free);
      inner = mix(inner, 0.38F, this.sits * free);
      // Drawing a bow, holding a shield, swimming: the game knows how, she keeps a soft elbow
      float whole = Math.max(busy, this.lies);
      pitch = mix(pitch, own[0], whole);
      yaw = mix(yaw, own[1], whole);
      out = mix(out, -s * own[2], whole);
      bend = mix(bend, -0.10F, whole);
      inner = mix(inner, 0.0F, whole);
      palm *= 1.0F - whole;
      if (hit > 0.0F) {
         float back = 1.0F - hit;
         float blow = sin((1.0F - back * back * back * back) * Math.PI);
         float through = sin(hit * Math.PI);
         pitch -= (1.0F - 0.4F * whole) * (blow * 1.25F + through * 0.35F);
         yaw += -s * through * -0.35F;
         out += through * 0.10F;
         bend = mix(bend, -0.18F, blow);
         inner += 0.35F * through;
      }

      this.joint(bone, pitch, yaw, -s * out);
      this.joint(bone + 1, bend, 0.0F, s * inner);
      this.joint(bone + 2, 0.0F, 0.0F, -s * palm);
   }

   private void follow(In in, double beat, float walk, float run, float still, float lean, float dt, boolean fresh) {
      float falls = clamp(-this.up * 0.050F, -0.10F, 1.15F) * (1.0F - this.lies);
      float drag = this.forward * (1.0F - this.lies) * 0.040F;
      float gust = this.side * (1.0F - this.lies) * 0.035F;
      float spun = this.spin * 0.055F;
      int steps = fresh ? 1 : Math.max(1, (int)Math.ceil(dt / 0.012F));
      float part = dt / steps;

      for (int i = 0; i < 40; i += 2) {
         int hair = i / 2;
         int row = hair < 12 ? hair % 4 : (hair - 12) % 2 + 1;
         float weight = 0.55F + 0.25F * row;
         float ripple = sin(beat * 2.0 - row * 0.8) * 0.045F * walk + sin(in.seconds * 1.1 + hair * 0.9) * 0.014F;
         float sway = sin(beat - row * 0.7) * 0.055F * walk * weight + sin(in.seconds * 0.8 + row * 0.6) * 0.012F;
         float x = drag * weight + falls * (0.42F + 0.14F * row) + ripple;
         float z = gust * weight + spun * weight + sway;
         if (hair >= 12 && hair < 16) {
            // The locks in front lie against the chest: they may swing out, not in
            x = Math.min(0.02F, x * -0.25F) - falls * 0.35F;
            z *= 0.6F;
         } else if (hair < 12) {
            float outer = hair / 4 == 0 ? -1.0F : hair / 4 == 2 ? 1.0F : 0.0F;
            z += outer * (falls * 0.32F + Math.abs(spun) * 0.25F);
            x = Math.max(x, -0.01F) + still * (row == 0 ? 0.13F : row == 1 ? 0.12F : -0.04F);
         } else {
            x *= 1.35F;
         }

         float quick = hair < 12 ? 10.5F - 1.5F * row : hair < 16 ? 9.0F : 12.0F;
         this.move(this.swings[i], x, quick, 0.42F, part, steps, fresh);
         this.move(this.swings[i + 1], z, quick, 0.40F, part, steps, fresh);
      }

      float bow = in.headPitch < 0.0F ? -in.headPitch : 0.0F;
      float body = lean * 0.75F;

      for (int chain = 0; chain < 3; chain++) {
         for (int row = 0; row < 4; row++) {
            int i = chain * 4 + row;
            float yaw = in.headYaw * (row == 0 ? 0.75F : row == 1 ? 0.42F : 0.22F);
            float x = Math.max(this.swings[i * 2].at, -0.05F) + body + bow * (row == 0 ? 0.30F : 0.06F) + 0.16F * this.sits;
            this.hang(BACK + i, x, yaw, this.swings[i * 2 + 1].at);
         }
      }

      for (int chain = 0; chain < 2; chain++) {
         for (int row = 0; row < 2; row++) {
            int i = 12 + chain * 2 + row;
            float pitch = in.headPitch * (row == 0 ? 0.30F : 0.0F);
            this.hang(FRONT + chain * 2 + row, Math.min(this.swings[i * 2].at, 0.05F) + body * 0.4F - Math.max(0.0F, pitch), in.headYaw * (row == 0 ? 0.8F : 0.45F), this.swings[i * 2 + 1].at);
            this.hang(TIE + chain * 2 + row, this.swings[(i + 4) * 2].at + body, in.headYaw * (row == 0 ? 0.85F : 0.5F), this.swings[(i + 4) * 2 + 1].at);
         }
      }

      for (int k = 0; k < 8; k++) {
         double around = k * Math.PI / 4.0;
         float c = cos(around);
         float s = sin(around);
         float front = Math.max(0.0F, c);
         // Sitting, the cloth lies on both thighs and sinks between them
         float lap = k == 0 ? 0.30F : k == 1 || k == 7 ? 0.66F : k == 2 || k == 6 ? 0.10F : 0.0F;
         float goal = clamp(-this.up * 0.012F, -0.05F, 0.10F) * (1.0F - this.lies) - c * this.forward * 0.012F * (1.0F - this.lies) + Math.min(0.10F, Math.abs(this.spin) * 0.016F)
            + walk * (0.055F * sin(beat * 2.0 + around) + 0.045F * cos(beat) * s) + run * 0.05F + sin(in.seconds * 1.3 + around * 2.0) * 0.008F
            + this.sits * lap - this.lies * 0.42F + this.sinks * (0.20F * front + 0.08F * Math.abs(s)) + this.flies * 0.07F * front;
         this.move(this.flares[k], goal, 13.0F, 0.34F, part, steps, fresh);
         float o = clamp(this.flares[k].at, -0.14F - 0.32F * this.lies, 0.16F + 0.65F * this.sits * front + 0.10F * this.sinks);
         axis(this.turn, -c, -s, o);
         this.attach(SKIRT + k, HIPS);
      }
   }

   private void move(Spring spring, float goal, float quick, float damp, float dt, int steps, boolean fresh) {
      if (fresh) {
         spring.at = goal;
         spring.speed = 0.0F;
         return;
      }

      for (int i = 0; i < steps; i++) {
         spring.to(goal, quick, damp, dt);
      }
   }

   /** A turn around a level line. */
   private static void axis(float[] m, float x, float z, float angle) {
      float c = cos(angle);
      float s = sin(angle);
      float t = 1.0F - c;
      m[0] = t * x * x + c;
      m[1] = -s * z;
      m[2] = t * x * z;
      m[4] = s * z;
      m[5] = c;
      m[6] = -s * x;
      m[8] = t * x * z;
      m[9] = s * x;
      m[10] = t * z * z + c;
   }

   /**
    * Where a held item goes. The game puts it ten sixteenths down the arm, two in front and one to the middle; this is the arm that ends in her hand, as rows
    * of a matrix.
    */
   public void grip(boolean right, float[] out) {
      int bone = (right ? RIGHT_ARM : LEFT_ARM) + 2;
      float busy = right ? this.rightBusy : this.leftBusy;
      // The game holds things with a nearly straight arm. Hers is bent, so the thing is tipped back forward
      rotation(this.turn, mix(0.42F, 0.0F, busy), 0.0F, 0.0F);
      float gx = 0.0F;
      float gy = 1.9F;
      float gz = 0.75F;
      float ix = right ? -1.0F : 1.0F;
      float iy = 10.0F;
      float iz = -2.0F;

      for (int row = 0; row < 3; row++) {
         int r = row * 4;
         this.turn[r + 3] = (row == 0 ? gx : row == 1 ? gy : gz) - (this.turn[r] * ix + this.turn[r + 1] * iy + this.turn[r + 2] * iz);
      }

      multiply(this.world, bone * 12, this.turn, 0, out, 0);
   }
}
