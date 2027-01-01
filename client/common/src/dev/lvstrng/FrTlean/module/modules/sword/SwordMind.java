package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.module.modules.sword.SwordBot.Move;
import java.util.EnumMap;
import java.util.Map;

/**
 * Weighs the fight for the sword bot. It marks every hit that was dealt and taken by what it really did, learns from that how hard both sides hit and
 * which moves land on this enemy, and picks the move that wins the most for what it risks.
 */
public final class SwordMind {
   /** What the fight looks like at this moment; the hits are what a full one without a crit takes from the other. */
   public record Scene(
      double distance, double ticksToCharge, double theirTicks, boolean ground, double away, double myHealth, double theirHealth, double myHit, double theirHit,
      boolean comboing, boolean comboed, boolean theirCrit, boolean crits, boolean uppercuts, int theirJumpResets, SwordBot.Style style, double crit
   ) {
   }

   public record Choice(Move move, double value, String why) {
   }

   /** A hit that landed: from 0 to 100, what it took, and in a word how good that was */
   public record Mark(int score, double damage, String word, Move move) {
   }

   private static final class Habit {
      private int hits;
      private int swings;
      private double landed;
      private double tried;
   }

   private final Map<Move, Habit> habits = new EnumMap<>(Move.class);
   private double myPower = 1.0;
   private double theirPower = 1.0;
   private Move last;
   private int repeats;
   public int landed;
   public int missed;
   public int taken;
   public double dealtSum;
   public double takenSum;

   @Override
   public String toString() {
      StringBuilder text = new StringBuilder(String.format(java.util.Locale.ROOT, "dealt %d of %d for %.1f, took %d for %.1f, power %.2f and %.2f", this.landed, this.landed + this.missed, this.dealtSum, this.taken, this.takenSum, this.myPower, this.theirPower));
      this.habits.forEach((move, habit) -> text.append(", ").append(move).append(' ').append(habit.hits).append('/').append(habit.swings));
      return text.toString();
   }

   // Marks

   /** @param pushed how far it moved them away, in blocks */
   public Mark dealt(Move move, double hit, double best, double damage, double pushed) {
      this.tried(move, true);
      this.landed++;
      this.dealtSum += damage;
      this.myPower = learn(this.myPower, damage, hit);
      double score = 74.0 * Math.min(1.0, damage / Math.max(0.1, best * this.myPower)) + 26.0 * Math.max(0.0, Math.min(1.0, pushed / 0.9));
      return mark(score, damage, move);
   }

   public Mark missed(Move move) {
      this.tried(move, false);
      this.missed++;
      return new Mark(0, 0.0, "Missed", move);
   }

   public Mark took(double hit, double best, double damage) {
      this.taken++;
      this.takenSum += damage;
      this.theirPower = learn(this.theirPower, damage, hit);
      return mark(100.0 * Math.min(1.0, damage / Math.max(0.1, best * this.theirPower)), damage, null);
   }

   private static Mark mark(double score, double damage, Move move) {
      String word = score >= 84.0 ? "Perfect" : score >= 66.0 ? "Great" : score >= 44.0 ? "Good" : "Weak";
      return new Mark((int)Math.round(score), damage, word, move);
   }

   /** What a hit really took against what it should have: strength, resistance and everything else that cannot be seen on others. */
   private static double learn(double power, double damage, double expected) {
      if (expected < 0.2 || damage <= 0.05) {
         return power;
      }

      return power + (Math.max(0.3, Math.min(3.0, damage / expected)) - power) * 0.35;
   }

   private void tried(Move move, boolean landed) {
      Habit habit = this.habits.computeIfAbsent(move, key -> new Habit());
      // What worked a while ago counts less than what works now.
      habit.landed = habit.landed * 0.86 + (landed ? 1.0 : 0.0);
      habit.tried = habit.tried * 0.86 + 1.0;
      habit.swings++;
      habit.hits += landed ? 1 : 0;
   }

   /** How likely it lands: what is usual for it, moved towards what happened with this enemy. */
   private double chance(Move move, double usual) {
      Habit habit = this.habits.get(move);
      return habit == null ? usual : (usual * 3.0 + habit.landed) / (3.0 + habit.tried);
   }

   /** How much harder they hit than their weapon says: nobody sees the strength of another player. */
   public double theirPower() {
      return this.theirPower;
   }

   // The balance

   /** From -1, about to lose, to 1, about to win: how many hits each of the two still survives. */
   public double lead(Scene scene) {
      double mine = scene.myHealth() / Math.max(0.1, scene.theirHit() * this.theirPower);
      double theirs = scene.theirHealth() / Math.max(0.1, scene.myHit() * this.myPower);
      return (mine - theirs) / Math.max(0.5, mine + theirs);
   }

   /** How many more hits they need, or can take. */
   public int hitsLeft(double health, double hit, boolean mine) {
      return (int)Math.ceil(health / Math.max(0.1, hit * (mine ? this.theirPower : this.myPower)) - 1.0E-6);
   }

   /** Whether it is time to get away for a moment: the next hits lose the fight, and theirs do not end it. */
   public boolean leaves(Scene scene) {
      int mine = this.hitsLeft(scene.myHealth(), scene.theirHit() * 1.2, true);
      int theirs = this.hitsLeft(scene.theirHealth(), scene.myHit(), false);
      return switch (scene.style()) {
         case Pressure -> false;
         case Counter -> mine <= 2 && theirs >= 2 && scene.comboed();
         default -> mine <= 1 && theirs >= 3 && scene.comboed();
      };
   }

   public Choice choose(Scene scene, double luck) {
      double lead = this.lead(scene);
      double strike = 1.0;
      double guard = 1.0;
      double push = 1.0;
      switch (scene.style()) {
         case Adaptive -> {
            // Ahead it closes the fight, behind it stops trading.
            strike += 0.35 * lead;
            guard -= 0.75 * lead;
         }
         case Pressure -> {
            strike = 1.45;
            guard = 0.45;
         }
         case Counter -> {
            strike = 0.9;
            guard = 1.6;
         }
         case Combo -> push = 2.2;
      }

      Choice best = null;

      for (Move move : Move.values()) {
         Choice choice = this.weigh(move, scene, strike, guard, push);
         if (choice != null) {
            // The same thing over and over is easy to read.
            double stale = move == this.last && move != Move.SPRINT ? 0.03 * this.repeats : 0.0;
            double value = choice.value() - stale + (Math.abs((luck * 7919.0 * (move.ordinal() + 1)) % 1.0) - 0.5) * 0.035;
            if (best == null || value > best.value()) {
               best = new Choice(move, value, choice.why());
            }
         }
      }

      if (best == null) {
         best = new Choice(Move.SPRINT, 0.0, "Closing in");
      }

      this.repeats = best.move() == this.last ? this.repeats + 1 : 0;
      this.last = best.move();
      return best;
   }

   private Choice weigh(Move move, Scene scene, double strike, double guard, double push) {
      double d = scene.distance();
      boolean running = scene.away() > 0.05;
      double damage = 1.0;
      double usual;
      double risk;
      double kick;
      double ticks = scene.ticksToCharge();
      String why;
      switch (move) {
         case SPRINT -> {
            usual = 0.86;
            risk = 0.30;
            kick = scene.comboing() ? 0.21 : 0.17;
            why = scene.comboing() ? "Keeps the combo" : "Pushes them back";
         }
         case CRIT -> {
            if (!scene.crits() || d > 3.4 || !scene.ground()) {
               return null;
            }

            usual = running ? 0.44 : d < 3.0 ? 0.84 : 0.72;
            ticks = Math.max(ticks, 9.0);
            // Up in the air nothing can be dodged, and a hit there throws far: only while their sword is still loading.
            risk = scene.theirTicks() >= ticks - 1.0 ? 0.24 : scene.comboed() ? 0.66 : 0.50;
            kick = 0.05;
            damage = scene.crit();
            why = "Strongest hit";
         }
         case PCRIT -> {
            if (!scene.crits() || scene.ground() || ticks > 8.0) {
               return null;
            }

            usual = 0.80;
            risk = 0.24;
            kick = 0.05;
            damage = scene.crit();
            why = "Their push becomes a crit";
         }
         case UPPERCUT -> {
            if (!scene.uppercuts() || d < 2.7 || d > 5.0) {
               return null;
            }

            usual = running ? 0.78 : 0.58;
            risk = 0.36;
            kick = 0.20 + (scene.theirJumpResets() >= 2 ? 0.07 : 0.0);
            ticks = Math.max(ticks, 3.0);
            why = running ? "Catches them running" : "Throws them up";
         }
         case FALL_SPRINT -> {
            if (!scene.uppercuts() || d < 3.2 || d > 5.0) {
               return null;
            }

            usual = 0.56;
            risk = 0.34;
            kick = 0.19;
            ticks = Math.max(ticks, 8.0);
            why = "Lands on them from a jump";
         }
         case HIT_SELECT -> {
            if (!scene.comboed()) {
               return null;
            }

            usual = 0.80;
            risk = 0.24;
            kick = 0.16;
            why = "Hits while they recharge";
         }
         case DEFLECT -> {
            if (!scene.theirCrit() || d > 4.2) {
               return null;
            }

            usual = 0.76;
            risk = 0.18;
            kick = 0.18;
            why = "Stops their crit";
         }
         default -> {
            // The sideways sweep has less push than a sprint hit and no more damage; it never wins.
            return null;
         }
      }

      if (scene.theirTicks() > ticks + 2.0) {
         // Their sword is not ready before his: nothing comes back.
         risk *= 0.45;
      }

      double lands = this.chance(move, usual);
      double hit = scene.myHit() * this.myPower * damage;
      double share = Math.min(1.0, hit / Math.max(0.1, scene.theirHealth()));
      double back = Math.min(1.0, scene.theirHit() * this.theirPower / Math.max(0.1, scene.myHealth()));
      double value = strike * lands * share + push * lands * kick - guard * risk * back - 0.012 * scene.ticksToCharge() - 0.030 * (ticks - scene.ticksToCharge());
      if (hit >= scene.theirHealth()) {
         // Enough to end it: whatever lands soonest and surest.
         value += 1.3 * lands - 0.05 * ticks;
         why = "Finishes them";
      }

      return new Choice(move, value, why);
   }
}
