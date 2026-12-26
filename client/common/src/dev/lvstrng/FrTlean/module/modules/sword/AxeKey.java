package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_3966;

/** The Shield Macro for sword fights. The one of the crystal section works on its own, this one only when its key is pressed: axe, one hit, back. */
public final class AxeKey extends Module implements TickListener, ButtonListener {
   /** Ticks it waits for the crosshair to be on a player. */
   private static final int PATIENCE = 10;
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), -1, false)
      .setDescription(EncryptedString.of("Each press takes your axe, hits the player you look at once and goes back to your slot"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 10.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between taking the axe and the hit, and before going back. 1 tick = 50ms"));
   private final BooleanSetting onlyShields = new BooleanSetting(EncryptedString.of("Only Shields"), false)
      .setDescription(EncryptedString.of("Only hits while the player blocks with his shield. Off: hits him either way"));
   private final SlotTrip trip = new SlotTrip();
   private volatile boolean wanted;
   private boolean active;
   private boolean done;
   private int clock;
   private int waited;

   public AxeKey() {
      super(
         EncryptedString.of("Shield Macro"),
         EncryptedString.of("Press the Activate Key: it takes your axe, hits the player you look at and goes back to your slot"),
         -1,
         Category.SWORD
      );
      this.addSettings(new Setting[]{this.activateKey, this.delay, this.onlyShields});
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
      this.active = false;
      this.done = false;
      this.wanted = false;
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (!Press.synthetic && event.action == 1 && event.button >= 0 && event.button == this.activateKey.getKey() && this.mc.field_1755 == null) {
         this.wanted = true;
      }
   }

   private class_1657 target() {
      return this.mc.field_1765 instanceof class_3966 hit
            && hit.method_17782() instanceof class_1657 player
            && player.method_5805()
            && !FrTlean.INSTANCE.getFriendManager().isFriend(player)
            && (!this.onlyShields.getValue() || player.method_6039())
         ? player
         : null;
   }

   @Override
   public void onTick() {
      if (this.mc.field_1724 == null || this.mc.field_1687 == null || this.mc.field_1755 != null || !this.mc.field_1724.method_5805()) {
         this.stop();
         return;
      }

      boolean pressed = this.wanted;
      this.wanted = false;
      if (this.trip.interrupted()) {
         this.stop();
      }

      if (!this.active) {
         if (!pressed || this.trip.blocked()) {
            return;
         }

         int slot = SlotTrip.find(stack -> stack.method_7909() instanceof class_1743);
         if (slot < 0) {
            Look.say("Shield Macro", "no axe in your hotbar");
            return;
         }

         boolean there = this.mc.field_1724.method_6047().method_7909() instanceof class_1743;
         this.trip.to(slot);
         this.active = true;
         this.done = false;
         this.waited = 0;
         this.clock = there ? 0 : this.delay.getValueInt();
      } else if (this.clock > 0) {
         this.clock--;
      }

      if (this.clock > 0) {
         return;
      }

      if (this.done) {
         this.stop();
         return;
      }

      this.mc.field_1773.method_3190(1.0F);
      class_1657 target = this.target();
      if (target != null) {
         MouseSimulation.mouseClick(0);
         WorldUtils.hitEntity(target, true);
         this.done = true;
         this.clock = Math.max(1, this.delay.getValueInt());
      } else if (++this.waited > PATIENCE) {
         this.stop();
      }
   }
}
