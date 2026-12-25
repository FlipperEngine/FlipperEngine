package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.cosmetics.Lights;
import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import flipperv2.rt.Draw;
import java.awt.Color;
import net.minecraft.class_332;

/** The Custom Crosshair and the Hit Marker, in the middle of the screen. */
public final class CrosshairHud {
   private static final Picture EYE = new Picture("gui/switch.png");
   private static final Picture DOT = new Picture("gui/dot.png");

   private CrosshairHud() {
   }

   private static boolean seen() {
      return FrTlean.mc.field_1690.method_31044().method_31034() && !FrTlean.mc.field_1690.field_1842;
   }

   /** Whether the game's own crosshair stays away. */
   public static boolean replaces() {
      return Light.on(Light.Kind.CROSSHAIR) != null;
   }

   public static void draw(class_332 context) {
      Light cross = Light.on(Light.Kind.CROSSHAIR);
      Light marker = Light.on(Light.Kind.HIT_MARKER);
      double since = Lights.sinceHit();
      if (!seen() || cross == null && (marker == null || since > marker.time())) {
         return;
      }

      float width = FrTlean.mc.method_22683().method_4489();
      float height = FrTlean.mc.method_22683().method_4506();
      float unit = Math.max(1.0F, height / 540.0F);
      float x = Math.round(width / 2.0F);
      float y = Math.round(height / 2.0F);
      Draw.begin(context);
      if (cross != null) {
         crosshair(context, cross, x, y, unit * cross.size());
      }

      if (marker != null) {
         marker(context, marker, x, y, unit, since, Lights.lastWasCritical());
      }

      Draw.end(context);
   }

   /** On the menu's stage: the crosshair itself, or the game's plain one with the mark of a hit so many seconds ago. */
   public static void stage(class_332 context, Light light, float x, float y, float unit, double since, boolean critical) {
      if (light.kind() == Light.Kind.CROSSHAIR) {
         crosshair(context, light, x, y, unit * light.size());
         return;
      }

      Color plain = new Color(1.0F, 1.0F, 1.0F, 0.85F);
      line(context, x - 4.5F * unit, y, x + 4.5F * unit, y, unit, plain, null);
      line(context, x, y - 4.5F * unit, x, y + 4.5F * unit, unit, plain, null);
      marker(context, light, x, y, unit, since, critical);
   }

   private static void marker(class_332 context, Light marker, float x, float y, float unit, double since, boolean critical) {
      if (since <= marker.time()) {
         // Out in a moment, then it only fades.
         float t = (float)(since / marker.time());
         float out = 1.0F - (float)Math.pow(1.0F - Math.min(1.0F, t * 2.5F), 3.0);
         float alpha = 1.0F - t * t;
         float from = (4.0F + 4.0F * out) * unit * marker.size();
         float to = from + (critical ? 8.0F : 5.5F) * unit * marker.size();
         Color ink = color(marker, alpha, critical ? 0.5 : 0.0);

         for (int i = 0; i < 4; i++) {
            float sx = i % 2 == 0 ? 0.7071F : -0.7071F;
            float sy = i < 2 ? 0.7071F : -0.7071F;
            line(context, x + sx * from, y + sy * from, x + sx * to, y + sy * to, 1.5F * unit, ink, new Color(0.0F, 0.0F, 0.0F, 0.45F * alpha));
         }
      }
   }

   private static Color color(Light light, float alpha, double phase) {
      return new Color(Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))) << 24 | light.tint().at(phase), true);
   }

   private static void line(class_332 context, float x1, float y1, float x2, float y2, float wide, Color ink, Color edge) {
      float[] at = {x1, y1, (x1 + x2) / 2.0F, (y1 + y2) / 2.0F, x2, y2};
      if (edge != null) {
         float dx = (x2 - x1) / (float)Math.hypot(x2 - x1, y2 - y1) * wide * 0.6F;
         float dy = (y2 - y1) / (float)Math.hypot(x2 - x1, y2 - y1) * wide * 0.6F;
         ClickGui.stroke(context, edge, new float[]{x1 - dx, y1 - dy, at[2], at[3], x2 + dx, y2 + dy}, 3, wide * 2.2F, wide * 2.2F);
      }

      ClickGui.stroke(context, ink, at, 3, wide, wide);
   }

   private static void crosshair(class_332 context, Light light, float x, float y, float unit) {
      Color ink = color(light, 1.0F, System.nanoTime() / 4.0E9);
      Color edge = light.flag() ? new Color(0, 0, 0, 150) : null;
      float gap = light.time() * unit;
      float wide = Math.max(1.0F, 1.5F * unit);
      Light.Cross style = light.style();
      switch (style) {
         case Cross -> {
            for (int i = 0; i < 4; i++) {
               int dx = i == 0 ? 1 : i == 1 ? -1 : 0;
               int dy = i == 2 ? 1 : i == 3 ? -1 : 0;
               line(context, x + dx * gap, y + dy * gap, x + dx * (gap + 5.0F * unit), y + dy * (gap + 5.0F * unit), wide, ink, edge);
            }
         }
         case Dot -> spot(context, x, y, 2.2F * unit, ink, edge);
         case Circle -> {
            float radius = gap + 2.5F * unit;
            float[] ring = new float[66];

            for (int i = 0; i < 33; i++) {
               ring[i * 2] = x + (float)Math.cos(i * Math.PI / 16.0) * radius;
               ring[i * 2 + 1] = y + (float)Math.sin(i * Math.PI / 16.0) * radius;
            }

            if (edge != null) {
               ClickGui.stroke(context, edge, ring, 33, wide * 2.2F, wide * 2.2F);
            }

            ClickGui.stroke(context, ink, ring, 33, wide, wide);
            spot(context, x, y, 1.1F * unit, ink, null);
         }
         case Arrow -> {
            line(context, x - 5.0F * unit, y + (gap + 5.0F * unit), x, y + gap, wide, ink, edge);
            line(context, x, y + gap, x + 5.0F * unit, y + (gap + 5.0F * unit), wide, ink, edge);
            spot(context, x, y, 1.1F * unit, ink, edge);
         }
         case Eye -> {
            // The eye of the menu, wide open
            float size = 20.0F * unit;
            float u = 11.0F / 12.0F;
            if (edge != null) {
               EYE.draw(context, x - size / 2.0F + unit * 0.6F, y - size / 2.0F + unit * 0.6F, size, size, u, 0.0F, 1.0F, 1.0F, 0.0F, edge.getRGB());
            }

            EYE.draw(context, x - size / 2.0F, y - size / 2.0F, size, size, u, 0.0F, 1.0F, 1.0F, 0.0F, ink.getRGB());
         }
      }
   }

   private static void spot(class_332 context, float x, float y, float radius, Color ink, Color edge) {
      if (edge != null) {
         float far = radius * 1.5F;
         DOT.draw(context, x - far, y - far, far * 2.0F, far * 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, edge.getRGB());
      }

      DOT.draw(context, x - radius, y - radius, radius * 2.0F, radius * 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, ink.getRGB());
   }
}
