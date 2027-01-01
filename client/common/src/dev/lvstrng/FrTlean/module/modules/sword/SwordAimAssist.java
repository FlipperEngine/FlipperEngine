package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.MouseMoveListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.combat.AimAssist;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.HitTap;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.TimerUtils;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import flipperv2.rt.Mc;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_1799;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_3966;
import net.minecraft.class_746;

/** The aim assist of Argon. The Combats Bot turns its head with {@link #turn} as well. */
public final class SwordAimAssist extends Module implements HudListener, MouseMoveListener {
   private final BooleanSetting stickyAim = new BooleanSetting(EncryptedString.of("Sticky Aim"), false)
      .setDescription(EncryptedString.of("Aims at the last attacked player"));
   private final BooleanSetting onlyWeapon = new BooleanSetting(EncryptedString.of("Only Weapon"), true)
      .setDescription(EncryptedString.of("Only with a sword or an axe in your hand"));
   private final BooleanSetting onLeftClick = new BooleanSetting(EncryptedString.of("On Left Click"), false)
      .setDescription(EncryptedString.of("Only gets triggered if holding down left click"));
   private final ModeSetting<AimMode> aimAt = new ModeSetting<>(EncryptedString.of("Aim At"), AimMode.Head, AimMode.class)
      .setDescription(EncryptedString.of("Which part of them it aims at"));
   private final BooleanSetting stopVertical = new BooleanSetting(EncryptedString.of("Stop at Target Vert"), true)
      .setDescription(EncryptedString.of("Stops vertically assisting if already aiming at the player"));
   private final BooleanSetting stopHorizontal = new BooleanSetting(EncryptedString.of("Stop at Target Horiz"), false)
      .setDescription(EncryptedString.of("Stops horizontally assisting if already aiming at the player"));
   private final NumberSetting radius = new NumberSetting(EncryptedString.of("Radius"), 0.1, 6.0, 5.0, 0.1)
      .setDescription(EncryptedString.of("How near they have to be, in blocks"));
   private final BooleanSetting seeOnly = new BooleanSetting(EncryptedString.of("See Only"), true)
      .setDescription(EncryptedString.of("Only players you can see, not behind walls"));
   private final BooleanSetting lookAtNearest = new BooleanSetting(EncryptedString.of("Look at Nearest"), false)
      .setDescription(EncryptedString.of("Aims at the corner of them that is nearest to you"));
   private final NumberSetting fov = new NumberSetting(EncryptedString.of("FOV"), 5.0, 360.0, 180.0, 1.0)
      .setDescription(EncryptedString.of("Only players inside this many degrees in front of you"));
   private final MinMaxSetting pitchSpeed = new MinMaxSetting(EncryptedString.of("Vertical Speed"), 0.0, 10.0, 0.1, 2.0, 4.0)
      .setDescription(EncryptedString.of("How fast it turns up and down"));
   private final MinMaxSetting yawSpeed = new MinMaxSetting(EncryptedString.of("Horizontal Speed"), 0.0, 10.0, 0.1, 2.0, 4.0)
      .setDescription(EncryptedString.of("How fast it turns to the side"));
   private final NumberSetting speedChange = new NumberSetting(EncryptedString.of("Speed Delay"), 0.0, 1000.0, 250.0, 1.0)
      .setDescription(EncryptedString.of("Time in milliseconds to wait after resetting random speed"));
   private final NumberSetting chance = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 50.0, 1.0)
      .setDescription(EncryptedString.of("In how many of the moments it turns, in percent"));
   private final BooleanSetting yawAssist = new BooleanSetting(EncryptedString.of("Horizontal"), true)
      .setDescription(EncryptedString.of("Turns to the side"));
   private final BooleanSetting pitchAssist = new BooleanSetting(EncryptedString.of("Vertical"), true)
      .setDescription(EncryptedString.of("Turns up and down"));
   private final NumberSetting waitFor = new NumberSetting(EncryptedString.of("Wait on Move"), 0.0, 1000.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("After you move your mouse aim assist will stop working for the selected amount of time"));
   private final ModeSetting<LerpMode> lerp = new ModeSetting<>(EncryptedString.of("Lerp"), LerpMode.Normal, LerpMode.class)
      .setDescription(EncryptedString.of("Linear interpolation to use to rotate"));
   private final ModeSetting<PosMode> posMode = new ModeSetting<>(EncryptedString.of("Pos mode"), PosMode.Lerped, PosMode.class)
      .setDescription(EncryptedString.of("Precision of the target position. Lerped follows them between two ticks as well"));
   /** The speeds are a share of the way in one picture, as it is at this many pictures a second; so it is as fast on every computer. */
   private static final float FPS = 144.0F;
   private final TimerUtils moved = new TimerUtils();
   private final TimerUtils resetSpeed = new TimerUtils();
   private boolean move = true;
   private float pitch;
   private float yaw;
   private float spent;
   private boolean turns;
   private long lastNanos;

   public SwordAimAssist() {
      super(EncryptedString.of("AimAssist"), EncryptedString.of("Automatically aims at players for you"), -1, Category.SWORD);
      this.addSettings(
         new Setting[]{
            this.stickyAim, this.onlyWeapon, this.onLeftClick, this.aimAt, this.stopVertical, this.stopHorizontal, this.radius, this.seeOnly, this.lookAtNearest, this.fov, this.pitchSpeed,
            this.yawSpeed, this.speedChange, this.chance, this.yawAssist, this.pitchAssist, this.waitFor, this.lerp, this.posMode
         }
      );
   }

   @Override
   public void onEnable() {
      this.move = true;
      this.pitch = this.pitchSpeed.getRandomValueFloat();
      this.yaw = this.yawSpeed.getRandomValueFloat();
      this.lastNanos = 0L;
      this.moved.reset();
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(MouseMoveListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(MouseMoveListener.class, this);
      super.onDisable();
   }

   @Override
   public void onMouseMove(MouseMoveListener.MouseMoveEvent event) {
      this.move = false;
      this.moved.reset();
   }

   private float frameDelta() {
      long time = System.nanoTime();
      float delta = this.lastNanos == 0L ? 0.0F : (time - this.lastNanos) / 1.0E9F;
      this.lastNanos = time;
      return Math.max(0.0F, Math.min(0.05F, delta));
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      float delta = this.frameDelta();
      class_746 me = this.mc.field_1724;
      if (!this.move && this.moved.delay(this.waitFor.getValueFloat())) {
         this.move = true;
      }

      if (me == null || this.mc.field_1755 != null || !this.move || AutoPot.looksDown() || Have.crystals() && FrTlean.INSTANCE.getModuleManager().getModule(AimAssist.class).isEnabled()) {
         return;
      }

      class_1799 held = me.method_6047();
      if (this.onlyWeapon.getValue() && !Mc.isSword(held.method_7909()) && !(held.method_7909() instanceof class_1743) || this.onLeftClick.getValue() && !HitTap.physical(this.mc.field_1690.field_1886)) {
         return;
      }

      class_1657 target = WorldUtils.findNearestPlayer(me, this.radius.getValueFloat(), this.seeOnly.getValue(), true);
      if (this.stickyAim.getValue() && me.method_6052() instanceof class_1657 last && last.method_5805() && last.method_5739(me) < this.radius.getValue()) {
         target = last;
      }

      if (target == null) {
         return;
      }

      if (this.resetSpeed.delay(this.speedChange.getValueFloat())) {
         this.pitch = this.pitchSpeed.getRandomValueFloat();
         this.yaw = this.yawSpeed.getRandomValueFloat();
         this.resetSpeed.reset();
      }

      // The chance is rolled for moments, not for pictures: then it is the same at every frame rate.
      this.spent += delta * FPS;
      if (this.spent >= 1.0F) {
         this.spent %= 1.0F;
         this.turns = Human.chance(this.chance.getValue() / 100.0);
      }

      class_243 eye = me.method_5836(event.delta);
      class_243 feet = this.posMode.isMode(PosMode.Normal) ? Mc.pos(target) : target.method_30950(event.delta);
      double height = target.method_5751() - switch (this.aimAt.getMode()) {
         case Head -> 0.0;
         case Chest -> 0.5;
         case Legs -> 1.2;
      };
      class_243 point = feet.method_1031(0.0, Math.max(0.1, height), 0.0);
      if (this.lookAtNearest.getValue()) {
         point = point.method_1031(me.method_23317() > target.method_23317() ? 0.29 : -0.29, 0.0, me.method_23321() > target.method_23321() ? 0.29 : -0.29);
      }

      float[] to = SwordBot.rotationTo(eye, point);
      float offYaw = class_3532.method_15393(to[0] - me.method_36454());
      float offPitch = to[1] - me.method_36455();
      if (Math.hypot(offYaw, offPitch) > this.fov.getValue() / 2.0 || !this.turns) {
         return;
      }

      boolean there = this.mc.field_1765 instanceof class_3966 hit && hit.method_17782() == target;
      turn(
         me, this.yawAssist.getValue() && !(there && this.stopHorizontal.getValue()) ? offYaw : 0.0F, this.pitchAssist.getValue() && !(there && this.stopVertical.getValue()) ? offPitch : 0.0F,
         this.yaw, this.pitch, this.lerp.getMode(), delta
      );
   }

   /** Turns a share of the way that is left: the speed is in fiftieths of it a picture. */
   static void turn(class_746 me, float offYaw, float offPitch, float yawSpeed, float pitchSpeed, LerpMode how, float delta) {
      if (offYaw != 0.0F) {
         me.method_36456(me.method_36454() + offYaw * share(yawSpeed / 50.0F, how, delta));
      }

      if (offPitch != 0.0F) {
         me.method_36457(class_3532.method_15363(me.method_36455() + offPitch * share(pitchSpeed / 50.0F, how, delta), -90.0F, 90.0F));
      }
   }

   private static float share(float strength, LerpMode how, float delta) {
      double part = Math.max(0.0, Math.min(0.99, strength));
      if (how == LerpMode.Smoothstep) {
         part = part * part * (3.0 - 2.0 * part);
      } else if (how == LerpMode.EaseOut) {
         double x = -Math.pow(1.0 - part * 0.1, 3.0);
         part = Math.max(0.0, Math.min(0.99, 1.0 + 2.70158 * Math.pow(x, 3.0) + 1.70158 * x * x));
      }

      return (float)(1.0 - Math.pow(1.0 - part, delta * FPS));
   }

   public enum PosMode {
      Normal,
      Lerped;
   }

   public enum AimMode {
      Head,
      Chest,
      Legs;
   }

   public enum LerpMode {
      Normal,
      Smoothstep,
      EaseOut;
   }
}
