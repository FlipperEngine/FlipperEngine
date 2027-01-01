package dev.lvstrng.FrTlean.module.modules.sword;


/**
 * The library of sword plays. Every play has a name, a moment it is for and the keys it takes. There are two ways to string them together: the heavy page lets their
 * push become a crit, the light one chains hits on the way up. Fought out in the game the heavy one wins as long as a crit is worth more than a plain hit.
 */
public final class Playbook {
   /** What the moment looks like; ticks until each sword is ready, speeds in blocks a tick. */
   public record Sight(
      double distance, double ready, double theirReady, boolean ground, double up, double height, boolean falling, boolean sprintKnown, double closing,
      double theirClosing, boolean theirGround, double theirHeight, double theirUp, boolean struck, double critWorth, boolean dives
   ) {
   }

   public record Order(Play play, boolean forward, boolean back, boolean jump, boolean sprint, boolean hit) {
   }

   public enum Play {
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
   private static final Page POTS = new Page(0.25, 4.0, 2.6, 3.7, 2.1, 3.6, true, 4, 2.3, 0.0, 1.9);
   private static final double HEAVY_FROM = 1.2;
   /** From the middle of one player to the other when the crosshair just reaches. */
   static final double REACH = 3.25;
   private boolean pots;
   /** Left of the tap after the last hit: above zero without W, below with S. */
   private int tap;

   public void pots(boolean pots) {
      this.pots = pots;
   }

   private Page page(boolean heavy) {
      return !heavy ? LIGHT : this.pots ? POTS : HEAVY;
   }

   public void forget() {
      this.tap = 0;
   }

   public static boolean heavy(double critWorth) {
      return critWorth >= HEAVY_FROM;
   }

   /** A hit went out. W is up for one tick then: fought out in the game, a longer W tap gives the next hit away. */
   public void hit(double distance, boolean heavy) {
      Page page = this.page(heavy);
      this.tap = distance < page.close ? -page.sTap : 1;
   }

   public Order next(Sight now, boolean heavy, boolean uppercuts, boolean crits, boolean resets) {
      Page page = this.page(heavy);
      double d = now.distance;
      if (!now.ground) {
         if (!page.crits && now.up > 0.08 && now.sprintKnown && now.ready <= 0.0 && now.theirReady < 2.0 && d < 3.3) {
            // They came faster than thought: on the way up it still throws them.
            return new Order(Play.UPPERCUT, true, false, false, true, true);
         }

         // A crit does not throw them out of reach: it is for when they swing first anyway or cannot for long.
         double after = now.theirReady - Math.max(now.ready, lands(now.height, now.up) - 2);
         boolean phase = after <= 1.0 || after >= page.free;
         boolean crit = crits && (page.crits || !uppercuts) && phase && d < 4.6 && now.ready <= lands(now.height, now.up) - 1;
         return new Order(
            crit ? Play.PUNISH_CRIT : Play.UPPERCUT, d > 1.5, false, false, !crit || now.up > 0.0, crit ? now.falling && !now.sprintKnown : uppercuts || now.up < 0.1
         );
      }

      if (now.struck && resets) {
         return new Order(Play.JUMP_RESET, true, false, true, true, false);
      }

      if (this.tap != 0) {
         boolean back = this.tap < 0;
         this.tap += back ? 1 : -1;
         return new Order(back ? Play.S_TAP : Play.W_TAP, false, back || page.crits && d < page.hold, false, true, false);
      }

      if (crits && now.dives) {
         return new Order(Play.JUMP_IN, true, false, true, true, false);
      }

      if (uppercuts && now.ready <= page.jump && now.theirReady >= page.theirs && d > page.near && d < page.far && now.theirClosing > -0.1) {
         return new Order(Play.UPPERCUT, d > 1.6, false, true, d > 3.0 || !page.crits, false);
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
