package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.combat.AimAssist;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.Hand;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import flipperv2.rt.Mc;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_1799;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_746;
import org.lwjgl.glfw.GLFW;

/**
 * Turns the crosshair towards a player and then goes along with him. Two forces: a pull that brings it onto him, and a grip that repeats his own movement once it
 * is there. Both give way to the hand.
 */
public final class SwordAimAssist extends Module implements HudListener {
   private final NumberSetting distance = new NumberSetting(EncryptedString.of("Distance"), 1.0, 8.0, 5.0, 0.1)
      .setDescription(EncryptedString.of("Starts to turn when he is this many blocks away"));
   private final NumberSetting cone = new NumberSetting(EncryptedString.of("Angle"), 5.0, 360.0, 180.0, 1.0)
      .setDescription(EncryptedString.of("Only players inside this many degrees in front of you"));
   private final ModeSetting<Part> part = new ModeSetting<>(EncryptedString.of("Aim Part"), Part.Nearest, Part.class)
      .setDescription(EncryptedString.of("Nearest: whatever part of him is closest to your crosshair, so it turns as little as it can. Or always his head, chest or legs"));
   private final ModeSetting<Style> style = new ModeSetting<>(EncryptedString.of("Rotations"), Style.Balanced, Style.class)
      .setDescription(EncryptedString.of("Quick: answers at once and holds on tight. Balanced: a bit of both. Smooth: starts and stops softly. Gentle: only a light pull, most of the aim stays yours"));
   private final ModeSetting<Pace> pace = new ModeSetting<>(EncryptedString.of("Speed Mode"), Pace.Random, Pace.class)
      .setDescription(EncryptedString.of("Random: glides through the whole range. Static: always the middle of it"));
   private final MinMaxSetting speed = new MinMaxSetting(EncryptedString.of("Speed"), 1.0, 10.0, 0.1, 5.0, 8.0)
      .setDescription(EncryptedString.of("How fast it turns to him, slowest and fastest"));
   private final NumberSetting vertical = new NumberSetting(EncryptedString.of("Vertical"), 0.0, 100.0, 85.0, 1.0)
      .setDescription(EncryptedString.of("How much of that speed goes up and down, in percent. 0 leaves the height to you"));
   private final BooleanSetting onlyWeapon = new BooleanSetting(EncryptedString.of("Weapon Only"), true)
      .setDescription(EncryptedString.of("Only with a sword or an axe in your hand"));
   private final BooleanSetting onLeftClick = new BooleanSetting(EncryptedString.of("On Left Click"), false)
      .setDescription(EncryptedString.of("Only while you hold left click"));
   private final BooleanSetting throughWalls = new BooleanSetting(EncryptedString.of("Through Walls"), false)
      .setDescription(EncryptedString.of("Also turns to somebody behind a wall"));
   private final BooleanSetting skipLowSwords = new BooleanSetting(EncryptedString.of("No Weak Swords"), false)
      .setDescription(EncryptedString.of("Rests while you hold a wooden, stone, iron or golden sword"));
   private final BooleanSetting afterHit = new BooleanSetting(EncryptedString.of("After My Hit"), true)
      .setDescription(EncryptedString.of("On: it only aims at the player you hit last with your own mouse. Off: at the nearest one"));
   private static final float PULL = 0.75F;
   private final Hand hand = new Hand();
   private long lastNanos;
   private float now;
   private float wanted;
   private float until;
   private float velYaw;
   private float velPitch;
   private float engage;
   private class_1657 locked;
   private boolean followed;
   private float lastYaw;
   private float lastPitch;
   private float leftYaw;

   public SwordAimAssist() {
      super(EncryptedString.of("AimAssist"), EncryptedString.of("Hit somebody and it helps your crosshair stay with him. It gives way to every move of your mouse"), -1, Category.SWORD);
      this.addSettings(
         new Setting[]{
            this.distance, this.cone, this.part, this.style, this.pace, this.speed, this.vertical, this.onlyWeapon, this.onLeftClick, this.throughWalls, this.skipLowSwords, this.afterHit
         }
      );
   }

   @Override
   public void onEnable() {
      this.now = this.wanted = this.nextSpeed();
      this.until = 0.0F;
      this.lastNanos = 0L;
      this.still();
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      super.onDisable();
   }

   private float nextSpeed() {
      return this.pace.isMode(Pace.Static) ? (this.speed.getMinFloat() + this.speed.getMaxFloat()) / 2.0F : this.speed.getRandomValueFloat();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      float delta = this.frameDelta();
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1755 != null || !this.fits(me.method_6047()) || this.hand.breaksWeb() || AutoPot.looksDown()
         || Have.crystals() && FrTlean.INSTANCE.getModuleManager().getModule(AimAssist.class).isEnabled()
         || this.onLeftClick.getValue() && !this.pressed(0)) {
         this.still();
         return;
      }

      class_1657 target = this.choose(me);
      if (target != this.locked) {
         this.letGo();
         this.locked = target;
      }

      if (target == null) {
         this.engage = approach(this.engage, 0.0F, delta, 9.0F);
         this.velYaw = approach(this.velYaw, 0.0F, delta, 14.0F);
         this.velPitch = approach(this.velPitch, 0.0F, delta, 14.0F);
         return;
      }

      this.until -= delta;
      if (this.until <= 0.0F) {
         this.wanted = this.nextSpeed();
         this.until = (float)Human.uniform(0.25, 0.6);
      }

      this.now = approach(this.now, this.wanted, delta, 4.0F);
      this.aim(me, target, event.delta, delta);
   }

   private boolean fits(class_1799 held) {
      return (!Mc.isSword(held.method_7909()) || !this.skipLowSwords.getValue() || Mc.isDiamondOrNetheriteTool(held))
         && (!this.onlyWeapon.getValue() || Mc.isSword(held.method_7909()) || held.method_7909() instanceof class_1743);
   }

   private boolean pressed(int button) {
      return GLFW.glfwGetMouseButton(this.mc.method_22683().method_4490(), button) == 1;
   }

   private boolean near(class_746 me, class_1657 player) {
      return player.method_5805()
         && !player.method_31481()
         && player.method_5739(me) <= this.distance.getValue()
         && (this.throughWalls.getValue() || player.method_6057(me))
         && Math.abs(class_3532.method_15393(yawTo(me.method_33571(), Mc.pos(player)) - me.method_36454())) <= this.cone.getValue() / 2.0;
   }

   /** Stays with the same player while he is around the crosshair, so two players side by side do not pull it to and fro. */
   private class_1657 choose(class_746 me) {
      if (this.afterHit.getValue()) {
         class_1657 rival = Fight.rival();
         return rival != null && this.near(me, rival) ? rival : null;
      }

      if (this.locked != null && this.near(me, this.locked) && Math.abs(class_3532.method_15393(this.lastYaw - me.method_36454())) < 25.0F) {
         return this.locked;
      }

      class_1657 nearest = WorldUtils.findNearestPlayer(me, this.distance.getValueFloat(), true, true);
      if (nearest == null && this.throughWalls.getValue()) {
         nearest = WorldUtils.findNearestPlayer(me, this.distance.getValueFloat(), false, true);
      }

      return nearest != null && this.near(me, nearest) ? nearest : null;
   }

   private void aim(class_746 me, class_1657 target, float tick, float delta) {
      class_243 eye = me.method_5836(tick);
      class_243 feet = target.method_30950(tick);
      double half = target.method_17681() / 2.0;
      double height = target.method_17682();
      float yawNow = me.method_36454();
      float pitchNow = me.method_36455();
      double away = Math.max(0.35, Math.hypot(feet.field_1352 - eye.field_1352, feet.field_1350 - eye.field_1350));
      float halfYaw = (float)Math.toDegrees(Math.atan(half * 1.1 / away));
      float middle = yawTo(eye, feet);
      float beside = class_3532.method_15393(yawNow - middle);
      float top = pitchTo(eye, feet.method_1031(0.0, height, 0.0));
      float bottom = pitchTo(eye, feet);
      float targetPitch;
      float offYaw = -beside;
      float offPitch;
      if (this.part.isMode(Part.Nearest)) {
         // A quarter of him to every side stays free: the edge is no place to stop.
         float free = halfYaw * 0.35F;
         offYaw = beside > free ? free - beside : beside < -free ? -free - beside : 0.0F;
         float upper = pitchTo(eye, feet.method_1031(0.0, height * 0.86, 0.0));
         float lower = pitchTo(eye, feet.method_1031(0.0, height * 0.45, 0.0));
         offPitch = pitchNow < upper ? upper - pitchNow : pitchNow > lower ? lower - pitchNow : 0.0F;
         targetPitch = pitchTo(eye, feet.method_1031(0.0, height * 0.65, 0.0));
      } else {
         double level = this.part.isMode(Part.Center) ? height / 2.0 : target.method_5751() - (this.part.isMode(Part.Head) ? 0.1 : this.part.isMode(Part.Chest) ? 0.5 : 1.2);
         targetPitch = pitchTo(eye, feet.method_1031(0.0, Math.max(0.1, level), 0.0));
         offPitch = targetPitch - pitchNow;
      }

      float outside = Math.max(Math.abs(beside) - halfYaw, Math.max(top - pitchNow, pitchNow - bottom));
      float free = this.hand.give(yawNow, pitchNow, offYaw, offPitch, delta);
      Style how = this.style.getMode();
      this.engage = approach(this.engage, 1.0F, delta, how.start);
      float turnYaw = 0.0F;
      float turnPitch = 0.0F;
      if (this.followed && delta > 0.0F) {
         // It goes along with him, unless the hand pulls hard the other way.
         float pulled = class_3532.method_15393(yawNow - this.leftYaw) / delta;
         float held = 1.0F - Math.max(0.0F, Math.min(1.0F, (Math.signum(pulled) == Math.signum(-beside) ? 0.0F : Math.abs(pulled) - 150.0F) / 250.0F));
         float grip = how.grip * this.engage * held * Math.max(0.0F, 1.0F - Math.max(0.0F, outside) / 10.0F);
         float most = 360.0F * delta;
         turnYaw = Math.max(-most, Math.min(most, class_3532.method_15393(middle - this.lastYaw))) * grip;
         turnPitch = Math.max(-most, Math.min(most, targetPitch - this.lastPitch)) * grip;
      }

      this.lastYaw = middle;
      this.lastPitch = targetPitch;
      this.followed = true;
      boolean pull = outside > 0.0F || !this.part.isMode(Part.Nearest);
      this.velYaw = this.axis(this.velYaw, pull ? offYaw : 0.0F, this.now * PULL * how.pull, how.soft, delta);
      this.velPitch = this.axis(this.velPitch, pull ? offPitch : 0.0F, this.now * PULL * how.pull, how.soft, delta);
      turnYaw = (turnYaw + clampTo(this.velYaw * delta, offYaw)) * free;
      turnPitch = (turnPitch + clampTo(this.velPitch * delta, offPitch)) * free * Math.min(1.0F, this.vertical.getValueFloat() / 85.0F);
      if (turnYaw != 0.0F) {
         me.method_36456(yawNow + turnYaw);
      }

      if (turnPitch != 0.0F) {
         me.method_36457(class_3532.method_15363(pitchNow + turnPitch, -90.0F, 90.0F));
      }

      this.leftYaw = me.method_36454();
      this.hand.left(this.leftYaw, me.method_36455());
   }

   private static float yawTo(class_243 eye, class_243 point) {
      return (float)Math.toDegrees(Math.atan2(point.field_1350 - eye.field_1350, point.field_1352 - eye.field_1352)) - 90.0F;
   }

   private static float pitchTo(class_243 eye, class_243 point) {
      return (float)-Math.toDegrees(Math.atan2(point.field_1351 - eye.field_1351, Math.hypot(point.field_1352 - eye.field_1352, point.field_1350 - eye.field_1350)));
   }

   private void letGo() {
      this.hand.forget();
      this.locked = null;
      this.followed = false;
   }

   private void still() {
      this.engage = 0.0F;
      this.velYaw = 0.0F;
      this.velPitch = 0.0F;
      this.letGo();
   }

   private float frameDelta() {
      long time = System.nanoTime();
      float delta = this.lastNanos == 0L ? 0.0F : (time - this.lastNanos) / 1.0E9F;
      this.lastNanos = time;
      return Math.max(0.0F, Math.min(0.05F, delta));
   }

   private float axis(float velocity, float off, float speed, float soft, float delta) {
      float most = (40.0F + 45.0F * speed) * this.engage;
      return approach(velocity, Math.max(-most, Math.min(most, off * speed * 1.25F * this.engage)), delta, soft);
   }

   private static float approach(float from, float to, float delta, float rate) {
      return from + (to - from) * (1.0F - (float)Math.exp(-rate * delta));
   }

   /** Never past the goal, and never far away from it. */
   private static float clampTo(float turn, float off) {
      if (off != 0.0F && Math.signum(turn) == Math.signum(off)) {
         return Math.abs(turn) > Math.abs(off) ? off : turn;
      }

      return Math.signum(turn) == Math.signum(off) ? 0.0F : turn * 0.5F;
   }

   public enum Part {
      Nearest,
      Center,
      Head,
      Chest,
      Legs;
   }

   public enum Style {
      Balanced(0.88F, 1.0F, 5.5F, 11.0F),
      Quick(0.96F, 1.4F, 12.0F, 18.0F),
      Smooth(0.75F, 0.8F, 3.0F, 6.0F),
      Gentle(0.45F, 0.45F, 3.5F, 8.0F);

      /** How well it goes along with him, how strong it pulls, how fast it comes in and how hard it speeds up. */
      private final float grip;
      private final float pull;
      private final float start;
      private final float soft;

      Style(float grip, float pull, float start, float soft) {
         this.grip = grip;
         this.pull = pull;
         this.start = start;
         this.soft = soft;
      }
   }

   public enum Pace {
      Random,
      Static;
   }
}
