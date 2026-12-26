package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.cosmetics.Flourish;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import dev.lvstrng.FrTlean.utils.Press;
import flipperv2.rt.Mc;
import java.util.Random;
import net.minecraft.class_1109;
import net.minecraft.class_1268;
import net.minecraft.class_1306;
import net.minecraft.class_1799;
import net.minecraft.class_3417;
import net.minecraft.class_4587;
import net.minecraft.class_742;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Turns the sword in your hand to look at it. Only you see it, and a hit or a block ends it at once. */
public final class SwordInspect extends Module implements ButtonListener {
   private static SwordInspect instance;
   private final KeybindSetting inspectKey = new KeybindSetting(EncryptedString.of("Inspect Key"), 72, false)
      .setDescription(EncryptedString.of("Press it with a sword in your hand"));
   public final ModeSetting<SwordInspect.Move> move = new ModeSetting<>(EncryptedString.of("Move"), SwordInspect.Move.Random, SwordInspect.Move.class)
      .setDescription(EncryptedString.of("Random picks another one every time"));
   public final NumberSetting speed = new NumberSetting(EncryptedString.of("Speed"), 0.4, 2.5, 1.0, 0.05).setDescription(EncryptedString.of("How fast the sword moves"));
   public final NumberSetting reach = new NumberSetting(EncryptedString.of("Size Of Moves"), 0.4, 1.4, 1.0, 0.05)
      .setDescription(EncryptedString.of("How far the sword leaves its place"));
   private final BooleanSetting hold = new BooleanSetting(EncryptedString.of("Hold To Look"), true)
      .setDescription(EncryptedString.of("Keep the key down and the sword stays where it is seen best"));
   private final BooleanSetting sound = new BooleanSetting(EncryptedString.of("Sound"), true).setDescription(EncryptedString.of("A soft swing only you hear"));
   private final BooleanSetting everything = new BooleanSetting(EncryptedString.of("Every Item"), false)
      .setDescription(EncryptedString.of("Also axes, maces and whatever else you hold"));
   private final Random random = new Random();
   private Flourish playing;
   private Flourish last;
   private double at;
   private double weight;
   private long frame;
   private Object item;

   public SwordInspect() {
      super(EncryptedString.of("Sword Inspect"), EncryptedString.of("Spins and shows your sword in your hand. Only you see it"), -1, Category.VFX);
      this.addSettings(this.inspectKey, this.move, this.speed, this.reach, this.hold, this.sound, this.everything);
      instance = this;
   }

   @Override
   public void onEnable() {
      this.playing = null;
      this.eventManager.add(ButtonListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(ButtonListener.class, this);
      this.playing = null;
      super.onDisable();
   }

   private boolean fits(class_1799 stack) {
      return !stack.method_7960() && (this.everything.getValue() || Mc.isSword(stack.method_7909()));
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (Press.synthetic || event.action != 1 || event.button != this.inspectKey.getKey() || this.mc.field_1755 != null || this.mc.field_1724 == null) {
         return;
      }

      class_1799 stack = this.mc.field_1724.method_6047();
      if (!this.fits(stack) || this.playing != null && this.at < 0.25) {
         return;
      }

      this.playing = this.next();
      this.last = this.playing;
      this.item = stack.method_7909();
      this.at = 0.0;
      this.weight = 1.0;
      this.frame = System.nanoTime();
      if (this.sound.getValue()) {
         this.mc.method_1483().method_4873(class_1109.method_4757(class_3417.field_14706, 1.5F, 0.16F));
      }
   }

   private Flourish next() {
      if (this.move.getMode() != Move.Random) {
         return Flourish.of(this.move.getMode());
      }

      Flourish[] all = Flourish.values();
      Flourish wanted = all[this.random.nextInt(all.length)];
      return wanted != this.last ? wanted : all[(wanted.ordinal() + 1) % all.length];
   }

   /** Called where the game is about to draw what a hand holds, with everything it did to place it already done. */
   public static void onHeld(class_742 player, float tick, float pitch, class_1268 hand, float swing, class_1799 stack, float raise, class_4587 pose) {
      SwordInspect me = instance;
      if (me != null && me.playing != null && me.isEnabled() && hand == class_1268.field_5808) {
         me.place(player, swing, stack, pose);
      }
   }

   private void place(class_742 player, float swing, class_1799 stack, class_4587 pose) {
      long now = System.nanoTime();
      double delta = Math.min(0.1, (now - this.frame) / 1.0E9);
      this.frame = now;
      boolean over = stack.method_7909() != this.item || swing > 0.0F || player.method_6115();
      if (over) {
         // Out of the way within a few frames; fighting comes first.
         this.weight -= delta / 0.09;
      } else {
         double next = this.at + delta * this.speed.getValue();
         boolean waits = this.hold.getValue() && this.at <= this.playing.rest() && next > this.playing.rest() && KeyUtils.isKeyPressed(this.inspectKey.getKey());
         this.at = waits ? this.playing.rest() : next;
      }

      if (this.weight <= 0.0 || this.at >= this.playing.length()) {
         this.playing = null;
         return;
      }

      boolean left = player.method_6068() == class_1306.field_6182;
      Matrix4f moved = this.playing.at(this.at, this.weight, this.reach.getValue(), left);
      pose.method_46416(moved.m30(), moved.m31(), moved.m32());
      pose.method_22907(moved.getNormalizedRotation(new Quaternionf()));
   }

   public enum Move {
      Random,
      Turn_Over,
      Finger_Spin,
      Toss,
      Salute,
      Orbit,
      Blade_Check
   }
}
