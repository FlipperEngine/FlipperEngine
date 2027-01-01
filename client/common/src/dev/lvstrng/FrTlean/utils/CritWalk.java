package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import net.minecraft.class_1294;
import net.minecraft.class_304;
import net.minecraft.class_746;

/** The server gives no crit to somebody who sprints, and hears of the change one tick later. This walks for that moment and sprints again after the hit. */
public final class CritWalk {
   private static CritWalk walker;
   private boolean sticky;
   private int since;

   /** Whether somebody is kept from sprinting right now, for a crit. */
   public static boolean walks() {
      return walker != null;
   }

   /** In the air in a way that ends in a fall. */
   public static boolean canCrit(class_746 me) {
      return !me.method_24828()
         && !me.method_6128()
         && !me.method_6101()
         && !me.method_5799()
         && !me.method_5771()
         && !me.method_5765()
         && !me.method_31549().field_7479
         && !me.method_6059(class_1294.field_5919)
         && !me.method_6059(class_1294.field_5906)
         && !me.method_6059(class_1294.field_5902);
   }

   public void walk(class_746 me) {
      if (walker != this) {
         this.since = me.field_6012;
      }

      walker = this;
      me.method_5728(false);
      class_304 key = FrTlean.mc.field_1690.field_1867;
      if (key.method_1434()) {
         key.method_23481(false);
         if (key.method_1434()) {
            // Sprint is set to toggle, there only another press lets go of it.
            key.method_23481(true);
            this.sticky = true;
         }
      }
   }

   /** Whether the server knows of it by now. */
   public boolean known(class_746 me) {
      return walker != this || me.field_6012 > this.since;
   }

   public void sprintAgain() {
      if (walker == this) {
         walker = null;
         class_304 key = FrTlean.mc.field_1690.field_1867;
         if (!this.sticky) {
            key.method_23481(HitTap.physical(key));
         } else if (!key.method_1434()) {
            key.method_23481(true);
         }

         this.sticky = false;
         if (FrTlean.mc.field_1724 != null && FrTlean.mc.field_1690.field_1894.method_1434() && !FrTlean.mc.field_1724.method_6115()) {
            FrTlean.mc.field_1724.method_5728(true);
         }
      }
   }
}
