package dev.lvstrng.FrTlean.cosmetics;

import net.minecraft.class_243;
import org.joml.Matrix4f;

/** How the game swings a cape, for the menu's stage: a point trails behind its wearer, and the further it is left behind the higher the cape flies. */
final class CapeSwing {
   static final Vfx.Box BOX = new Vfx.Box(-5.0F, 0.0F, -1.0F, 10.0F, 16.0F, 1.0F, 0.0F, 0);
   private class_243 trail;
   private class_243 before;
   private double walked;
   private double bob;
   private float lift;
   private float tip;

   void follow(class_243 at, double yaw, double delta) {
      if (this.trail == null || this.trail.method_1025(at) > 100.0) {
         this.trail = at;
         this.before = at;
      }

      double moved = at.method_1022(this.before);
      this.before = at;
      this.walked += moved * 0.6;
      this.bob += (Math.min(0.1, delta > 0.0 ? moved / delta / 20.0 : 0.0) - this.bob) * (1.0 - Math.exp(-10.2 * delta));
      // A quarter of the way every tick
      this.trail = at.method_1019(this.trail.method_1020(at).method_1021(Math.exp(-5.75 * delta)));
      class_243 left = this.trail.method_1020(at);
      double sin = Math.sin(Math.toRadians(yaw));
      double cos = -Math.cos(Math.toRadians(yaw));
      double back = Math.max(0.0, Math.min(150.0, (left.field_1352 * sin + left.field_1350 * cos) * 100.0));
      double aside = Math.max(-20.0, Math.min(20.0, (left.field_1352 * cos - left.field_1350 * sin) * 100.0));
      this.lift = (float)Math.toRadians(6.0 + back / 2.0 + Math.max(-6.0, Math.min(32.0, left.field_1351 * 10.0)) + Math.sin(this.walked * 6.0) * 32.0 * this.bob);
      this.tip = (float)Math.toRadians(aside / 2.0);
   }

   Matrix4f place(Matrix4f body) {
      return new Matrix4f(body).translate(0.0F, 0.0F, 0.125F).rotateX(this.lift).rotateZ(this.tip).rotateY((float)Math.PI - this.tip);
   }
}
