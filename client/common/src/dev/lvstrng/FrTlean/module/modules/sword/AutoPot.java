package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import net.minecraft.class_746;

/** The auto pot of Argon. */
public final class AutoPot extends Module implements TickListener {
   private static final float DOWN = 90.0F;
   private static AutoPot busy;
   private final NumberSetting minHealth = new NumberSetting(EncryptedString.of("Min Health"), 1.0, 20.0, 10.0, 1.0)
      .setDescription(EncryptedString.of("Throws at this health or below (2 = one heart)"));
   private final NumberSetting switchDelay = new NumberSetting(EncryptedString.of("Switch Delay"), 0.0, 10.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("Ticks before it changes to the potion"));
   private final NumberSetting throwDelay = new NumberSetting(EncryptedString.of("Throw Delay"), 0.0, 10.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("Ticks before it throws the potion in its hand"));
   private final BooleanSetting goToPrevSlot = new BooleanSetting(EncryptedString.of("Switch Back"), true)
      .setDescription(EncryptedString.of("Goes back to the slot you had"));
   private final BooleanSetting lookDown = new BooleanSetting(EncryptedString.of("Look Down"), true)
      .setDescription(EncryptedString.of("Looks at your feet for the throw, so the potion hits you"));
   private final SlotTrip trip = new SlotTrip();
   private int switchClock;
   private int throwClock;
   private int landing;
   private float prevPitch = Float.NaN;
   private boolean lowered;

   public AutoPot() {
      super(EncryptedString.of("Auto Pot"), EncryptedString.of("Automatically throws health potions when low on health"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.minHealth, this.switchDelay, this.throwDelay, this.goToPrevSlot, this.lookDown});
   }

   /** Whether the view belongs to a potion right now, so an aim assist has to wait. */
   public static boolean looksDown() {
      return busy != null;
   }

   @Override
   public void onEnable() {
      this.stop();
      this.landing = 0;
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.stop();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.stop();
   }

   private void stop() {
      this.switchClock = 0;
      this.throwClock = 0;
      if (this.goToPrevSlot.getValue()) {
         this.trip.back();
      } else {
         this.trip.stay();
      }

      if (this.lowered && this.mc.field_1724 != null) {
         this.mc.field_1724.method_36457(this.prevPitch);
      }

      this.lowered = false;
      if (busy == this) {
         busy = null;
      }
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1755 != null || !me.method_5805()) {
         this.stop();
         return;
      }

      if (this.landing > 0) {
         // The health of the last one is still on its way: another one now would be wasted.
         if (--this.landing == 0 && me.method_6032() > this.minHealth.getValue()) {
            this.stop();
         }

         return;
      }

      int slot = me.method_6032() <= this.minHealth.getValue() && !me.method_6115() ? SlotTrip.find(CombatsBot::heals) : -1;
      if (slot < 0 || this.trip.blocked() || this.trip.interrupted()) {
         this.stop();
         return;
      }

      if (!CombatsBot.heals(me.method_6047())) {
         if (this.switchClock++ < this.switchDelay.getValueInt()) {
            return;
         }

         this.trip.to(slot);
         this.switchClock = 0;
      }

      busy = this;
      if (this.lookDown.getValue() && !this.lowered) {
         this.prevPitch = me.method_36455();
         this.lowered = true;
      }

      if (this.lowered) {
         me.method_36457(DOWN);
      }

      if (this.throwClock++ >= this.throwDelay.getValueInt()) {
         Look.useItem();
         this.throwClock = 0;
         this.landing = 3;
      }
   }
}
