package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.combat.AutoInventoryTotem;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Have;
import flipperv2.rt.Mc;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.class_1802;

/** Knows the kit by what the player carries, and turns off the modules that belong to the other two. What it turned off comes back together with its own kit. */
public final class KitDetect extends Module implements TickListener {
   /** Ticks a new kit has to stay before anything changes: items being moved around are no new kit. */
   private static final int SURE = 15;
   private final Set<Module> resting = Collections.newSetFromMap(new IdentityHashMap<>());
   private Category kit;
   private Category next;
   private int seen;

   public KitDetect() {
      super(
         EncryptedString.of("Kit Detect"),
         EncryptedString.of("Knows your kit: Crystal, Sword or SpearMace, and turns off the modules of the other two. They come back on with their own kit. Auto Inv Totem stays"),
         -1,
         Category.CLIENT
      );
   }

   @Override
   public void onEnable() {
      this.again();
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   /** Looks at the kit as if it was new. After other settings were loaded, for example. */
   public void again() {
      this.kit = null;
      this.next = null;
      this.seen = 0;
   }

   @Override
   public void onTick() {
      if (this.mc.field_1724 == null) {
         this.again();
         return;
      }

      // Whatever the player turned on by himself is his own choice from then on.
      this.resting.removeIf(Module::isEnabled);
      Category found = this.look();
      if (found == null || found == this.kit) {
         this.seen = 0;
      } else if (found != this.next) {
         this.next = found;
         this.seen = 1;
      } else if (++this.seen >= SURE) {
         this.kit = found;
         this.seen = 0;
         this.change();
      }
   }

   private Category look() {
      if (Have.item(class_1802.field_8301) || Have.item(class_1802.field_23141)) {
         return Category.COMBAT;
      }

      // The last crystal is used up, the kit is still the same.
      if (this.kit == Category.COMBAT && (Have.item(class_1802.field_8281) || Have.item(class_1802.field_8801))) {
         return Category.COMBAT;
      }

      if (Have.any(stack -> stack.method_31574(class_1802.field_49814) || Mc.spear(stack))) {
         return Category.SPEAR_MACE;
      }

      return Have.any(stack -> Mc.isSword(stack.method_7909())) ? Category.SWORD : null;
   }

   private boolean foreign(Module module) {
      Category category = module.getCategory();
      return category != this.kit && (category == Category.COMBAT || category == Category.SWORD || category == Category.SPEAR_MACE) && !(module instanceof AutoInventoryTotem);
   }

   private void change() {
      // Twice, because Sword Bot turns those it had paused back on when it goes off.
      for (int round = 0; round < 2; round++) {
         for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
            if (this.foreign(module) && module.isEnabled()) {
               module.setEnabled(false);
               this.resting.add(module);
            }
         }
      }

      for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
         if (module.getCategory() == this.kit && this.resting.remove(module) && !module.isEnabled()) {
            module.setEnabled(true);
         }
      }
   }
}
