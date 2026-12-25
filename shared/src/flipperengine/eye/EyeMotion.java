package flipperengine.eye;

import java.util.Random;

/** How the eye behaves: lids on a spring and a gaze that follows or darts about. */
public final class EyeMotion {
   public enum Mood {
      ASLEEP, STIRRING, CALM, TERRIFIED
   }

   private final Random random = new Random();
   private Mood mood = Mood.ASLEEP;
   private double moodTime;
   private double time;
   private double open;
   private double openSpeed;
   private double lookX;
   private double lookY;
   private double dartX;
   private double dartY;
   private double nextDart;
   private double nextBlink = 3.0;
   private double blink = 1.0;
   private double pupil = 1.0;
   private double pupilSpeed;
   private double focus = 1.0;

   public void set(Mood mood) {
      if (this.mood != mood) {
         this.mood = mood;
         this.moodTime = 0.0;
      }
   }

   public double shake() {
      return this.mood == Mood.TERRIFIED ? 7.0 * Math.exp(-this.moodTime * 5.0) + 0.7 : 0.0;
   }

   /** Mouse position relative to the eye, from -1 to 1. */
   public void update(double delta, double mouseX, double mouseY) {
      this.time += delta;
      this.moodTime += delta;
      double target = switch (this.mood) {
         case ASLEEP -> 0.012 + 0.012 * Math.sin(this.time * 1.5);
         case STIRRING -> 0.15 + 0.05 * Math.sin(this.time * 17.0) * Math.sin(this.time * 5.3);
         case CALM -> 0.60;
         case TERRIFIED -> 1.0 + 0.018 * Math.sin(this.time * 41.0) * Math.sin(this.time * 13.0);
      };
      // A spring: loose enough to overshoot when it flies open, tight when it shuts.
      double stiffness = this.mood == Mood.TERRIFIED ? 900.0 : (this.mood == Mood.CALM ? 90.0 : 160.0);
      double damping = this.mood == Mood.TERRIFIED ? 34.0 : 2.0 * Math.sqrt(stiffness);

      for (double left = delta; left > 0.0; left -= 0.004) {
         double step = Math.min(left, 0.004);
         this.openSpeed += ((target - this.open) * stiffness - this.openSpeed * damping) * step;
         this.open += this.openSpeed * step;
         this.pupilSpeed += ((this.focus + 0.025 * Math.sin(this.time * 1.1) + 0.012 * Math.sin(this.time * 2.9) - this.pupil) * 70.0 - this.pupilSpeed * 9.0) * step;
         this.pupil += this.pupilSpeed * step;
      }

      if (this.mood == Mood.CALM && this.time > this.nextBlink) {
         this.blink = Math.abs((this.time - this.nextBlink) / 0.09 - 1.0);
         if (this.time > this.nextBlink + 0.18) {
            this.blink = 1.0;
            this.nextBlink = this.time + 2.5 + this.random.nextDouble() * 4.0;
         }
      } else {
         this.blink = 1.0;
      }

      if (this.mood == Mood.TERRIFIED && this.moodTime > 0.32 && this.time > this.nextDart) {
         this.dartX = (this.random.nextDouble() - 0.5) * 1.7;
         this.dartY = (this.random.nextDouble() - 0.5) * 0.8;
         this.nextDart = this.time + 0.09 + this.random.nextDouble() * 0.26;
      }

      boolean dart = this.mood == Mood.TERRIFIED;
      double wantX = dart ? this.dartX : Math.max(-1.0, Math.min(1.0, mouseX));
      double wantY = dart ? this.dartY : Math.max(-1.0, Math.min(1.0, mouseY));
      double follow = 1.0 - Math.exp(-delta * (dart ? 55.0 : 9.0));
      this.lookX += (wantX - this.lookX) * follow;
      this.lookY += (wantY - this.lookY) * follow;
   }

   /** Skips the way there. */
   public void place(Mood mood, double open) {
      this.set(mood);
      this.open = open;
      this.openSpeed = 0.0;
   }

   public double open() {
      return Math.max(0.0, Math.min(1.0, this.open * this.blink));
   }

   /** The size the pupil settles at; 1 is its normal one, smaller means it is looking hard at something. */
   public void focus(double size) {
      this.focus = size;
   }

   public double pupil() {
      return Math.max(0.5, Math.min(1.45, this.pupil));
   }

   public double lookX() {
      return this.lookX;
   }

   public double lookY() {
      return this.lookY;
   }

   public double age() {
      return this.moodTime;
   }
}
