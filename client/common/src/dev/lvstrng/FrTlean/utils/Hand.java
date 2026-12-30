package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import net.minecraft.class_2246;
import net.minecraft.class_239;
import net.minecraft.class_3532;
import net.minecraft.class_3965;

/**
 * The hand on the mouse, as an aim assist has to feel it. Whatever the player turns away from the target himself belongs to him: the assist lets go in the
 * same frame and comes back softly once he is done.
 */
public final class Hand {
   /** Degrees a second away from the target that count as wanting to leave. Less is only a shaking hand. */
   private final float away;
   /** Seconds until most of the pull is back. */
   private final float back;
   private float yaw;
   private float pitch;
   private boolean known;
   private float held;
   private boolean webbing;

   public Hand() {
      this(9.0F, 0.14F);
   }

   /** Lower and longer is a softer assist: it gives way to the smallest pull and takes its time to come back. */
   public Hand(float away, float back) {
      this.away = away;
      this.back = back;
   }

   /**
    * Call before the assist turns anything.
    *
    * @param offYaw how far the target is to the side of the crosshair, offPitch how far below
    * @return how much the assist may do in this frame, from 0 to 1
    */
   public float give(float yawNow, float pitchNow, float offYaw, float offPitch, float delta) {
      if (this.known && delta > 0.0F) {
         float turnYaw = class_3532.method_15393(yawNow - this.yaw);
         float turnPitch = pitchNow - this.pitch;
         float off = (float)Math.sqrt(offYaw * offYaw + offPitch * offPitch);
         float towards = off < 1.0E-3F ? 0.0F : (turnYaw * offYaw + turnPitch * offPitch) / off;
         if (towards / delta < -this.away) {
            this.held = 1.0F;
         } else {
            this.held *= (float)Math.exp(-delta / this.back);
         }
      }

      return 1.0F - this.held;
   }

   /** Call after the assist has turned, so that its own turning is not taken for the hand. */
   public void left(float yaw, float pitch) {
      this.yaw = yaw;
      this.pitch = pitch;
      this.known = true;
   }

   public void forget() {
      this.known = false;
      this.held = 0.0F;
   }

   /** Whether he is breaking a cobweb. From the first click until he lets go of the button, also when the crosshair slips off the web for a moment. */
   public boolean breaksWeb() {
      if (!FrTlean.mc.field_1690.field_1886.method_1434()) {
         this.webbing = false;
      } else if (!this.webbing) {
         this.webbing = FrTlean.mc.field_1765 instanceof class_3965 hit
            && hit.method_17783() == class_239.class_240.field_1332
            && FrTlean.mc.field_1687.method_8320(hit.method_17777()).method_27852(class_2246.field_10343);
      }

      return this.webbing;
   }
}
