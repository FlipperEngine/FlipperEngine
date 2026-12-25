package dev.lvstrng.FrTlean.utils;

import java.util.function.DoubleSupplier;

/** A delay in game ticks that keeps its decimals: 1.3 waits 1 tick most times and 2 ticks the rest, 1.3 on average. */
public final class TickDelay {
   private final DoubleSupplier ticks;
   private double carry = Math.random();
   private int left = -1;

   public TickDelay(DoubleSupplier ticks) {
      this.ticks = ticks;
   }

   /** The next delay in whole ticks. */
   public int next() {
      this.carry += Math.max(0.0, this.ticks.getAsDouble());
      int whole = (int)(this.carry + 1.0E-9);
      this.carry = Math.max(0.0, this.carry - whole);
      return whole;
   }

   /** Call once per tick: true once the delay is over, until {@link #reset}. */
   public boolean ready() {
      if (this.left < 0) {
         this.left = this.next();
      }

      if (this.left == 0) {
         return true;
      }

      this.left--;
      return false;
   }

   public void reset() {
      this.left = -1;
   }
}
