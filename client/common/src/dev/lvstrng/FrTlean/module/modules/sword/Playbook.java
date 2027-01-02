package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.utils.Human;

/**
 * The library of sword plays. Every play has a name, a moment it is for and the keys it takes. There are two ways to string them together: the heavy page lets their
 * push become a crit, the light one chains hits on the way up. Fought out in the game the heavy one wins as long as a crit is worth more than a plain hit.
 */
public final class Playbook {
   /** What the moment looks like; ticks until each sword is ready, speeds in blocks a tick. */
   public record Sight(
      double distance, double ready, double theirReady, boolean ground, double up, double height, boolean falling, boolean sprintKnown, double closing,
      double theirClosing, boolean theirGround, double theirHeight, double theirUp, boolean struck, double critWorth, boolean dives, boolean strafes
   ) {
   }

   public record Order(Play play, boolean forward, boolean back, boolean jump, boolean sprint, boolean hit) {
   }

   public enum Play {
      CHASE("Sprint jump", "Catches up with them"),
      RUN_IN("Sprint hit", "Meets them as the sword is ready"),
      W_TAP("W tap", "Lets them fly off first"),
      S_TAP("S tap", "Too close, makes room"),
      SPACING("Keeps the distance", "Their sword is ready first"),
      PRESSURE("Stays on them", "They cannot hit yet"),
      JUMP_IN("Jump crit", "Comes down on them"),
      UPPERCUT("Uppercut", "Hits on the way up"),
      PUNISH_CRIT("Punish crit", "Their push becomes a crit"),
      HIT_SELECT("Hit select", "Lets them swing first"),
      JUMP_RESET("Jump reset", "Takes their push away");

      public final String title;
      public final String why;

      Play(String title, String why) {
         this.title = title;
         this.why = why;
      }
   }

   /**
    * @param early  how many ticks before the sword he may be there
    * @param hold   where he waits
    * @param jump   at most so many ticks before the sword is ready he jumps, if they are between near and far
    * @param theirs and only while theirs needs at least this long
    * @param sTap   ticks back after a hit from nearer than close
    * @param free   a jump becomes a crit only if their sword needs this many ticks longer than his, or comes back before his
    * @param select with their sword ready within so many ticks he lets them swing first
    */
   private record Page(double early, double hold, double jump, double theirs, double near, double far, boolean crits, int sTap, double close, double free, double select) {
   }

   private static final Page LIGHT = new Page(0.0, 3.7, 2.8, -1.0, 1.75, 4.35, false, 1, 2.9, 8.0, 1.5);
   private static final Page HEAVY = new Page(0.25, 3.5, 2.6, 3.7, 2.1, 3.6, true, 2, 2.3, 8.0, 0.0);
   /** Against netherite a fight lasts long, and every crit counts more than the next hit in a row. */
   private static final Page POTS = new Page(0.25, 4.0, 2.6, 3.7, 2.1, 3.6, true, 4, 2.3, 0.0, 0.0);
   private static final double HEAVY_FROM = 1.2;
   /** From the middle of one player to the other when the crosshair just reaches. */
   static final double REACH = 3.25;
   private boolean pots;
   /** Left of the tap after the last hit: above zero without W, below with S. */
   private int tap;
   /** What keeps a combo going, and how often each of it did so far: another hit before theirs. */
   private static final int W = 0;
   private static final int S = 1;
   private static final int UPPER = 2;
   private final double[] went = {3.0, 3.0, 3.0};
   private final double[] tried = {4.0, 4.0, 4.0};
   private int link = W;
   private boolean open;
   /** More crits: in so many of the exchanges he goes for one although their sword could come first. */
   private static final double BOLD = 0.15;
   private static final double BOLD_POTS = 0.8;
   private boolean bold;
   /** Hits in a row without one of theirs. */
   private int run;

   public void pots(boolean pots) {
      this.pots = pots;
   }

   private Page page(boolean heavy) {
      return !heavy ? LIGHT : this.pots ? POTS : HEAVY;
   }

   public void forget() {
      this.tap = 0;
      this.open = false;
      this.link = W;
   }

   public void run(int run) {
      this.run = run;
   }

   /** How the last link of the combo ended: with his next hit, or with theirs. */
   public void linked(boolean held) {
      if (this.open) {
         this.open = false;
         this.tried[this.link]++;
         this.went[this.link] += held ? 1.0 : 0.0;
      }
   }

   private double hope(int link) {
      return this.went[link] / this.tried[link] + Human.uniform(0.0, 0.2);
   }

   public static boolean heavy(double critWorth) {
      return critWorth >= HEAVY_FROM;
   }

   /** A hit went out. W is up for one tick then: fought out in the game, a longer W tap gives the next hit away. */
   public void hit(double distance, boolean heavy, boolean sTaps, boolean uppercuts) {
      Page page = this.page(heavy);
      this.linked(true);
      this.link = W;
      this.bold = Human.chance(this.pots ? BOLD_POTS : BOLD);
      if (this.run >= 1 && !this.pots) {
         double w = this.hope(W);
         double s = sTaps && this.run >= 2 ? this.hope(S) : 0.0;
         double upper = uppercuts ? this.hope(UPPER) : 0.0;
         this.link = s > w && s > upper ? S : upper > w ? UPPER : W;
         this.open = true;
      }

      // The long step back only pays while they fly: after every hit it loses more than it wins.
      this.tap = this.link == S ? -3 : distance < page.close ? -page.sTap : 1;
   }

   public Order next(Sight now, boolean heavy, boolean uppercuts, boolean crits, boolean resets) {
      Page page = this.page(heavy);
      double d = now.distance;
      boolean upper = this.link == UPPER && this.run >= 2 && uppercuts;
      // Somebody who steps left and right is back at once after a crit, which throws nobody: a hit with the push keeps them off until the next one.
      boolean chain = this.pots && now.strafes;
      if (!now.ground) {
         if (chain && this.tap != 0) {
            this.tap += this.tap < 0 ? 1 : -1;
         }

         if (chain && now.up > -0.1 && now.sprintKnown && now.ready <= 0.0 && d < 3.3) {
            return new Order(Play.UPPERCUT, true, false, false, true, true);
         }

         if (upper && now.up > 0.0 && now.ready <= 0.0 && d < 3.3) {
            return new Order(Play.UPPERCUT, true, false, false, true, true);
         }

         if (!page.crits && now.up > 0.08 && now.sprintKnown && now.ready <= 0.0 && now.theirReady < 2.0 && d < 3.3) {
            // They came faster than thought: on the way up it still throws them.
            return new Order(Play.UPPERCUT, true, false, false, true, true);
         }

         // A crit does not throw them out of reach: it is for when they swing first anyway or cannot for long.
         double after = now.theirReady - Math.max(now.ready, lands(now.height, now.up) - 2);
         boolean phase = after <= 1.0 || after >= page.free;
         boolean crit = crits && (page.crits || !uppercuts || this.bold) && (phase || this.bold) && d < 4.6 && now.ready <= lands(now.height, now.up) - 1;
         return new Order(
            crit ? Play.PUNISH_CRIT : Play.UPPERCUT, d > (chain && now.ready > 1.0 ? 2.7 : 1.5), false, false, !crit || now.up > 0.0, crit ? now.falling && !now.sprintKnown : uppercuts || now.up < 0.1
         );
      }

      if (now.struck && resets) {
         return new Order(Play.JUMP_RESET, true, false, true, true, false);
      }

      if (chain && now.ready <= 0.0 && d < 3.3) {
         // The sword is there and so are they.
         this.tap = 0;
      }

      if (this.tap != 0) {
         boolean back = this.tap < 0;
         this.tap += back ? 1 : -1;
         return new Order(back ? Play.S_TAP : Play.W_TAP, false, back || page.crits && d < page.hold, false, true, false);
      }

      // Far away, or they run: jumping is the fastest way to them. Near enough to fight he stays on the ground.
      if (this.pots && (d > 6.5 || d > 4.5 && now.theirClosing < -0.1)) {
         return new Order(Play.CHASE, true, false, true, true, false);
      }

      if (crits && now.dives) {
         return new Order(Play.JUMP_IN, true, false, true, true, false);
      }

      if (uppercuts && now.ready <= page.jump && (now.theirReady >= page.theirs || this.bold) && d > page.near && d < page.far && now.theirClosing > -0.1) {
         return new Order(Play.UPPERCUT, d > 1.6, false, true, d > 3.0 || !page.crits, false);
      }

      // Off the ground two ticks before the sword is ready, so that it hits on the way up and lifts them again.
      if (upper && now.ready <= 2.6 && d > 1.75 && d < 4.35 && now.theirReady > now.ready) {
         return new Order(Play.UPPERCUT, true, false, true, true, false);
      }

      if (now.ready <= 0.0 || meets(now) >= now.ready - page.early) {
         boolean waits = now.theirReady > 0.0 && now.theirReady < page.select;
         return new Order(waits ? Play.HIT_SELECT : Play.RUN_IN, true, false, false, true, !waits);
      }

      if (now.theirReady > now.ready + 1.0) {
         return new Order(Play.PRESSURE, d > 2.6, d < 1.7, false, true, true);
      }

      return new Order(Play.SPACING, false, d < page.hold, false, true, true);
   }

   private static int lands(double height, double up) {
      int ticks = 0;

      while (height > 0.0 && ticks < 30) {
         height += up;
         up = (up - 0.08) * 0.98;
         ticks++;
      }

      return ticks;
   }

   /** How many ticks until they are within reach of each other, if he runs in now and they come as well. */
   private static int meets(Sight now) {
      double mine = now.closing;
      double theirs = now.theirClosing;
      boolean air = !now.theirGround;
      double high = now.theirHeight;
      double up = now.theirUp;
      double gap = now.distance - REACH;

      for (int tick = 0; tick < 24; tick++) {
         if (gap <= 0.0) {
            return tick;
         }

         mine = mine * 0.546 + 0.1274;
         theirs = theirs * (air ? 0.91 : 0.546) + (air ? 0.026 : 0.1274);
         gap -= mine + theirs;
         if (air) {
            high += up;
            up = (up - 0.08) * 0.98;
            air = high > 0.0;
         }
      }

      return 24;
   }
}
