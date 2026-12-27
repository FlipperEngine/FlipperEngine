package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.HitTap;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import flipperv2.rt.Bridge;
import flipperv2.rt.Mc;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1671;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_304;
import net.minecraft.class_746;
import net.minecraft.class_9284;

/** While the player wears an elytra: a jump opens it, the strongest firework pushes him, and a new one follows when the last has burnt out. */
public final class AutoElytra extends Module implements TickListener {
   private static final MethodHandle SHOOTER = Bridge.mh(
      AutoElytra.class, 0, "net/minecraft/class_1671", "field_7616", "Lnet/minecraft/class_1309;", "(Lnet/minecraft/class_1671;)Lnet/minecraft/class_1309;"
   );
   /** Ticks in the air before the second jump press that opens the wings. */
   private static final int RISE = 3;
   private static final int TRIES = 3;
   private final BooleanSetting open = new BooleanSetting(EncryptedString.of("Open On Jump"), true)
      .setDescription(EncryptedString.of("You jump, and it opens the elytra for you"));
   private final BooleanSetting again = new BooleanSetting(EncryptedString.of("Keep Flying"), true)
      .setDescription(EncryptedString.of("Uses the next firework as soon as the last one has burnt out. Hold sneak to pause"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 10.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between taking the firework and using it, and before going back to your slot. 1 tick = 50ms"));
   private final BooleanSetting home = new BooleanSetting(EncryptedString.of("Back To Your Slot"), true)
      .setDescription(EncryptedString.of("On: after the firework it goes back to the slot you had before. Off: the firework stays in your hand"));
   private final SlotTrip trip = new SlotTrip();
   private boolean rose;
   private int airborne;
   private int press;
   private int tries;
   private boolean fired;
   private boolean seen;
   private int since;
   private int burns;
   private AutoElytra.Step step = AutoElytra.Step.IDLE;
   private int clock;
   private boolean told;

   public AutoElytra() {
      super(
         EncryptedString.of("Auto Elytra"),
         EncryptedString.of("Wear an elytra and jump: it opens it, uses your strongest firework, goes back to your slot, and again when that has burnt out"),
         -1,
         Category.SWORD
      );
      this.addSettings(new Setting[]{this.open, this.again, this.delay, this.home});
   }

   @Override
   public void onEnable() {
      this.reset();
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.reset();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.reset();
   }

   private void reset() {
      if (this.press != 0) {
         this.letGo();
      }

      this.goBack();
      this.step = AutoElytra.Step.IDLE;
      this.rose = false;
      this.airborne = 0;
      this.tries = 0;
      this.fired = false;
      this.seen = false;
      this.since = 0;
      this.told = false;
   }

   private void goBack() {
      if (this.home.getValue()) {
         this.trip.back();
      } else {
         this.trip.stay();
      }
   }

   private void letGo() {
      this.press = 0;
      class_304 jump = this.mc.field_1690.field_1903;
      jump.method_23481(HitTap.physical(jump));
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null
         || this.mc.field_1687 == null
         || this.mc.field_1755 != null
         || !me.method_5805()
         || !me.method_6118(class_1304.field_6174).method_31574(class_1802.field_8833)) {
         this.reset();
         return;
      }

      if (this.trip.interrupted()) {
         this.goBack();
         this.step = AutoElytra.Step.IDLE;
      }

      if (me.method_6128()) {
         if (this.press != 0) {
            this.letGo();
         }

         this.fly(me);
      } else {
         if (this.fired || this.step != AutoElytra.Step.IDLE) {
            // Landed.
            this.reset();
         }

         this.lift(me);
      }
   }

   private void lift(class_746 me) {
      if (me.method_24828() || me.method_5799() || me.method_5765() || me.method_31549().field_7478) {
         if (this.press != 0) {
            this.letGo();
         }

         this.rose = false;
         this.airborne = 0;
         this.tries = 0;
         return;
      }

      this.airborne++;
      class_304 jump = this.mc.field_1690.field_1903;
      if (this.airborne == 1) {
         this.rose = me.method_18798().field_1351 > 0.0 && jump.method_1434();
      }

      if (this.press == 1) {
         // Up last tick, so this counts as a new press.
         jump.method_23481(true);
         this.press = 2;
      } else if (this.press == 2) {
         this.letGo();
      } else if (this.open.getValue() && this.rose && this.airborne >= RISE + this.tries * 5 && this.tries < TRIES) {
         this.tries++;
         jump.method_23481(false);
         this.press = 1;
      }
   }

   private void fly(class_746 me) {
      this.since++;
      if (this.clock > 0) {
         this.clock--;
      }

      if (this.step != AutoElytra.Step.IDLE) {
         if (this.clock > 0) {
            return;
         }

         if (this.step == AutoElytra.Step.RETURN) {
            this.goBack();
            this.step = AutoElytra.Step.IDLE;
            return;
         }

         class_1799 rocket = me.method_6047();
         if (power(rocket) < 0) {
            this.goBack();
            this.step = AutoElytra.Step.IDLE;
            return;
         }

         this.burns = 10 * (power(rocket) + 1) + 12;
         Look.useItem();
         this.fired = true;
         this.seen = false;
         this.since = 0;
         this.step = AutoElytra.Step.RETURN;
         this.clock = Math.max(1, this.delay.getValueInt());
         return;
      }

      if (this.fired) {
         boolean burning = this.pushed(me);
         this.seen |= burning;
         // Never seen: the server is slow or keeps it to itself, then the longest it can burn has to do.
         if (burning || !this.again.getValue() || !this.seen && this.since < this.burns) {
            return;
         }
      }

      if (me.method_5715() || me.method_6115() || this.trip.blocked()) {
         return;
      }

      int slot = strongest(me);
      if (slot < 0) {
         if (!this.told) {
            this.told = true;
            Look.say("Auto Elytra", "no firework without an explosion in your hotbar");
         }

         return;
      }

      this.trip.to(slot);
      this.step = AutoElytra.Step.USE;
      this.clock = this.delay.getValueInt();
   }

   private boolean pushed(class_746 me) {
      for (class_1297 entity : this.mc.field_1687.method_18112()) {
         if (entity instanceof class_1671 rocket && !rocket.method_31481() && shooter(rocket) == me) {
            return true;
         }
      }

      return false;
   }

   private static class_1309 shooter(class_1671 rocket) {
      try {
         return (class_1309)SHOOTER.invokeExact(rocket);
      } catch (Throwable e) {
         return null;
      }
   }

   /** How long a firework burns, or -1 for anything else. One with a star would hurt whoever flies with it. */
   private static int power(class_1799 stack) {
      if (!stack.method_31574(class_1802.field_8639)) {
         return -1;
      }

      class_9284 made = Mc.fireworks(stack);
      if (made == null) {
         return 1;
      }

      return made.comp_2392().isEmpty() ? made.comp_2391() : -1;
   }

   private static int strongest(class_746 me) {
      int best = -1;
      int most = -1;

      for (int slot = 0; slot < 9; slot++) {
         int power = power(me.method_31548().method_5438(slot));
         if (power > most) {
            most = power;
            best = slot;
         }
      }

      return best;
   }

   private enum Step {
      IDLE,
      USE,
      RETURN;
   }
}
