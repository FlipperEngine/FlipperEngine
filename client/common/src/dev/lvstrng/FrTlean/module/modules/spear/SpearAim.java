package dev.lvstrng.FrTlean.module.modules.spear;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.Hand;
import net.minecraft.class_1657;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_746;

/** The part of Auto Stun Slam that aims: while the player falls, and only then, the crosshair drifts to the one he hit last. On the ground it does nothing. */
final class SpearAim {
   /** Blocks of fall before it begins: less is an ordinary jump. */
   private static final double DEEP = 1.5;
   /** Degrees a second it may go along with him. */
   private static final float FOLLOW = 420.0F;
   private final Hand hand = new Hand(3.0F, 0.22F);
   private long lastNanos;
   private float engage;
   /** Where he was seen in the last picture. Near the ground that changes faster than any soft pull, so the crosshair goes along with it. */
   private float seenYaw;
   private float seenPitch;
   private boolean seen;

   void fresh() {
      this.rest();
      this.lastNanos = 0L;
   }

   void rest() {
      this.engage = 0.0F;
      this.seen = false;
      this.hand.forget();
   }

   /** Every picture. */
   void aim(float tick, float speed, double range, double fov) {
      long now = System.nanoTime();
      float delta = this.lastNanos == 0L ? 0.0F : Math.min(0.05F, (now - this.lastNanos) / 1.0E9F);
      this.lastNanos = now;
      class_746 me = FrTlean.mc.field_1724;
      class_1657 rival = Fight.rival();
      if (me == null || rival == null || FrTlean.mc.field_1755 != null || !StunSlam.falling(me) || me.field_6017 < DEEP
         || rival.method_5739(me) > range || !me.method_6057(rival) || FrTlean.INSTANCE.getFriendManager().isFriend(rival)) {
         this.rest();
         return;
      }

      class_243 eye = me.method_5836(tick);
      class_243 to = rival.method_30950(tick).method_1031(0.0, rival.method_17682() * 0.7, 0.0).method_1020(eye);
      double flat = Math.hypot(to.field_1352, to.field_1350);
      float yaw = me.method_36454();
      float pitch = me.method_36455();
      float offYaw = class_3532.method_15393((float)Math.toDegrees(Math.atan2(to.field_1350, to.field_1352)) - 90.0F - yaw);
      float offPitch = (float)-Math.toDegrees(Math.atan2(to.field_1351, flat)) - pitch;
      // Looking steeply down a big turn is only a small way for the crosshair.
      float across = offYaw * (float)Math.cos(Math.toRadians(pitch));
      if (Math.hypot(across, offPitch) > fov / 2.0) {
         this.rest();
         return;
      }

      float free = this.hand.give(yaw, pitch, offYaw, offPitch, delta);
      this.engage += (1.0F - this.engage) * (1.0F - (float)Math.exp(-6.0F * delta));
      float part = (1.0F - (float)Math.exp(-speed * 1.1F * delta)) * this.engage * free;
      float most = (30.0F + 24.0F * speed) * delta * this.engage;
      // Right above him every step turns the whole way round, so there it leaves the side alone.
      float side = (float)Math.min(1.0, flat / 0.8);
      float toYaw = yaw + offYaw;
      float toPitch = pitch + offPitch;
      float along = this.seen ? this.engage * free : 0.0F;
      float turnYaw = clamp(offYaw * part, most) + clamp(class_3532.method_15393(toYaw - this.seenYaw), FOLLOW * delta) * along;
      float turnPitch = clamp(offPitch * part, most) + clamp(toPitch - this.seenPitch, FOLLOW * delta) * along;
      this.seenYaw = toYaw;
      this.seenPitch = toPitch;
      this.seen = true;
      me.method_36456(yaw + turnYaw * side);
      me.method_36457(class_3532.method_15363(pitch + turnPitch, -90.0F, 90.0F));
      this.hand.left(me.method_36454(), me.method_36455());
   }

   private static float clamp(float turn, float most) {
      return Math.max(-most, Math.min(most, turn));
   }
}
