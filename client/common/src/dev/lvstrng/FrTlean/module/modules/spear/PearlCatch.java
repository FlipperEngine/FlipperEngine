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
import net.minecraft.class_746;

/** A pearl straight up and a wind charge right behind it: the charge catches the slower pearl, and the player stands high in the air at once. */
public final class PearlCatch extends Module implements TickListener, ButtonListener {
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), -1, false)
      .setDescription(EncryptedString.of("Look up and press it: pearl, wind charge, and back to your slot"));
   private final NumberSetting gap = new NumberSetting(EncryptedString.of("Gap"), 1.0, 10.0, 2.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between the pearl and the wind charge. More = they meet higher up, but miss each other more often"));
   private final NumberSetting steep = new NumberSetting(EncryptedString.of("Look Up"), 45.0, 90.0, 80.0, 1.0)
      .setDescription(EncryptedString.of("How steep you have to look up before it throws, 90 = straight up. It never turns your head"));
   private final SlotTrip trip = new SlotTrip();
   private volatile boolean wanted;
   private int step;
   private int clock;

   public PearlCatch() {
      super(
         EncryptedString.of("Pearl Catch"),
         EncryptedString.of("Look up and press the Activate Key: it throws a pearl and a wind charge after it, and you are high in the air. Rests while there is no mace on you"),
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
         Look.useItem();
         this.step = 2;
         this.clock = 1;
      } else {
         this.stop();
      }
   }

   private void begin(class_746 me) {
      int pearl = slotOf(class_1802.field_8634);
      if (pearl < 0 || slotOf(class_1802.field_49098) < 0) {
         this.stop(pearl < 0 ? "no ender pearl in your hotbar" : "no wind charge in your hotbar");
      } else if (Mc.onCooldown(me, class_1802.field_8634) || Mc.onCooldown(me, class_1802.field_49098)) {
         this.stop("the pearl or the wind charge is not ready yet");
      } else if (-me.method_36455() < this.steep.getValue()) {
         this.stop("look further up");
      } else {
         this.trip.to(pearl);
         Look.useItem();
         this.step = 1;
         this.clock = this.gap.getValueInt();
      }
   }
}
