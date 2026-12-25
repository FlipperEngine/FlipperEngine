package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.utils.RenderUtils;
import flipperv2.rt.Bridge;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.lang.invoke.MethodHandle;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.class_332;
import net.minecraft.class_339;

/** Black glass in place of the game's grey buttons, on the screens that show the eye. */
public final class GlassButton {
   private static final MethodHandle ALPHA = Bridge.mh(GlassButton.class, 0, "net/minecraft/class_339", "field_22765", "F", "(Lnet/minecraft/class_339;)F");
   private static final Picture GLASS = new Picture("gui/glass.png");
   private static final Picture LIT = new Picture("gui/glass-on.png");
   private static final Map<class_339, Glow> GLOWS = new WeakHashMap<>();

   private static final class Glow {
      float on;
      long last = System.nanoTime();
   }

   private GlassButton() {
   }

   /** @return whether glass was drawn, so the game's own button should stay away */
   public static boolean draw(class_332 context, class_339 button) {
      if (!MenuEye.covers(FrTlean.mc.field_1755) && !ServerEye.isShown()) {
         return false;
      }

      Glow glow = GLOWS.computeIfAbsent(button, key -> new Glow());
      long now = System.nanoTime();
      float target = button.field_22763 && button.method_25367() ? 1.0F : 0.0F;
      glow.on += (target - glow.on) * (1.0F - (float)Math.exp(-Math.min(0.1, (now - glow.last) / 1.0E9) * (target > glow.on ? 26.0 : 13.0)));
      glow.last = now;

      float scale = (float)FrTlean.mc.method_22683().method_4495();
      float x = button.method_46426() * scale;
      float y = button.method_46427() * scale;
      float w = button.method_25368() * scale;
      float h = button.method_25364() * scale;
      float alpha = alpha(button) * (button.field_22763 ? 1.0F : 0.5F);
      Draw.begin(context);
      if (!MenuStyle.current().dark()) {
         // Black enough on a white room too.
         RenderUtils.renderRoundedQuad(Draw.pose(context), new Color(0.0F, 0.0F, 0.0F, 0.72F * alpha), x + 1.0F, y + 1.0F, x + w - 1.0F, y + h - 1.0F, h * 0.28F, 12.0);
      }

      boolean drawn = slab(context, GLASS, x, y, w, h, alpha);

      // Always asked for, so that it is loaded by the time the mouse is there.
      slab(context, LIT, x, y, w, h, alpha * glow.on);
      Draw.end(context);
      return drawn;
   }

   /** @return whether the name was drawn; not when these letters lack a sign of it or it is too long, the game then writes it */
   public static boolean name(class_332 context, class_339 button) {
      String name = button.method_25369().getString();
      UiFont font = UiFont.HOST_BOLD;
      if (!font.has(name)) {
         return false;
      }

      float scale = (float)FrTlean.mc.method_22683().method_4495();
      float w = button.method_25368() * scale;
      float h = button.method_25364() * scale;
      float size = h * 0.46F;
      float room = w - h * 0.4F;
      float wide = font.width(name, size);
      if (wide > room) {
         size *= room / wide;
         wide = room;
         if (size < h * 0.34F) {
            return false;
         }
      }

      int alpha = Math.round(255.0F * alpha(button) * (button.field_22763 ? 1.0F : 0.42F));
      Draw.begin(context);
      font.draw(context, name, button.method_46426() * scale + (w - wide) / 2.0F, button.method_46427() * scale + h / 2.0F, size, alpha << 24 | 0xF6F6F7);
      Draw.end(context);
      return true;
   }

   /** The two ends keep their shape, only the middle is stretched. */
   private static boolean slab(class_332 context, Picture picture, float x, float y, float w, float h, float alpha) {
      float cap = Math.min(h, w) / 2.0F;
      return picture.draw(context, x, y, cap, h, 0.0F, 0.0F, 0.25F, 1.0F, 0.0F, alpha)
         && (w <= h || picture.draw(context, x + cap, y, w - cap * 2.0F, h, 0.25F, 0.0F, 0.75F, 1.0F, 0.0F, alpha))
         && picture.draw(context, x + w - cap, y, cap, h, 0.75F, 0.0F, 1.0F, 1.0F, 0.0F, alpha);
   }

   private static float alpha(class_339 button) {
      try {
         return (float)ALPHA.invokeExact(button);
      } catch (Throwable e) {
         return 1.0F;
      }
   }
}
