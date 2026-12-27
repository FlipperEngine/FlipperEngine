package dev.lvstrng.FrTlean.module.modules.misc;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.sword.SwordTriggerBot;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.HitTap;
import net.minecraft.class_304;

/** Holds the sprint key while the player walks forward. When he may sprint stays up to the game: not while hungry, sneaking or eating. */
public final class Sprint extends Module implements TickListener {
   private boolean holding;

   public Sprint() {
      super(EncryptedString.of("Sprint"), EncryptedString.of("You always sprint when you walk forward, without holding the sprint key"), -1, Category.MISC);
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.letGo();
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.field_1724 == null || this.mc.field_1755 != null) {
         // The game itself lets go of every key when a screen opens.
         this.holding = false;
      } else if (SwordTriggerBot.walks()) {
         // It walks for a crit and presses the key again by itself.
         this.holding = false;
      } else if (this.mc.field_1690.field_1894.method_1434()) {
         class_304 key = this.mc.field_1690.field_1867;
         if (!key.method_1434()) {
            key.method_23481(true);
            this.holding = true;
         }
      } else {
         this.letGo();
      }
   }

   private void letGo() {
      if (!this.holding) {
         return;
      }

      this.holding = false;
      class_304 key = this.mc.field_1690.field_1867;
      if (!HitTap.physical(key)) {
         key.method_23481(false);
         if (key.method_1434()) {
            // Sprint is set to toggle, there only another press lets go of it.
            key.method_23481(true);
         }
      }
   }
}
