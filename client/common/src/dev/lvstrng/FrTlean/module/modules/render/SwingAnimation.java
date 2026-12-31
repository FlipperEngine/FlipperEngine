package dev.lvstrng.FrTlean.module.modules.render;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import net.minecraft.class_1268;
import net.minecraft.class_1306;
import net.minecraft.class_1309;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_4587;
import net.minecraft.class_742;
import net.minecraft.class_7833;

/** How the item in the hand moves with a hit. Only the picture: when a hit counts and how fast the next one is ready stays the game's. */
public final class SwingAnimation extends Module {
   private static SwingAnimation instance;
   private final class_1792[] shown = new class_1792[2];
   private final long[] since = new long[2];
   private final ModeSetting<SwingAnimation.Style> style = new ModeSetting<>(EncryptedString.of("Style"), SwingAnimation.Style.Smooth, SwingAnimation.Style.class);
   private final NumberSetting speed = (NumberSetting)new NumberSetting(EncryptedString.of("Speed"), 0.2, 3.0, 1.0, 0.1)
      .setDescription(EncryptedString.of("How fast one swing is. 1 is the game's own speed, less is slower"));
   private final NumberSetting strength = (NumberSetting)new NumberSetting(EncryptedString.of("Strength"), 0.2, 2.0, 1.0, 0.1)
      .setDescription(EncryptedString.of("How far the item swings"));

   public SwingAnimation() {
      super(
         EncryptedString.of("Swing Animation"),
         EncryptedString.of("Changes how the item in your hand moves when you hit a player, a crystal or a block. Only you see it, and your hits stay the same"),
         -1,
         Category.RENDER
      );
      this.addSettings(new Setting[]{this.style, this.speed, this.strength});
      instance = this;
   }

   /** The game asks how many ticks a swing lasts. */
   public static int ticks(int own, class_1309 who) {
      SwingAnimation me = instance;
      return me == null || who != FrTlean.mc.field_1724 || !me.isEnabled() ? own : Math.max(1, (int)Math.round(own / me.speed.getValue()));
   }

   /**
    * The game is about to turn the item for the swing.
    *
    * @param t how far the swing is, from 0 to 1
    * @return whether it was done here
    */
   public static boolean swing(class_4587 pose, class_1306 arm, float t) {
      SwingAnimation me = instance;
      if (me == null || !me.isEnabled()) {
         return false;
      }

      me.move(pose, arm == class_1306.field_6183 ? 1.0F : -1.0F, t);
      return true;
   }

   /**
    * The game is about to draw a hand. After a hit, and after something was placed, it keeps the hand below the screen for a moment, and the swing with it:
    * that way a swing was only ever seen while mining. With this on the hand stays up, and only goes down for another item.
    *
    * @param low how far down the hand is, from 0 to 1
    */
   public static float low(class_742 who, float part, float pitch, class_1268 hand, float swing, class_1799 shown, float low) {
      SwingAnimation me = instance;
      if (me == null || !me.isEnabled()) {
         return low;
      }

      int side = hand.ordinal();
      class_1792 item = shown.method_7909();
      long now = System.nanoTime();
      if (item != me.shown[side]) {
         me.shown[side] = item;
         me.since[side] = now;
      }

      if (item != who.method_5998(hand).method_7909()) {
         return low;
      }

      double up = Math.min(1.0, (now - me.since[side]) / 0.16E9);
      return Math.min(low, (float)((1.0 - up) * (1.0 - up)));
   }

   /** For the small stage of the menu: puts the item where the hand holds it, this far into a swing. */
   public void hold(class_4587 pose, float t) {
      double root = Math.sqrt(t);
      pose.method_46416(-0.4F * sin(root) + 0.56F, 0.2F * sin(root * 2.0) - 0.52F, -0.2F * sin(t) - 0.72F);
      this.move(pose, 1.0F, t);
      pose.method_46416(1.13F / 16.0F, 3.2F / 16.0F, 1.13F / 16.0F);
      turn(pose, class_7833.field_40716, -90.0);
      turn(pose, class_7833.field_40718, 25.0);
      pose.method_22905(0.68F, 0.68F, 0.68F);
   }

   /** How many seconds one swing lasts. */
   public double lasts() {
      return 0.3 / this.speed.getValue();
   }

   private static float sin(double turns) {
      return (float)Math.sin(turns * Math.PI);
   }

   private static void turn(class_4587 pose, class_7833 axis, double degrees) {
      pose.method_22907(axis.rotationDegrees((float)degrees));
   }

   private void move(class_4587 pose, float side, float t) {
      double root = Math.sqrt(t);
      float much = this.strength.getValueFloat();
      // The game has pushed the hand along its own way already. That way is taken back, so each style has its own.
      pose.method_46416(side * 0.4F * sin(root), -0.2F * sin(root * 2.0), 0.2F * sin(t));
      // There and back without a jerk at either end
      double ease = 0.5 - 0.5 * Math.cos(Math.PI * 2.0 * Math.pow(t, 0.72));
      double whole = t * t * (3.0 - 2.0 * t);
      float rest = 1.0F;

      switch (this.style.getMode()) {
         case Smooth -> {
            pose.method_46416((float)(-0.22 * side * ease * much), (float)(0.10 * ease * much), (float)(-0.16 * ease * much));
            turn(pose, class_7833.field_40716, side * 45.0);
            turn(pose, class_7833.field_40718, -18.0 * side * ease * much);
            turn(pose, class_7833.field_40714, -72.0 * ease * much);
            rest = 45.0F;
         }
         case Swipe -> {
            // From one side to the other, flat.
            pose.method_46416((float)(-0.55 * side * ease * much), (float)(0.12 * ease * much), (float)(-0.12 * ease * much));
            turn(pose, class_7833.field_40716, side * (45.0 + 62.0 * ease * much));
            turn(pose, class_7833.field_40714, -52.0 * ease * much);
            turn(pose, class_7833.field_40718, 34.0 * side * ease * much);
            rest = 45.0F;
         }
         case Stab -> {
            // Straight ahead, fast out and slowly back.
            double push = t < 0.28 ? Math.sin(t / 0.28 * Math.PI / 2.0) : 0.5 + 0.5 * Math.cos((t - 0.28) / 0.72 * Math.PI);
            pose.method_46416((float)(-0.16 * side * push * much), (float)(0.14 * push * much), (float)(-0.62 * push * much));
            turn(pose, class_7833.field_40714, -58.0 * push * Math.min(1.2F, much));
            rest = 0.0F;
         }
         case Chop -> {
            // Raised first, then down hard.
            double up = t < 0.35 ? Math.sin(t / 0.35 * Math.PI / 2.0) : Math.max(0.0, 1.0 - (t - 0.35) / 0.18);
            double down = t < 0.35 ? 0.0 : Math.sin(Math.min(1.0, (t - 0.35) / 0.65) * Math.PI);
            pose.method_46416(-0.08F * side * much * (float)(up + down), (float)((0.22 * up - 0.14 * down) * much), (float)(-0.20 * down * much));
            turn(pose, class_7833.field_40714, (34.0 * up - 82.0 * down) * much);
            rest = 0.0F;
         }
         case Spin -> {
            // Once around itself, like a coin.
            pose.method_46416(0.0F, (float)(0.10 * ease * much), 0.0F);
            turn(pose, class_7833.field_40714, -360.0 * whole);
            rest = 0.0F;
         }
         case Twirl -> {
            // Around the blade
            pose.method_46416((float)(-0.12 * side * ease * much), (float)(0.08 * ease * much), (float)(-0.10 * ease * much));
            turn(pose, class_7833.field_40714, -30.0 * ease * much);
            turn(pose, class_7833.field_40716, -360.0 * side * whole);
            rest = 0.0F;
         }
         case Push -> {
            // The item stays upright and only knocks.
            pose.method_46416(0.0F, (float)(-0.04 * ease * much), (float)(-0.26 * ease * much));
            turn(pose, class_7833.field_40714, -24.0 * ease * much);
            rest = 0.0F;
         }
      }

      if (rest != 0.0F) {
         turn(pose, class_7833.field_40716, -rest * side);
      }
   }

   public enum Style { Smooth, Swipe, Stab, Chop, Spin, Twirl, Push }
}
