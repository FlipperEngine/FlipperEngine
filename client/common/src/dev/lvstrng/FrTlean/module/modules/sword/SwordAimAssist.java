package dev.lvstrng.FrTlean.module.modules.sword;

import flipperv2.rt.Mc;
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
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.Hand;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.MathUtils;
import dev.lvstrng.FrTlean.utils.RotationUtils;
import dev.lvstrng.FrTlean.utils.TimerUtils;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import dev.lvstrng.FrTlean.utils.rotation.Rotation;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_3966;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class SwordAimAssist extends Module implements HudListener, MouseMoveListener {
   private final BooleanSetting stickyAim = new BooleanSetting(EncryptedString.of("Sticky Aim"), true)
      .setDescription(EncryptedString.of("Aims only at the player you hit last with your own mouse. Off: at the nearest one"));
   private final BooleanSetting onlyWeapon = new BooleanSetting(EncryptedString.of("Only Weapon"), true);
   private final BooleanSetting onLeftClick = new BooleanSetting(EncryptedString.of("On Left Click"), false)
      .setDescription(EncryptedString.of("Only gets triggered if holding down left click"));
   private final ModeSetting<SwordAimAssist.AimMode> aimAt = new ModeSetting<>(
      EncryptedString.of("Aim At"), SwordAimAssist.AimMode.Head, SwordAimAssist.AimMode.class
   );
   private final BooleanSetting stopAtTargetVertical = new BooleanSetting(EncryptedString.of("Stop at Target Vert"), true)
      .setDescription(EncryptedString.of("Stops vertically assisting if already aiming at the entity, helps bypass anti-cheat"));
   private final BooleanSetting stopAtTargetHorizontal = new BooleanSetting(EncryptedString.of("Stop at Target Horiz"), false)
      .setDescription(EncryptedString.of("Stops horizontally assisting if already aiming at the entity, helps bypass anti-cheat"));
   private final NumberSetting radius = new NumberSetting(EncryptedString.of("Radius"), 0.1, 6.0, 5.0, 0.1);
   private final BooleanSetting seeOnly = new BooleanSetting(EncryptedString.of("See Only"), true);
   private final BooleanSetting lookAtNearest = new BooleanSetting(EncryptedString.of("Look at Nearest"), false);
   private final NumberSetting fov = new NumberSetting(EncryptedString.of("FOV"), 5.0, 360.0, 180.0, 1.0);
   private final MinMaxSetting pitchSpeed = new MinMaxSetting(EncryptedString.of("Vertical Speed"), 0.0, 10.0, 0.1, 5.0, 7.5);
   private final MinMaxSetting yawSpeed = new MinMaxSetting(EncryptedString.of("Horizontal Speed"), 0.0, 10.0, 0.1, 5.5, 8.0);
   private final NumberSetting speedChange = new NumberSetting(EncryptedString.of("Speed Delay"), 0.0, 1000.0, 250.0, 1.0)
      .setDescription(EncryptedString.of("Time in milliseconds to wait after resetting random speed"));
   private final NumberSetting randomization = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 100.0, 1.0);
   private final BooleanSetting yawAssist = new BooleanSetting(EncryptedString.of("Horizontal"), true);
   private final BooleanSetting pitchAssist = new BooleanSetting(EncryptedString.of("Vertical"), true);
   private final NumberSetting waitFor = new NumberSetting(EncryptedString.of("Wait on Move"), 0.0, 1000.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("After you move your mouse aim assist will stop working for the selected amount of time"));
   private final ModeSetting<SwordAimAssist.LerpMode> lerp = new ModeSetting<>(
         EncryptedString.of("Lerp"), SwordAimAssist.LerpMode.Normal, SwordAimAssist.LerpMode.class
      )
      .setDescription(EncryptedString.of("Linear interpolation to use to rotate"));
   private final ModeSetting<SwordAimAssist.PosMode> posMode = new ModeSetting<>(
         EncryptedString.of("Pos mode"), SwordAimAssist.PosMode.Normal, SwordAimAssist.PosMode.class
      )
      .setDescription(EncryptedString.of("Precision of the target position"));
   private final BooleanSetting skipLowSwords = new BooleanSetting(EncryptedString.of("No Weak Swords"), false)
      .setDescription(
         EncryptedString.of("Won't aim while you are holding a wooden, stone, iron or golden sword. Diamond, netherite and every other weapon still work")
      );
   private final Hand hand = new Hand(1.5F, 0.3F);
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

   public SwordAimAssist() {
      super(EncryptedString.of("AimAssist"), EncryptedString.of("Hit somebody and it helps your crosshair stay with him. It gives way to every move of your mouse"), -1, Category.SWORD);
      this.addSettings(
         new Setting[]{
            this.stickyAim,
            this.onlyWeapon,
            this.onLeftClick,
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

      if (this.mc.field_1724 != null
         && this.mc.field_1755 == null
         && (Have.crystals() && FrTlean.INSTANCE.getModuleManager().getModule(AimAssist.class).isEnabled() || this.hand.breaksWeb())) {
         // The one for crystals has the crosshair now, or he wants out of a web.
         this.engage = 0.0F;
         this.velYaw = 0.0F;
         this.velPitch = 0.0F;
         this.hand.forget();
      } else if (this.mc.field_1724 != null
         && this.mc.field_1755 == null
         && (
            !this.onlyWeapon.getValue()
               || Mc.isSword(this.mc.field_1724.method_6047().method_7909())
               || this.mc.field_1724.method_6047().method_7909() instanceof class_1743
         )
         && (!this.onLeftClick.getValue() || GLFW.glfwGetMouseButton(this.mc.method_22683().method_4490(), 0) == 1)) {
         class_1657 var3 = this.stickyAim.getValue()
            ? this.rival()
            : WorldUtils.findNearestPlayer(this.mc.field_1724, this.radius.getValueFloat(), this.seeOnly.getValue(), true);

         if (var3 != null) {
            if (this.resetSpeed.delay(this.speedChange.getValueFloat())) {
               this.pitch = this.pitchSpeed.getRandomValueFloat();
               this.yaw = this.yawSpeed.getRandomValueFloat();
               this.chanceActive = MathUtils.randomInt(1, 101) <= Math.max(1, this.randomization.getValueInt());
               this.resetSpeed.reset();
            }

            class_243 var17 = this.posMode.isMode(SwordAimAssist.PosMode.Normal)
               ? Mc.pos(var3)
               : var3.method_30950(class_9779.field_51956.method_60637(true));
            if (this.aimAt.isMode(SwordAimAssist.AimMode.Chest)) {
               var17 = var17.method_1031(0.0, -0.5, 0.0);
            } else if (this.aimAt.isMode(SwordAimAssist.AimMode.Legs)) {
               var17 = var17.method_1031(0.0, -1.2, 0.0);
            }

            if (this.lookAtNearest.getValue()) {
               double var19 = this.mc.field_1724.method_23317() - var3.method_23317() > 0.0 ? 0.08 : -0.08;
               double var7 = this.mc.field_1724.method_23321() - var3.method_23321() > 0.0 ? 0.08 : -0.08;
               var17 = var17.method_1031(var19, 0.0, var7);
            }

            this.driftAim(var2);
            var17 = var17.method_1031(this.driftX, this.driftY, this.driftZ);
            Rotation var20 = RotationUtils.getDirection(this.mc.field_1724, var17);
            double var6 = RotationUtils.getAngleToRotation(var20);
            if (var6 > this.fov.getValueInt() / 2.0) {
               this.release(var2);
               return;
            }

            boolean var8 = WorldUtils.getHitResult(this.radius.getValue()) instanceof class_3966 var9 && var9.method_17782() == var3;
            boolean var21 = this.chanceActive && this.move;
            this.engage = approach(this.engage, var21 ? 1.0F : 0.0F, var2, var21 ? 5.5F : 9.0F);
            this.curYaw = approach(this.curYaw, this.yaw, var2, 4.0F);
            this.curPitch = approach(this.curPitch, this.pitch, var2, 4.0F);
            float var22 = this.lerp.isMode(SwordAimAssist.LerpMode.Smoothstep) ? 7.0F : (this.lerp.isMode(SwordAimAssist.LerpMode.EaseOut) ? 16.0F : 11.0F);
            float var11 = class_3532.method_15393((float)var20.yaw() - this.mc.field_1724.method_36454());
            float var12 = (float)var20.pitch() - this.mc.field_1724.method_36455();
            boolean var13 = this.yawAssist.getValue() && (!this.stopAtTargetHorizontal.getValue() || !var8);
            boolean var14 = this.pitchAssist.getValue() && (!this.stopAtTargetVertical.getValue() || !var8);
            this.velYaw = this.axis(this.velYaw, var13 ? var11 : 0.0F, this.curYaw, var22, var2);
            this.velPitch = this.axis(this.velPitch, var14 ? var12 : 0.0F, this.curPitch, var22, var2);
            float free = this.hand.give(this.mc.field_1724.method_36454(), this.mc.field_1724.method_36455(), var11, var12, var2);
            float var15 = clampTo(this.velYaw * var2, var11) * free;
            float var16 = clampTo(this.velPitch * var2, var12) * free;
            if (var15 != 0.0F) {
               this.mc.field_1724.method_36456(this.mc.field_1724.method_36454() + var15);
            }

            if (var16 != 0.0F) {
               this.mc.field_1724.method_36457(class_3532.method_15363(this.mc.field_1724.method_36455() + var16, -90.0F, 90.0F));
            }

            this.hand.left(this.mc.field_1724.method_36454(), this.mc.field_1724.method_36455());
         } else {
            this.release(var2);
         }
      }
   }

   private class_1657 rival() {
      class_1657 rival = Fight.rival();
      return rival != null
            && rival.method_5739(this.mc.field_1724) <= this.radius.getValue()
            && rival.method_6057(this.mc.field_1724) == this.seeOnly.getValue()
         ? rival
         : null;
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
      this.hand.forget();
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

   public static double easeOutBackDegrees(double var0, double var2, float var4) {
      double var5 = 1.70158;
      double var7 = 2.70158;
      double var9 = 1.0 - Math.pow(1.0 - var4, 3.0);
      return var0 + class_3532.method_15338(var2 - var0) * (1.0 + var7 * Math.pow(var9 - 1.0, 3.0) + var5 * Math.pow(var9 - 1.0, 2.0));
   }

   public double smoothStepLerp(double var1, double var3, double var5) {
      var1 = Math.max(0.0, Math.min(1.0, var1));
      double var7 = var1 * var1 * (3.0 - 2.0 * var1);
      return var3 + class_3532.method_15338(var5 - var3) * var7;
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
