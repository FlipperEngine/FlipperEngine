package dev.lvstrng.FrTlean.module.modules.combat;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.MouseMoveListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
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
import dev.lvstrng.FrTlean.utils.MathUtils;
import dev.lvstrng.FrTlean.utils.SwordExclude;
import dev.lvstrng.FrTlean.utils.SwordGuard;
import dev.lvstrng.FrTlean.utils.TimerUtils;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import org.lwjgl.glfw.GLFW;

public final class AimAssist extends Module implements HudListener, MouseMoveListener {
   private final BooleanSetting stickyAim = new BooleanSetting(EncryptedString.of("Sticky Aim"), false)
      .setDescription(EncryptedString.of("Aims at the last attacked player"));
   private final BooleanSetting onlyWeapon = new BooleanSetting(EncryptedString.of("Only Weapon"), true);
   private final BooleanSetting onLeftClick = new BooleanSetting(EncryptedString.of("On Left Click"), false)
      .setDescription(EncryptedString.of("Only gets triggered if holding down left click"));
   private final ModeSetting<AimAssist.AimMode> aimAt = new ModeSetting<>(EncryptedString.of("Aim At"), AimAssist.AimMode.Head, AimAssist.AimMode.class);
   private final BooleanSetting stopAtTargetVertical = new BooleanSetting(EncryptedString.of("Stop at Target Vert"), true)
      .setDescription(EncryptedString.of("Stops vertically assisting if already aiming at the entity, helps bypass anti-cheat"));
   private final BooleanSetting stopAtTargetHorizontal = new BooleanSetting(EncryptedString.of("Stop at Target Horiz"), false)
      .setDescription(EncryptedString.of("Stops horizontally assisting if already aiming at the entity, helps bypass anti-cheat"));
   private final NumberSetting radius = new NumberSetting(EncryptedString.of("Radius"), 0.1, 6.0, 5.0, 0.1);
   private final BooleanSetting seeOnly = new BooleanSetting(EncryptedString.of("See Only"), true);
   private final BooleanSetting lookAtNearest = new BooleanSetting(EncryptedString.of("Look at Nearest"), false);
   private final NumberSetting fov = new NumberSetting(EncryptedString.of("FOV"), 5.0, 360.0, 180.0, 1.0);
   private final MinMaxSetting pitchSpeed = new MinMaxSetting(EncryptedString.of("Vertical Speed"), 0.0, 10.0, 0.1, 2.0, 4.0);
   private final MinMaxSetting yawSpeed = new MinMaxSetting(EncryptedString.of("Horizontal Speed"), 0.0, 10.0, 0.1, 2.0, 4.0);
   private final NumberSetting speedChange = new NumberSetting(EncryptedString.of("Speed Delay"), 0.0, 1000.0, 250.0, 1.0)
      .setDescription(EncryptedString.of("Time in milliseconds to wait after resetting random speed"));
   private final NumberSetting randomization = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 100.0, 1.0);
   private final BooleanSetting yawAssist = new BooleanSetting(EncryptedString.of("Horizontal"), true);
   private final BooleanSetting pitchAssist = new BooleanSetting(EncryptedString.of("Vertical"), true);
   private final NumberSetting waitFor = new NumberSetting(EncryptedString.of("Wait on Move"), 0.0, 1000.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("After you move your mouse aim assist will stop working for the selected amount of time"));
   private final ModeSetting<AimAssist.LerpMode> lerp = new ModeSetting<>(EncryptedString.of("Lerp"), AimAssist.LerpMode.Normal, AimAssist.LerpMode.class)
      .setDescription(EncryptedString.of("Linear interpolation to use to rotate"));
   private final ModeSetting<AimAssist.PosMode> posMode = new ModeSetting<>(EncryptedString.of("Pos mode"), AimAssist.PosMode.Lerped, AimAssist.PosMode.class)
      .setDescription(EncryptedString.of("Precision of the target position"));
   private final BooleanSetting skipLowSwords = new BooleanSetting(EncryptedString.of("No Weak Swords"), false)
      .setDescription(
         EncryptedString.of("Won't aim while you are holding a wooden, stone, iron or golden sword. Diamond, netherite and every other weapon still work")
      );
   private final BooleanSetting stopOnRightClick = new BooleanSetting(EncryptedString.of("Stop On Right Click"), true)
      .setDescription(EncryptedString.of("Stops aiming the moment you hold right click (shield, eating, placing) and starts again when you let go"));
   private final BooleanSetting afterHit = new BooleanSetting(EncryptedString.of("After My Hit"), false)
      .setDescription(EncryptedString.of("On: it only aims at the player you hit last with your own mouse. Off: at the nearest one"));
   private final NumberSetting stick = new NumberSetting(EncryptedString.of("Stick"), 0.0, 100.0, 80.0, 1.0)
      .setDescription(EncryptedString.of("How well the crosshair goes along with the player once it is on him. A hard pull of your mouse always gets away"));
   private final NumberSetting mistakes = new NumberSetting(EncryptedString.of("Mistakes"), 0.0, 40.0, 14.0, 1.0)
      .setDescription(EncryptedString.of("How many times a minute it slips off the player on purpose, out of the hitbox for a fraction of a second and back. 0 = never"));
   private static final float PULL = 0.75F;
   private final Hand hand = new Hand();
   private final TimerUtils timer = new TimerUtils();
   private final TimerUtils resetSpeed = new TimerUtils();
   private boolean move;
   private float pitch;
   private float yaw;
   private long lastNanos;
   private float velYaw;
   private float velPitch;
   private float engage;
   private float curYaw;
   private float curPitch;
   private boolean chanceActive = true;
   private float driftX;
   private float driftY;
   private float driftZ;
   private float driftTX;
   private float driftTY;
   private float driftTZ;
   private long driftNext;
   private class_1657 locked;
   private boolean followed;
   private float lastTargetYaw;
   private float lastTargetPitch;
   private float leftYaw;
   /** Seconds until the next slip, counted while it is on the player. */
   private float slipIn;
   private float slipTime;
   private float slipLength;
   private float slipYaw;
   private float slipPitch;
   private float slipDone;

   public AimAssist() {
      super(EncryptedString.of("Aim Assist For CPVP"), EncryptedString.of("Aims at players for you while you carry end crystals. Without crystals AimAssist in Combats takes over, if it is on"), -1, Category.COMBAT);
      this.addSettings(
         new Setting[]{
            this.stickyAim,
            this.onlyWeapon,
            this.onLeftClick,
            this.stopOnRightClick,
            this.aimAt,
            this.stopAtTargetVertical,
            this.stopAtTargetHorizontal,
            this.radius,
            this.seeOnly,
            this.lookAtNearest,
            this.fov,
            this.pitchSpeed,
            this.yawSpeed,
            this.speedChange,
            this.randomization,
            this.yawAssist,
            this.pitchAssist,
            this.waitFor,
            this.lerp,
            this.posMode,
            this.skipLowSwords
         }
      );
      ModeSetting var1 = new ModeSetting<>(EncryptedString.of("Exclude Sword"), SwordExclude.NONE, SwordExclude.class);
      var1.setDescription(EncryptedString.of("Skip one sword type only. All other swords work normally. NONE = every sword works."));
      SwordGuard.aimExclude = var1;
      this.addSetting(SwordGuard.aimExclude);
      this.addSettings(this.stick, this.mistakes, this.afterHit);
   }

   @Override
   public void onEnable() {
      this.move = true;
      this.pitch = this.pitchSpeed.getRandomValueFloat();
      this.yaw = this.yawSpeed.getRandomValueFloat();
      this.curYaw = this.yaw;
      this.curPitch = this.pitch;
      this.velYaw = 0.0F;
      this.velPitch = 0.0F;
      this.engage = 0.0F;
      this.lastNanos = 0L;
      this.chanceActive = true;
      this.locked = null;
      this.followed = false;
      this.slipLength = 0.0F;
      this.slipIn = this.untilSlip();
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(MouseMoveListener.class, this);
      this.timer.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(MouseMoveListener.class, this);
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent var1) {
      float var2 = this.frameDelta();
      if (this.timer.delay(this.waitFor.getValueFloat()) && !this.move) {
         this.move = true;
         this.timer.reset();
      }

      if (this.mc.field_1724 != null && this.mc.field_1755 == null) {
         if (SwordGuard.isExcludedAim(this.mc.field_1724.method_6047())) {
            return;
         }

         if (!Have.crystals() || this.hand.breaksWeb()) {
            this.engage = 0.0F;
            this.velYaw = 0.0F;
            this.velPitch = 0.0F;
            this.letGo();
            return;
         }

         if (this.stopOnRightClick.getValue() && GLFW.glfwGetMouseButton(this.mc.method_22683().method_4490(), 1) == 1) {
            this.engage = 0.0F;
            this.velYaw = 0.0F;
            this.velPitch = 0.0F;
            this.letGo();
            return;
         }

         if ((
               !this.onlyWeapon.getValue()
                  || Mc.isSword(this.mc.field_1724.method_6047().method_7909())
                  || this.mc.field_1724.method_6047().method_7909() instanceof class_1743
            )
            && (!this.onLeftClick.getValue() || GLFW.glfwGetMouseButton(this.mc.method_22683().method_4490(), 0) == 1)) {
            class_1657 target = this.choose();
            if (target != this.locked) {
               this.letGo();
               this.locked = target;
            }

            if (target != null) {
               if (this.resetSpeed.delay(this.speedChange.getValueFloat())) {
                  this.pitch = this.pitchSpeed.getRandomValueFloat();
                  this.yaw = this.yawSpeed.getRandomValueFloat();
                  this.chanceActive = MathUtils.randomInt(1, 101) <= Math.max(1, this.randomization.getValueInt());
                  this.resetSpeed.reset();
               }

               this.aim(target, var1.delta, var2);
            } else {
               this.release(var2);
            }
         } else {
            this.letGo();
         }
      } else {
         this.letGo();
      }
   }

   /** Stays with the same player while he is around the crosshair, so two players side by side do not pull it to and fro. */
   private class_1657 choose() {
      if (this.afterHit.getValue()) {
         class_1657 rival = Fight.rival();
         return rival != null
               && rival.method_5739(this.mc.field_1724) <= this.radius.getValue()
               && rival.method_6057(this.mc.field_1724) == this.seeOnly.getValue()
            ? rival
            : null;
      }

      class_1657 nearest = WorldUtils.findNearestPlayer(this.mc.field_1724, this.radius.getValueFloat(), this.seeOnly.getValue(), true);
      if (this.stickyAim.getValue()
         && this.mc.field_1724.method_6052() instanceof class_1657 attacked
         && attacked.method_5805()
         && attacked.method_5739(this.mc.field_1724) < this.radius.getValue()) {
         return attacked;
      }

      class_1657 before = this.locked;
      return before != null
            && nearest != null
            && before != nearest
            && before.method_5805()
            && !before.method_31481()
            && before.method_5739(this.mc.field_1724) <= this.radius.getValue()
            && before.method_6057(this.mc.field_1724) == this.seeOnly.getValue()
            && Math.abs(class_3532.method_15393(this.lastTargetYaw - this.mc.field_1724.method_36454())) < 25.0F
         ? before
         : nearest;
   }

   private void aim(class_1657 target, float tick, float delta) {
      class_243 eye = this.mc.field_1724.method_5836(tick);
      class_243 feet = this.posMode.isMode(AimAssist.PosMode.Normal) ? Mc.pos(target) : target.method_30950(tick);
      double height = target.method_17682();
      double half = target.method_17681() / 2.0;
      double level = target.method_5751() - (this.aimAt.isMode(AimAssist.AimMode.Head) ? 0.1 : this.aimAt.isMode(AimAssist.AimMode.Chest) ? 0.5 : 1.2);
      class_243 point = feet.method_1031(0.0, Math.max(0.1, level), 0.0);
      if (this.lookAtNearest.getValue()) {
         point = point.method_1031(Math.copySign(half * 0.95, eye.field_1352 - feet.field_1352), 0.0, Math.copySign(half * 0.95, eye.field_1350 - feet.field_1350));
      }

      this.driftAim(delta);
      float yawNow = this.mc.field_1724.method_36454();
      float pitchNow = this.mc.field_1724.method_36455();
      float targetYaw = yawTo(eye, point);
      float targetPitch = pitchTo(eye, point);
      class_243 drifted = point.method_1031(this.driftX, this.driftY, this.driftZ);
      float offYaw = class_3532.method_15393(yawTo(eye, drifted) - yawNow);
      float offPitch = pitchTo(eye, drifted) - pitchNow;
      if (Math.sqrt(offYaw * offYaw + offPitch * offPitch) > this.fov.getValueInt() / 2.0) {
         this.letGo();
         this.release(delta);
         return;
      }

      // Where the crosshair is, seen from the middle of his hitbox
      double away = Math.max(0.35, Math.hypot(feet.field_1352 - eye.field_1352, feet.field_1350 - eye.field_1350));
      float halfYaw = (float)Math.toDegrees(Math.atan(half * 1.1 / away));
      float besideYaw = class_3532.method_15393(yawNow - yawTo(eye, feet));
      float overPitch = pitchTo(eye, feet.method_1031(0.0, height, 0.0)) - pitchNow;
      float underPitch = pitchNow - pitchTo(eye, feet);
      float outside = Math.max(Math.abs(besideYaw) - halfYaw, Math.max(overPitch, underPitch));
      boolean on = outside <= 0.0F;
      boolean active = this.chanceActive && this.move;
      float free = this.hand.give(yawNow, pitchNow, offYaw, offPitch, delta);
      this.engage = approach(this.engage, active ? 1.0F : 0.0F, delta, active ? 5.5F : 9.0F);
      this.curYaw = approach(this.curYaw, this.yaw, delta, 4.0F);
      this.curPitch = approach(this.curPitch, this.pitch, delta, 4.0F);
      float turnYaw = 0.0F;
      float turnPitch = 0.0F;
      if (this.followed && delta > 0.0F) {
         // It goes along with him, unless the hand pulls hard the other way.
         float hand = class_3532.method_15393(yawNow - this.leftYaw) / delta;
         float held = 1.0F - Math.max(0.0F, Math.min(1.0F, (Math.signum(hand) == Math.signum(offYaw) ? 0.0F : Math.abs(hand) - 150.0F) / 250.0F));
         float grip = this.stick.getValueFloat() / 100.0F * this.engage * held * Math.max(0.0F, 1.0F - Math.max(0.0F, outside) / 10.0F);
         float most = 360.0F * delta;
         turnYaw = Math.max(-most, Math.min(most, class_3532.method_15393(targetYaw - this.lastTargetYaw))) * grip;
         turnPitch = Math.max(-most, Math.min(most, targetPitch - this.lastTargetPitch)) * grip;
      }

      this.lastTargetYaw = targetYaw;
      this.lastTargetPitch = targetPitch;
      this.followed = true;
      boolean slipping = this.slipLength > 0.0F;
      if (on && !slipping && this.engage > 0.6F && this.mistakes.getValue() > 0.0) {
         this.slipIn -= delta;
         if (this.slipIn <= 0.0F) {
            this.slip(besideYaw, halfYaw);
         }
      }

      float ease = this.lerp.isMode(AimAssist.LerpMode.Smoothstep) ? 7.0F : (this.lerp.isMode(AimAssist.LerpMode.EaseOut) ? 16.0F : 11.0F);
      boolean pullYaw = !slipping && (!this.stopAtTargetHorizontal.getValue() || !on);
      boolean pullPitch = !slipping && (!this.stopAtTargetVertical.getValue() || !on);
      this.velYaw = this.axis(this.velYaw, pullYaw ? offYaw : 0.0F, this.curYaw * PULL, ease, delta);
      this.velPitch = this.axis(this.velPitch, pullPitch ? offPitch : 0.0F, this.curPitch * PULL, ease, delta);
      turnYaw += clampTo(this.velYaw * delta, offYaw);
      turnPitch += clampTo(this.velPitch * delta, offPitch);
      if (slipping) {
         this.slipTime += delta;
         float now = slipShape(this.slipTime / this.slipLength);
         turnYaw += this.slipYaw * (now - this.slipDone);
         turnPitch += this.slipPitch * (now - this.slipDone);
         this.slipDone = now;
         if (this.slipTime >= this.slipLength) {
            this.slipLength = 0.0F;
            this.slipIn = this.untilSlip();
         }
      }

      turnYaw *= free;
      turnPitch *= free;
      if (this.yawAssist.getValue() && turnYaw != 0.0F) {
         this.mc.field_1724.method_36456(yawNow + turnYaw);
      }

      if (this.pitchAssist.getValue() && turnPitch != 0.0F) {
         this.mc.field_1724.method_36457(class_3532.method_15363(pitchNow + turnPitch, -90.0F, 90.0F));
      }

      this.leftYaw = this.mc.field_1724.method_36454();
      this.hand.left(this.leftYaw, this.mc.field_1724.method_36455());
   }

   /** Off to one side, just past the edge of the hitbox. Right in front of him that would be a wide swing, so it waits until there is room. */
   private void slip(float beside, float halfYaw) {
      float side = Math.abs(beside) > halfYaw * 0.15F ? Math.signum(beside) : Human.chance(0.5) ? 1.0F : -1.0F;
      float way = side * (halfYaw + (float)Human.uniform(0.7, 1.9)) - beside;
      if (Math.abs(way) > 16.0F) {
         this.slipIn = 0.5F;
         return;
      }

      this.slipYaw = way;
      this.slipPitch = (float)Human.uniform(-0.22, 0.22) * Math.abs(way);
      this.slipLength = (float)Human.uniform(0.24, 0.38);
      this.slipTime = 0.0F;
      this.slipDone = 0.0F;
   }

   private float untilSlip() {
      return (float)(60.0 / Math.max(1.0, this.mistakes.getValue()) * Human.uniform(0.5, 1.5));
   }

   /** Out, a moment there, and a little slower back: from 0 to 1 to 0. */
   private static float slipShape(float t) {
      float part = t < 0.35F ? t / 0.35F : t < 0.5F ? 1.0F : Math.max(0.0F, (1.0F - t) / 0.5F);
      return part * part * (3.0F - 2.0F * part);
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
      this.slipLength = 0.0F;
   }

   private void driftAim(float var1) {
      long var2 = System.currentTimeMillis();
      if (var2 >= this.driftNext) {
         this.driftTX = (float)Human.gauss(0.0, 0.09, -0.2, 0.2);
         this.driftTY = (float)Human.gauss(0.0, 0.12, -0.25, 0.25);
         this.driftTZ = (float)Human.gauss(0.0, 0.09, -0.2, 0.2);
         this.driftNext = var2 + (long)Human.uniform(350.0, 750.0);
      }

      float var4 = 1.0F - (float)Math.exp(-3.0F * var1);
      this.driftX = this.driftX + (this.driftTX - this.driftX) * var4;
      this.driftY = this.driftY + (this.driftTY - this.driftY) * var4;
      this.driftZ = this.driftZ + (this.driftTZ - this.driftZ) * var4;
   }

   private float frameDelta() {
      long var1 = System.nanoTime();
      float var3 = this.lastNanos == 0L ? 0.0F : (float)(var1 - this.lastNanos) / 1.0E9F;
      this.lastNanos = var1;
      return Math.max(0.0F, Math.min(0.05F, var3));
   }

   private void release(float var1) {
      this.engage = approach(this.engage, 0.0F, var1, 9.0F);
      this.velYaw = approach(this.velYaw, 0.0F, var1, 14.0F);
      this.velPitch = approach(this.velPitch, 0.0F, var1, 14.0F);
   }

   private float axis(float var1, float var2, float var3, float var4, float var5) {
      float var6 = var3 * 1.25F * this.engage;
      float var7 = var2 * var6;
      float var8 = (40.0F + 45.0F * var3) * this.engage;
      var7 = Math.max(-var8, Math.min(var8, var7));
      return approach(var1, var7, var5, var4);
   }

   private static float approach(float var0, float var1, float var2, float var3) {
      return var0 + (var1 - var0) * (1.0F - (float)Math.exp(-var3 * var2));
   }

   private static float clampTo(float var0, float var1) {
      if (var1 != 0.0F && Math.signum(var0) == Math.signum(var1)) {
         return Math.abs(var0) > Math.abs(var1) ? var1 : var0;
      } else {
         return Math.signum(var0) == Math.signum(var1) ? 0.0F : var0 * 0.5F;
      }
   }

   public float lerp(float var1, float var2, float var3) {
      return var2 + class_3532.method_15393(var3 - var2) * var1;
   }

   @Override
   public void onMouseMove(MouseMoveListener.MouseMoveEvent var1) {
      this.move = false;
      this.timer.reset();
   }

   public static enum AimMode {
      Head,
      Chest,
      Legs;
   }

   public static enum LerpMode {
      Normal,
      Smoothstep,
      EaseOut;
   }

   public static enum PosMode {
      Normal,
      Lerped;
   }
}
