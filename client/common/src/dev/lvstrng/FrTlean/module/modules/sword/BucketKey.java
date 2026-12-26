package dev.lvstrng.FrTlean.module.modules.sword;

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
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotTrip;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_2402;
import net.minecraft.class_2680;
import net.minecraft.class_3610;
import net.minecraft.class_3611;
import net.minecraft.class_3612;
import net.minecraft.class_3959;
import net.minecraft.class_3965;

/**
 * One key press: takes the bucket, empties it exactly where the player looks, takes the fluid back and returns to his slot.
 *
 * <p>Both uses are only sent while the look, traced the way the game traces it, ends on the right block. If he looks away in between it waits for him.
 */
public final class BucketKey extends Module implements TickListener, ButtonListener {
   /** Ticks it waits for him to look back at the fluid before it leaves it there. */
   private static final int AWAY = 60;
   /** Ticks the server gets to show the fluid. */
   private static final int ANSWER = 15;
   private final BucketKey.Kind kind;
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), -1, false)
      .setDescription(EncryptedString.of("Each press empties the bucket exactly where you look and takes it back"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 10.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between changing the slot and using the bucket, and before going back. 1 tick = 50ms"));
   private final BooleanSetting takeBack = new BooleanSetting(EncryptedString.of("Take Back"), true)
      .setDescription(EncryptedString.of("Fills the bucket again from the same block. It never takes any other fluid"));
   private final NumberSetting stay = new NumberSetting(EncryptedString.of("Stay"), 1.0, 60.0, 4.0, 1.0)
      .setDescription(EncryptedString.of("Ticks the fluid stays before it is taken back. 20 = one second"));
   private final SlotTrip trip = new SlotTrip();
   private volatile boolean wanted;
   private BucketKey.Step step = BucketKey.Step.IDLE;
   private int clock;
   private int waited;
   private class_2338 poured;

   public BucketKey(BucketKey.Kind kind) {
      super(EncryptedString.of(kind.title), EncryptedString.of(kind.about), -1, Category.SWORD);
      this.kind = kind;
      this.addSettings(new Setting[]{this.activateKey, this.delay, this.takeBack, this.stay});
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
      this.step = BucketKey.Step.IDLE;
      this.wanted = false;
      this.poured = null;
   }

   private void stop(String why) {
      this.stop();
      Look.say(this.kind.title, why);
   }

   private void next(BucketKey.Step step, int ticks) {
      this.step = step;
      this.clock = ticks;
      this.waited = 0;
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (!Press.synthetic && event.action == 1 && event.button >= 0 && event.button == this.activateKey.getKey() && this.mc.field_1755 == null) {
         this.wanted = true;
      }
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

      if (this.step == BucketKey.Step.IDLE) {
         if (!pressed || !this.begin()) {
            return;
         }
      } else if (this.clock > 0) {
         this.clock--;
      }

      if (this.clock == 0) {
         switch (this.step) {
            case POUR -> this.pour();
            case SCOOP -> this.scoop();
            case RETURN -> this.stop();
            default -> {
            }
         }
      }
   }

   private boolean begin() {
      if (this.trip.blocked() || this.mc.field_1724.method_6115()) {
         return false;
      }

      int slot = SlotTrip.find(stack -> stack.method_31574(this.kind.bucket));
      if (slot < 0) {
         this.stop("no " + this.kind.fluidName + " bucket in your hotbar");
      } else if (this.kind == BucketKey.Kind.WATER && this.mc.field_1687.method_27983() == class_1937.field_25180) {
         this.stop("water dries up in the Nether");
      } else if (this.target() == null) {
         this.stop("look at a block in reach");
      } else {
         boolean there = this.mc.field_1724.method_6047().method_31574(this.kind.bucket);
         this.trip.to(slot);
         this.next(BucketKey.Step.POUR, there ? 0 : this.delay.getValueInt());
         return true;
      }

      return false;
   }

   /** The place the fluid would go to if the bucket were used now, or null if it would go nowhere good. */
   private class_2338 target() {
      class_3965 hit = Look.block(class_3959.class_242.field_1348);
      if (hit == null) {
         return null;
      }

      class_2338 at = hit.method_17777();
      class_2680 state = this.mc.field_1687.method_8320(at);
      if (this.kind == BucketKey.Kind.WATER && state.method_26204() instanceof class_2402) {
         return state.method_26227().method_15769() ? at : null;
      }

      class_2338 beside = at.method_10093(hit.method_17780());
      class_2680 there = this.mc.field_1687.method_8320(beside);
      boolean fits = there.method_26215()
         || there.method_26188(this.kind.fluid)
         || this.kind == BucketKey.Kind.WATER && there.method_26204() instanceof class_2402;
      return fits && !this.isSource(beside) ? beside : null;
   }

   private boolean isSource(class_2338 at) {
      class_3610 fluid = this.mc.field_1687.method_8316(at);
      return fluid.method_15771() && fluid.method_39360(this.kind.fluid);
   }

   private void pour() {
      if (!this.mc.field_1724.method_6047().method_31574(this.kind.bucket)) {
         this.stop();
         return;
      }

      class_2338 at = this.target();
      if (at == null) {
         this.stop("look at a block in reach");
         return;
      }

      if (this.kind == BucketKey.Kind.LAVA && new class_238(at).method_994(this.mc.field_1724.method_5829())) {
         this.stop("that would burn you");
         return;
      }

      Look.useItem();
      if (this.mc.field_1724.method_6047().method_31574(this.kind.bucket) && !this.isSource(at)) {
         this.stop("it does not fit there");
         return;
      }

      this.poured = at;
      if (this.takeBack.getValue()) {
         this.next(BucketKey.Step.SCOOP, this.stay.getValueInt());
      } else {
         this.next(BucketKey.Step.RETURN, Math.max(1, this.delay.getValueInt()));
      }
   }

   private void scoop() {
      if (!this.isSource(this.poured)) {
         // Water inside a block, like a chest or a stair, shows up only once the server says so. After that somebody else took it.
         if (++this.waited > ANSWER) {
            this.stop();
         }

         return;
      }

      if (!this.mc.field_1724.method_6047().method_31574(class_1802.field_8550)) {
         // More than one bucket in the slot, or creative mode: the empty one is somewhere else.
         int slot = SlotTrip.find(stack -> stack.method_31574(class_1802.field_8550));
         if (slot < 0) {
            this.stop("no empty bucket to take it back");
            return;
         }

         this.trip.to(slot);
         return;
      }

      class_3965 hit = Look.block(class_3959.class_242.field_1345);
      if (hit == null || !hit.method_17777().equals(this.poured)) {
         if (++this.waited > AWAY) {
            this.stop("you looked away, it stays there");
         }

         return;
      }

      Look.useItem();
      this.next(BucketKey.Step.RETURN, Math.max(1, this.delay.getValueInt()));
   }

   public enum Kind {
      WATER("Water Key", "Press the Activate Key: it pours water exactly where you look, takes it back and returns to your slot", "water", class_1802.field_8705, class_3612.field_15910),
      LAVA("Lava Key", "Press the Activate Key: it pours lava exactly where you look, takes it back and returns to your slot", "lava", class_1802.field_8187, class_3612.field_15908);

      private final String title;
      private final String about;
      private final String fluidName;
      private final class_1792 bucket;
      private final class_3611 fluid;

      Kind(String title, String about, String fluidName, class_1792 bucket, class_3611 fluid) {
         this.title = title;
         this.about = about;
         this.fluidName = fluidName;
         this.bucket = bucket;
         this.fluid = fluid;
      }
   }

   private enum Step {
      IDLE,
      POUR,
      SCOOP,
      RETURN;
   }
}
