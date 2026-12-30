package dev.lvstrng.FrTlean.module.modules.spear;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.Hand;
import flipperv2.rt.Mc;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_746;

/** While the player falls, and only then, the crosshair drifts to the one he hit last. On the ground it does nothing. */
public final class SpearAim extends Module implements HudListener {
   /** Blocks of fall before it begins: less is an ordinary jump. */
   private static final double DEEP = 1.5;
   /** Degrees a second it may go along with him. */
   private static final float FOLLOW = 420.0F;
   private final NumberSetting speed = new NumberSetting(EncryptedString.of("Speed"), 1.0, 10.0, 5.0, 0.1)
      .setDescription(EncryptedString.of("How fast it drifts to him. It starts softly and slows down before it is there"));
   private final NumberSetting range = new NumberSetting(EncryptedString.of("Range"), 3.0, 40.0, 20.0, 1.0)
      .setDescription(EncryptedString.of("How far away he may be, in blocks"));
   private final NumberSetting fov = new NumberSetting(EncryptedString.of("FOV"), 5.0, 180.0, 90.0, 1.0)
      .setDescription(EncryptedString.of("Only helps while he is this near to your crosshair, in degrees"));
   private final Hand hand = new Hand(3.0F, 0.22F);
   private long lastNanos;
   private float engage;
   /** Where he was seen in the last picture. Near the ground that changes faster than any soft pull, so the crosshair goes along with it. */
   private float seenYaw;
   private float seenPitch;
   private boolean seen;

   public SpearAim() {
      super(
         EncryptedString.of("Spear Aim"),
         EncryptedString.of("While you fall onto somebody it helps your crosshair to the player you hit last. Only in the fall, with a mace or a spear in your hand or Auto Stun Slam on"),
         -1,
         Category.SPEAR_MACE
      );
      this.addSettings(new Setting[]{this.speed, this.range, this.fov});
   }

   @Override
   public void onEnable() {
      this.rest();
      this.lastNanos = 0L;
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.rest();
   }

   private void rest() {
      this.engage = 0.0F;
      this.seen = false;
      this.hand.forget();
   }

   private static boolean armed(class_746 me) {
      class_1799 held = me.method_6047();
      return StunSlam.isMace(held) || Mc.spear(held) || FrTlean.INSTANCE.getModuleManager().getModule(StunSlam.class).isEnabled();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      long now = System.nanoTime();
      float delta = this.lastNanos == 0L ? 0.0F : Math.min(0.05F, (now - this.lastNanos) / 1.0E9F);
      this.lastNanos = now;
      class_746 me = this.mc.field_1724;
      class_1657 rival = Fight.rival();
      if (me == null || rival == null || this.mc.field_1755 != null || !StunSlam.falling(me) || me.field_6017 < DEEP || !armed(me)
         || rival.method_5739(me) > this.range.getValue() || !me.method_6057(rival) || FrTlean.INSTANCE.getFriendManager().isFriend(rival)) {
         this.rest();
         return;
      }

      class_243 eye = me.method_5836(event.delta);
      class_243 to = rival.method_30950(event.delta).method_1031(0.0, rival.method_17682() * 0.7, 0.0).method_1020(eye);
      double flat = Math.hypot(to.field_1352, to.field_1350);
      float yaw = me.method_36454();
      float pitch = me.method_36455();
      float offYaw = class_3532.method_15393((float)Math.toDegrees(Math.atan2(to.field_1350, to.field_1352)) - 90.0F - yaw);
      float offPitch = (float)-Math.toDegrees(Math.atan2(to.field_1351, flat)) - pitch;
      // Looking steeply down a big turn is only a small way for the crosshair.
      float across = offYaw * (float)Math.cos(Math.toRadians(pitch));
      if (Math.hypot(across, offPitch) > this.fov.getValue() / 2.0) {
         this.rest();
         return;
      }

      float free = this.hand.give(yaw, pitch, offYaw, offPitch, delta);
      this.engage += (1.0F - this.engage) * (1.0F - (float)Math.exp(-6.0F * delta));
      float part = (1.0F - (float)Math.exp(-this.speed.getValueFloat() * 1.1F * delta)) * this.engage * free;
      float most = (30.0F + 24.0F * this.speed.getValueFloat()) * delta * this.engage;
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
