package dev.lvstrng.FrTlean.module.modules.spear;

import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import flipperv2.rt.Mc;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_746;

/**
 * A pearl straight up and a wind charge right behind it: the charge catches the slower pearl, and the player stands high in the air at once.
 * The pearl loses speed and sinks on its way, so a charge thrown along the same look goes past it. This one is thrown at the point where both meet.
 * When he looks anywhere else, down at the ground for example, a pearl would only carry him away: then the wind charge goes alone.
 */
public final class PearlCatch extends Module implements TickListener, ButtonListener {
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), -1, false)
      .setDescription(EncryptedString.of("Look up and press it: pearl, wind charge, and back to your slot. Look at the ground and press it: only a wind charge, which throws you up"));
   private final NumberSetting gap = new NumberSetting(EncryptedString.of("Gap"), 1.0, 10.0, 2.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between the pearl and the wind charge. More = they meet higher up, but miss each other more often"));
   private final NumberSetting steep = new NumberSetting(EncryptedString.of("Look Up"), 45.0, 90.0, 80.0, 1.0)
      .setDescription(EncryptedString.of("How steep you have to look up for the pearl, 90 = straight up. Lower than this only the wind charge flies. Your view never turns"));
   /** Blocks a tick, for the pearl and for the wind charge. */
   private static final double THROW = 1.5;
   /** Ticks after which they are too high to meet. */
   private static final int FAR = 80;
   private final SlotTrip trip = new SlotTrip();
   private volatile boolean wanted;
   private int step;
   private int clock;
   /** Where the pearl was thrown from, and how fast it left. */
   private class_243 from;
   private class_243 speed;

   public PearlCatch() {
      super(
         EncryptedString.of("Pearl Catch"),
         EncryptedString.of("Look up and press the Activate Key: it throws a pearl and a wind charge after it, and you are high in the air. At the ground: only a wind charge. Rests while there is no mace on you"),
         -1,
         Category.SPEAR_MACE
      );
      this.addSettings(new Setting[]{this.activateKey, this.gap, this.steep});
   }

   @Override
   public void onEnable() {
      this.stop();
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ButtonListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ButtonListener.class, this);
      this.stop();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.stop();
   }

   private void stop() {
      this.trip.back();
      this.step = 0;
      this.clock = 0;
      this.wanted = false;
   }

   private void stop(String why) {
      this.stop();
      Look.say("Pearl Catch", why);
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (!Press.synthetic && event.action == 1 && event.button >= 0 && event.button == this.activateKey.getKey() && this.mc.field_1755 == null
         && Have.item(class_1802.field_49814)) {
         this.wanted = true;
      }
   }

   private static int slotOf(class_1792 item) {
      return SlotTrip.find(stack -> stack.method_31574(item));
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1687 == null || this.mc.field_1755 != null || !me.method_5805()) {
         this.stop();
         return;
      }

      boolean pressed = this.wanted;
      this.wanted = false;
      if (this.trip.interrupted()) {
         this.stop();
      }

      if (this.step == 0) {
         if (pressed && !this.trip.blocked()) {
            this.begin(me);
         }

         return;
      }

      if (--this.clock > 0) {
         return;
      }

      if (this.step == 1) {
         int slot = slotOf(class_1802.field_49098);
         if (slot < 0) {
            this.stop();
            return;
         }

         this.trip.to(slot);
         this.meet(me);
         this.step = 2;
         this.clock = 1;
      } else {
         this.stop();
      }
   }

   /** What the server adds to everything he throws: his own way of the last tick. */
   private static class_243 drift(class_746 me) {
      return new class_243(me.method_23317() - me.field_6014, me.method_24828() ? 0.0 : me.method_23318() - me.field_6036, me.method_23321() - me.field_5969);
   }

   /** Throws the wind charge at the place where it meets the pearl. */
   private void meet(class_746 me) {
      class_243 way = aim(this.from, this.speed, this.gap.getValueInt(), me.method_33571(), drift(me), Mc.hasSpears());
      float yaw = me.method_36454();
      float pitch = me.method_36455();
      if (way != null) {
         if (Math.hypot(way.field_1352, way.field_1350) > 1.0E-3) {
            me.method_36456((float)Math.toDegrees(Math.atan2(way.field_1350, way.field_1352)) - 90.0F);
         }

         me.method_36457((float)-Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, way.field_1351)))));
      }

      Look.useItem();
      me.method_36456(yaw);
      me.method_36457(pitch);
   }

   /**
    * The direction in which a wind charge, which flies straight and keeps its speed, catches a pearl that was thrown some ticks before.
    *
    * @param newer whether the pearl slows down before it moves, as in the newer version, and not after
    * @return null if it never gets there
    */
   static class_243 aim(class_243 pearl, class_243 speed, int ahead, class_243 eyes, class_243 drift, boolean newer) {
      class_243 before = null;
      double farBefore = 0.0;

      for (int tick = 1; tick <= ahead + FAR; tick++) {
         class_243 slower = newer
            ? speed.method_1031(0.0, -0.03, 0.0).method_1021(0.99)
            : speed.method_1021(0.99).method_1031(0.0, -0.03, 0.0);
         pearl = pearl.method_1019(newer ? slower : speed);
         speed = slower;
         int flown = tick - ahead;
         if (flown > 0) {
            class_243 need = pearl.method_1020(eyes).method_1021(1.0 / flown).method_1020(drift);
            double far = need.method_1033();
            if (far <= THROW) {
               // Somewhere in this tick
               double part = before == null ? 1.0 : (farBefore - THROW) / Math.max(1.0E-9, farBefore - far);
               return (before == null ? need : before.method_1019(need.method_1020(before).method_1021(part))).method_1029();
            }

            before = need;
            farBefore = far;
         }
      }

      return null;
   }

   private void begin(class_746 me) {
      boolean up = -me.method_36455() >= this.steep.getValue();
      int pearl = slotOf(class_1802.field_8634);
      int wind = slotOf(class_1802.field_49098);
      if (wind < 0 || up && pearl < 0) {
         this.stop(wind < 0 ? "no wind charge in your hotbar" : "no ender pearl in your hotbar");
      } else if (Mc.onCooldown(me, class_1802.field_49098) || up && Mc.onCooldown(me, class_1802.field_8634)) {
         this.stop(up ? "the pearl or the wind charge is not ready yet" : "the wind charge is not ready yet");
      } else if (up) {
         this.trip.to(pearl);
         this.from = me.method_33571().method_1031(0.0, -0.1, 0.0);
         this.speed = me.method_5828(1.0F).method_1021(THROW).method_1019(drift(me));
         Look.useItem();
         this.step = 1;
         this.clock = this.gap.getValueInt();
      } else {
         this.trip.to(wind);
         Look.useItem();
         this.step = 2;
         this.clock = 1;
      }
   }
}
