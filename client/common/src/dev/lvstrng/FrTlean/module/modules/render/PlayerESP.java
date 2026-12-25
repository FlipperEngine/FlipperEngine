package dev.lvstrng.FrTlean.module.modules.render;

import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.RenderUtils;
import dev.lvstrng.FrTlean.utils.Utils;
import java.awt.Color;
import net.minecraft.class_1657;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_9779;

public final class PlayerESP extends Module implements GameRenderListener {
   private final NumberSetting alpha = new NumberSetting(EncryptedString.of("Alpha"), 0.0, 255.0, 100.0, 1.0);
   private final NumberSetting width = new NumberSetting(EncryptedString.of("Line width"), 1.0, 10.0, 1.0, 1.0);
   private final BooleanSetting healthBar = new BooleanSetting(EncryptedString.of("Health Bar"), true)
      .setDescription(EncryptedString.of("Shows a green bar beside the box with the enemy's health"));
   private final NumberSetting range = new NumberSetting(EncryptedString.of("Range"), 0.0, 256.0, 256.0, 1.0)
      .setDescription(EncryptedString.of("Maximum distance in blocks to render players"));
   private final BooleanSetting showInvisible = new BooleanSetting(EncryptedString.of("Show Invisible"), true)
      .setDescription(EncryptedString.of("Also renders invisible players"));
   private final BooleanSetting filledBox = new BooleanSetting(EncryptedString.of("Filled Box"), false)
      .setDescription(EncryptedString.of("Renders a translucent box inside the outline"));
   private final NumberSetting fillAlpha = new NumberSetting(EncryptedString.of("Fill Alpha"), 0.0, 255.0, 60.0, 1.0);
   private final BooleanSetting tracers = new BooleanSetting(EncryptedString.of("Tracers"), false)
      .setDescription(EncryptedString.of("Draws a line from you to each player"));
   private final ModeSetting<PlayerESP.TracerMode> tracerMode = new ModeSetting<>(
      EncryptedString.of("Tracer Mode"), PlayerESP.TracerMode.Center, PlayerESP.TracerMode.class
   );
   private final BooleanSetting circleEffect = new BooleanSetting(EncryptedString.of("Circle Effect"), false)
      .setDescription(EncryptedString.of("Animated ring that rises and falls around each player"));
   private final NumberSetting circleSpeed = new NumberSetting(EncryptedString.of("Circle Speed"), 1.0, 10.0, 3.0, 0.5);
   private final BooleanSetting circleTrail = new BooleanSetting(EncryptedString.of("Circle Trail"), false)
      .setDescription(EncryptedString.of("Leaves a fading moving trail behind the ring"));
   private final NumberSetting trailLength = new NumberSetting(EncryptedString.of("Trail Length"), 2.0, 30.0, 10.0, 1.0);
   private final NumberSetting circleRed = new NumberSetting(EncryptedString.of("Circle Red"), 0.0, 255.0, 255.0, 1.0);
   private final NumberSetting circleGreen = new NumberSetting(EncryptedString.of("Circle Green"), 0.0, 255.0, 210.0, 1.0);
   private final NumberSetting circleBlue = new NumberSetting(EncryptedString.of("Circle Blue"), 0.0, 255.0, 0.0, 1.0);
   private final NumberSetting circleAlpha = new NumberSetting(EncryptedString.of("Circle Alpha"), 0.0, 255.0, 220.0, 1.0);
   private final NumberSetting trailRed = new NumberSetting(EncryptedString.of("Trail Red"), 0.0, 255.0, 255.0, 1.0);
   private final NumberSetting trailGreen = new NumberSetting(EncryptedString.of("Trail Green"), 0.0, 255.0, 150.0, 1.0);
   private final NumberSetting trailBlue = new NumberSetting(EncryptedString.of("Trail Blue"), 0.0, 255.0, 0.0, 1.0);

   public PlayerESP() {
      super(EncryptedString.of("Player ESP"), EncryptedString.of("Renders players through walls as a box with a health bar"), -1, Category.RENDER);
      this.addSettings(
         new Setting[]{
            this.alpha,
            this.width,
            this.healthBar,
            this.range,
            this.showInvisible,
            this.filledBox,
            this.fillAlpha,
            this.tracers,
            this.tracerMode,
            this.circleEffect,
            this.circleSpeed,
            this.circleTrail,
            this.trailLength,
            this.circleRed,
            this.circleGreen,
            this.circleBlue,
            this.circleAlpha,
            this.trailRed,
            this.trailGreen,
            this.trailBlue
         }
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(GameRenderListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(GameRenderListener.class, this);
      super.onDisable();
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent event) {
      for (class_1657 class_1657 : this.mc.field_1687.method_18456()) {
         if (class_1657 != this.mc.field_1724
            && (this.showInvisible.getValue() || !class_1657.method_5767())
            && (this.range.getValueInt() >= 256 || !(class_1657.method_5858(this.mc.field_1724) > (double)this.range.getValueInt() * this.range.getValueInt()))
            )
          {
            this.renderBox(class_1657, event.matrices);
            if (this.circleEffect.getValue()) {
               class_243 class_243 = class_1657.method_30950(class_9779.field_51956.method_60637(true));
               double d0 = System.currentTimeMillis() / 1000.0;
               double d1 = this.circleSpeed.getValueFloat();
               double d2 = (Math.sin(d0 * d1) + 1.0) / 2.0 * class_1657.method_17682();
               Color color = new Color(
                  class_3532.method_15340(this.circleRed.getValueInt(), 0, 255),
                  class_3532.method_15340(this.circleGreen.getValueInt(), 0, 255),
                  class_3532.method_15340(this.circleBlue.getValueInt(), 0, 255),
                  Math.max(this.circleAlpha.getValueInt(), 60)
               );
               RenderUtils.renderCircle3D(event.matrices, color, class_243, class_1657.method_17681() / 2.0 + 0.4, d2);
               if (this.circleTrail.getValue()) {
                  int i = this.trailLength.getValueInt();

                  for (int j = 1; j <= i; j++) {
                     double d3 = d0 - j * 0.035;
                     double d4 = (Math.sin(d3 * d1) + 1.0) / 2.0 * class_1657.method_17682();
                     double d5 = (class_1657.method_17681() / 2.0 + 0.4) * (1.0 - 0.018 * j);
                     int k = (int)(Math.max(this.circleAlpha.getValueInt(), 60) * (1.0 - (double)j / i) * 0.7);
                     Color color1 = new Color(
                        class_3532.method_15340(this.trailRed.getValueInt(), 0, 255),
                        class_3532.method_15340(this.trailGreen.getValueInt(), 0, 255),
                        class_3532.method_15340(this.trailBlue.getValueInt(), 0, 255),
                        Math.max(k, 0)
                     );
                     RenderUtils.renderCircle3D(event.matrices, color1, class_243, d5, d4);
                  }
               }
            }

            if (this.tracers.getValue()) {
               class_243 class_243 = class_1657.method_30950(class_9779.field_51956.method_60637(true));
               switch ((PlayerESP.TracerMode)this.tracerMode.getMode()) {
                  case Head:
                     class_243 = class_243.method_1031(0.0, class_1657.method_17682(), 0.0);
                     break;
                  case Center:
                     class_243 = class_243.method_1031(0.0, class_1657.method_17682() / 2.0F, 0.0);
                  case Feet:
               }

               Color color2 = Utils.getMainColor(Math.max(this.alpha.getValueInt(), 120), 1);
               RenderUtils.renderTracer(event.matrices, color2, this.mc.field_1724.method_30950(class_9779.field_51956.method_60637(true)), class_243);
            }
         }
      }
   }

   private void renderBox(class_1657 e, class_4587 stack) {
      Color color = Utils.getMainColor(this.alpha.getValueInt(), 1);
      stack.method_22903();
      float yaw = this.mc.field_1773.method_19418().method_19330();
      class_243 class_243x = e.method_30950(class_9779.field_51956.method_60637(true)).method_1020(RenderUtils.getCameraPos());
      RenderUtils.toCamera(stack);
      float f = (float)class_243x.field_1352;
      float f1 = (float)class_243x.field_1351;
      float f2 = (float)class_243x.field_1350;
      float f3 = e.method_17682();
      double d0 = Math.toRadians(-yaw + 90.0F);
      float f4 = (float)(Math.sin(d0) * (e.method_17681() / 1.7));
      float f5 = (float)(Math.cos(d0) * (e.method_17681() / 1.7));
      float f6 = color.brighter().getRed() / 255.0F;
      float f7 = color.brighter().getGreen() / 255.0F;
      float f8 = color.brighter().getBlue() / 255.0F;
      float f9 = color.brighter().getAlpha() / 255.0F;
      if (this.filledBox.getValue()) {
         RenderUtils.renderFilledBox(
            stack,
            f - f4,
            f1,
            f2 - f5,
            f + f4,
            f1 + f3,
            f2 + f5,
            new Color(
               f6 == 0.0F ? 0 : (int)(f6 * 255.0F),
               f7 == 0.0F ? 0 : (int)(f7 * 255.0F),
               f8 == 0.0F ? 0 : (int)(f8 * 255.0F),
               Math.max(this.fillAlpha.getValueInt(), 0)
            )
         );
      }

      Color line = new Color(f6, f7, f8, f9);
      class_243[] corners = {
         new class_243(f + f4, f1, f2 + f5), new class_243(f - f4, f1, f2 - f5), new class_243(f - f4, f1 + f3, f2 - f5), new class_243(f + f4, f1 + f3, f2 + f5)
      };

      for (int i = 0; i < 4; i++) {
         RenderUtils.renderLine(stack, line, corners[i], corners[(i + 1) % 4], this.width.getValueInt());
      }

      if (this.healthBar.getValue()) {
         float f10 = class_3532.method_15363(e.method_6032() / e.method_6063(), 0.0F, 1.0F);
         float f11 = (float)(e.method_17681() / 1.7) + 0.3F;
         float f12 = 0.12F;
         float f13 = f + (float)(Math.sin(d0) * f11);
         float f14 = f2 + (float)(Math.cos(d0) * f11);
         float f15 = f + (float)(Math.sin(d0) * (f11 + f12));
         float f16 = f2 + (float)(Math.cos(d0) * (f11 + f12));
         RenderUtils.renderFilledBox(stack, f13, f1, f14, f15, f1 + f3 * f10, f16, new Color(0, 255, 0, Math.max(this.alpha.getValueInt(), 120)));
      }

      stack.method_22909();
   }

   public static enum TracerMode {
      Head,
      Center,
      Feet;
   }
}
