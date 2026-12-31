package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.EyeScreen;
import flipperengine.eye.EyeMotion;
import flipperv2.rt.Draw;
import java.util.Map;
import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_437;
import net.minecraft.class_442;
import net.minecraft.class_500;

/** The eye behind the title screen, where it watches the player walk in, and behind the server list, where it watches the mouse. */
public final class MenuEye {
   private static final EyeMotion MOTION = new EyeMotion();
   private static Puppet puppet = new Puppet();
   private static final StarRoom STARS = new StarRoom();
   private static long last;

   private MenuEye() {
   }

   static boolean covers(class_437 screen) {
      return EyeScreen.on() && (screen instanceof class_442 || screen instanceof class_500);
   }

   public static boolean hidesLogo() {
      return covers(FrTlean.mc.field_1755);
   }

   /** @return whether the game's own background should stay away */
   public static boolean background(class_437 screen, class_332 context) {
      if (!covers(screen)) {
         return false;
      }

      long now = System.nanoTime();
      double delta = (now - last) / 1.0E9;
      last = now;
      if (delta > 0.5) {
         // Just arrived here: the eye wakes up and the player walks in.
         MOTION.place(EyeMotion.Mood.CALM, 0.0);
         puppet = new Puppet();
      }

      delta = Math.min(0.05, delta);
      float width = FrTlean.mc.method_22683().method_4489();
      float height = FrTlean.mc.method_22683().method_4506();
      boolean title = screen instanceof class_442;
      if (title) {
         MOTION.update(delta, puppet.side(), 0.55);
      } else {
         MOTION.update(delta, mouse(FrTlean.mc.field_1729.method_1603(), FrTlean.mc.method_22683().method_4480()), mouse(FrTlean.mc.field_1729.method_1604(), FrTlean.mc.method_22683().method_4507()));
      }

      MenuStyle style = MenuStyle.current();
      Draw.begin(context);
      EyeView.room(context, style.paper, 1.0F);
      if (style.dark()) {
         STARS.draw(context, width, height, (float)delta, (float)MOTION.lookX(), (float)MOTION.lookY(), 0.0F, 1.0F);
      }

      if (title) {
         // The eye and the name share whatever is left above the first button, at any GUI scale and with buttons of other mods.
         float edge = height * 0.018F;
         float space = firstButton(screen, height) - edge * 2.0F;
         float size = Math.min(height * 0.056F, space * 0.16F);
         // How much of its picture an eye fills, and how far its middle is below the top of that.
         float filled = 0.70F;
         float middle = 0.385F;
         float eye = Math.min(Math.min((space - size * 1.3F) / filled, height * 0.64F), width / 1.5F);
         EyeView.draw(context, MOTION, width / 2.0F, edge + (space - size * 1.3F - eye * filled) / 2.0F + eye * middle, eye, 1.0F, 1.0F, style.iris());
         EyeView.shade(context, false, style.dark() ? 0.0F : 1.0F);
         String name = flipperengine.news.Updates.NAME;
         float line = edge + space - size * 0.46F;
         style.display.draw(context, name, width / 2.0F - style.display.width(name, size) / 2.0F, line, size, style.ink.getRGB());
         float beside = Math.max(width * 0.76F, (width + rightEdge(screen, width)) / 2.0F);
         double lookX = (FrTlean.mc.field_1729.method_1603() / Math.max(1, FrTlean.mc.method_22683().method_4480()) - beside / width) * 2.4;
         double lookY = (FrTlean.mc.field_1729.method_1604() / Math.max(1, FrTlean.mc.method_22683().method_4507()) - 0.50) * 2.0;
         puppet.draw(context, delta, width, height, Math.min(width * 0.87F, beside), Math.max(-1.0, Math.min(1.0, lookX)), Math.max(-1.0, Math.min(1.0, lookY)));
      } else {
         EyeView.draw(context, MOTION, width / 2.0F, height * 0.50F, Math.min(height * 0.98F, width / 1.5F), 1.0F, 1.0F, style.iris());
         EyeView.shade(context, false, style.dark() ? 0.0F : 1.0F);
         // The list, its grey descriptions and the title are all light.
         EyeView.cover(context, 0.55F);
      }

      Draw.end(context);
      return true;
   }

   private static float firstButton(class_437 screen, float height) {
      float scale = (float)FrTlean.mc.method_22683().method_4495();
      float top = height * 0.6F;

      for (Object child : screen.method_25396()) {
         // Small icon buttons that other mods put in the corners do not count.
         if (child instanceof class_339 button && button.field_22764 && button.method_25368() >= 90) {
            top = Math.min(top, button.method_46427() * scale);
         }
      }

      return Math.max(height * 0.12F, top);
   }

   /** Where the buttons in the middle end. */
   private static float rightEdge(class_437 screen, float width) {
      float scale = (float)FrTlean.mc.method_22683().method_4495();
      float right = width * 0.5F;

      for (Object child : screen.method_25396()) {
         if (child instanceof class_339 button && button.field_22764 && button.method_46426() * scale < width * 0.7F) {
            right = Math.max(right, (button.method_46426() + button.method_25368()) * scale);
         }
      }

      return right;
   }

   private static double mouse(double at, int size) {
      return at / Math.max(1, size) * 2.0 - 1.0;
   }
}
