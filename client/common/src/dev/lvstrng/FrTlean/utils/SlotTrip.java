package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Mc;
import java.util.function.Predicate;
import net.minecraft.class_1799;

/**
 * A short visit to another hotbar slot, with the way back. Only one module travels at a time, so two of them never take each other's slot for the
 * player's own. Once the player picks a slot himself, he stays there.
 */
public final class SlotTrip {
   private static SlotTrip travelling;
   private int home = -1;
   private int changes;

   /** Whether another module is away right now. */
   public boolean blocked() {
      return travelling != null && travelling != this;
   }

   public void to(int slot) {
      this.to(slot, Mc.slot(FrTlean.mc.field_1724.method_31548()));
   }

   /** @param home the slot the journey ends on, which may be another one than it started from */
   public void to(int slot, int home) {
      if (this.home < 0) {
         this.home = home;
         this.changes = SlotGuard.changes();
         travelling = this;
      }

      InventoryUtils.setInvSlot(slot);
   }

   /** The player took another slot himself while the module was away. */
   public boolean interrupted() {
      return this.home >= 0 && this.changes != SlotGuard.changes();
   }

   public void back() {
      if (this.home >= 0 && !this.interrupted() && FrTlean.mc.field_1724 != null) {
         InventoryUtils.setInvSlot(this.home);
      }

      this.home = -1;
      if (travelling == this) {
         travelling = null;
      }
   }

   /** The journey ends where it is: nobody goes home. */
   public void stay() {
      this.home = -1;
      if (travelling == this) {
         travelling = null;
      }
   }

   /** The first hotbar slot that fits, beginning with the one in the hand. -1 if there is none. */
   public static int find(Predicate<class_1799> wanted) {
      int now = Mc.slot(FrTlean.mc.field_1724.method_31548());

      for (int i = 0; i < 9; i++) {
         int slot = (now + i) % 9;
         if (wanted.test(FrTlean.mc.field_1724.method_31548().method_5438(slot))) {
            return slot;
         }
      }

      return -1;
   }
}
