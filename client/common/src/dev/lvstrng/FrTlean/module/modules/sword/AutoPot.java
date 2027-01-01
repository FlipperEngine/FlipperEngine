package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import net.minecraft.class_746;

/** Looks down, throws healing potions under the player, and gives him his view and his slot back. */
public final class AutoPot extends Module implements TickListener, HudListener, ButtonListener {
   private static final float DOWN = 86.0F;
   private static final float STEEP = 70.0F;
   /** Ticks after which it gives up, whatever is in the way. */
   private static final int LONGEST = 25;
   private static AutoPot busy;
   private final NumberSetting health = new NumberSetting(EncryptedString.of("Health"), 0.0, 19.0, 10.0, 1.0)
      .setDescription(EncryptedString.of("Throws on its own at this health (2 = one heart). 0 = only with the key"));
   private final NumberSetting most = new NumberSetting(EncryptedString.of("Max Potions"), 1.0, 5.0, 2.0, 1.0)
      .setDescription(EncryptedString.of("The most potions in one go. It throws no more than you need"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 1.0, 40.0, 8.0, 1.0)
      .setDescription(EncryptedString.of("Ticks after a throw before it looks at your health again. 20 = one second"));
   private final KeybindSetting throwKey = new KeybindSetting(EncryptedString.of("Throw Key"), -1, false)
      .setDescription(EncryptedString.of("Throws one potion, whatever your health"));
   private final SlotTrip trip = new SlotTrip();
   private volatile boolean wanted;
   /** Potions still to throw; -1 on the way back up, 0 at rest. */
   private int left;
   private int age;
   private int pause;
   private float home;
   private long lastNanos;

   public AutoPot() {
      super(EncryptedString.of("Auto Pot"), EncryptedString.of("Throws healing potions under you when you are low, then goes back to your sword"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.health, this.most, this.delay, this.throwKey});
   }

   /** Whether the view belongs to a potion right now, so an aim assist has to wait. */
   public static boolean looksDown() {
      return busy != null;
   }

   @Override
   public void onEnable() {
      this.stop();
      this.pause = 0;
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(ButtonListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(HudListener.class, this);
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
      this.left = 0;
      this.wanted = false;
      if (busy == this) {
         busy = null;
      }
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (!Press.synthetic && event.action == 1 && event.button >= 0 && event.button == this.throwKey.getKey() && this.mc.field_1755 == null) {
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
      if (this.pause > 0) {
         this.pause--;
      }

      if (this.left == 0) {
         boolean low = this.pause == 0 && me.method_6032() <= this.health.getValue();
         if (pressed || low) {
            this.begin(me, pressed);
         }

         return;
      }

      if (++this.age > LONGEST || this.trip.interrupted()) {
         this.stop();
         return;
      }

      if (this.left < 0) {
         if (Math.abs(me.method_36455() - this.home) < 1.0F) {
            this.stop();
         }

         return;
      }

      if (!CombatsBot.heals(me.method_6047())) {
         int slot = SlotTrip.find(CombatsBot::heals);
         if (slot < 0) {
            this.rise();
         } else {
            this.trip.to(slot);
         }

         return;
      }

      if (me.method_36455() > STEEP) {
         Look.useItem();
         this.pause = this.delay.getValueInt();
         if (--this.left == 0) {
            this.rise();
         }
      }
   }

   private void begin(class_746 me, boolean one) {
      int slot = SlotTrip.find(CombatsBot::heals);
      if (slot < 0 || this.trip.blocked() || me.method_6115()) {
         return;
      }

      float missing = me.method_6063() - me.method_6032();
      int each = CombatsBot.healing(me.method_31548().method_5438(slot));
      this.left = one ? 1 : Math.max(1, Math.min(this.most.getValueInt(), (int)Math.ceil(missing / each - 0.35F)));
      this.age = 0;
      this.home = me.method_36455();
      busy = this;
      this.trip.to(slot);
   }

   /** Back to the weapon at once, the view follows. */
   private void rise() {
      this.trip.back();
      this.left = -1;
      this.age = 0;
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      long time = System.nanoTime();
      float delta = Math.min(0.05F, (time - this.lastNanos) / 1.0E9F);
      this.lastNanos = time;
      class_746 me = this.mc.field_1724;
      if (me != null && this.left != 0) {
         float off = (this.left > 0 ? DOWN : this.home) - me.method_36455();
         float turn = off * (1.0F - (float)Math.exp(-24.0F * delta));
         me.method_36457(me.method_36455() + (Math.abs(off) < 0.3F ? off : turn));
      }
   }
}
