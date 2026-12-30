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
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import flipperv2.rt.Mc;
import net.minecraft.class_746;

/**
 * One key: spear, jab, and back. The Lunge of the spear throws the player forward while the weapon he fights with is out of his hand for a tick.
 *
 * <p>The game asks for a full attack bar before a jab, and it still counts the bar of the item that was in the hand before. So the jab goes out in the same
 * tick as the change, and not after the slow bar of the spear.
 */
public final class LungeSwap extends Module implements TickListener, ButtonListener {
   /** Ticks a press waits for the attack bar. A mace needs 34. */
   private static final int PATIENCE = 40;
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), -1, false)
      .setDescription(EncryptedString.of("Each press lunges once, to where you look. Without a spear on you the key does nothing"));
   private final NumberSetting back = new NumberSetting(EncryptedString.of("Back After"), 1.0, 10.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("Ticks the spear stays in your hand. 1 tick = 50ms"));
   private final NumberSetting handSlot = new NumberSetting(EncryptedString.of("Hand Slot"), 0.0, 9.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("0 = off. Otherwise the slot it lunges from: it takes that slot's weapon first, lunges with the spear, and comes straight back to it"));
   private final SlotTrip trip = new SlotTrip();
   private volatile boolean wanted;
   private int waiting;
   private int clock;

   public LungeSwap() {
      super(
         EncryptedString.of("Lunge Swap"),
         EncryptedString.of("Press the Activate Key: it takes your spear, lunges forward and is back on your weapon at once"),
         -1,
         Category.SPEAR_MACE
      );
      this.addSettings(new Setting[]{this.activateKey, this.back, this.handSlot});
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
      this.waiting = 0;
      this.clock = 0;
      this.wanted = false;
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (!Press.synthetic && event.action == 1 && event.button >= 0 && event.button == this.activateKey.getKey() && this.mc.field_1755 == null
         && Have.any(stack -> Mc.lunge(stack) > 0)) {
         this.wanted = true;
      }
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

      if (this.clock > 0) {
         if (--this.clock == 0) {
            this.trip.back();
         }

         return;
      }

      if (pressed) {
         this.waiting = PATIENCE;
      }

      if (this.waiting == 0 || this.trip.blocked()) {
         return;
      }

      this.waiting--;
      int hand = this.handSlot.getValueInt();
      if (hand > 0 && Mc.slot(me.method_31548()) != hand - 1) {
         // Hold the chosen weapon first, so the bar we wait for is its own and the lunge comes straight back to it.
         InventoryUtils.setInvSlot(hand - 1);
         return;
      }

      if (me.method_6115() || me.method_7261(0.0F) < 1.0F) {
         return;
      }

      this.waiting = 0;
      int slot = SlotTrip.find(stack -> Mc.lunge(stack) > 0);
      if (slot < 0) {
         Look.say("Lunge Swap", "no spear with Lunge in your hotbar");
      } else if (me.method_7344().method_7586() <= 6 && !me.method_31549().field_7477) {
         Look.say("Lunge Swap", "you are too hungry to lunge");
      } else {
         this.trip.to(slot);
         MouseSimulation.mouseClick(0);
         Mc.jab(me);
         this.clock = this.back.getValueInt();
      }
   }
}
