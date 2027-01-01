package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.HitTap;
import dev.lvstrng.FrTlean.utils.TimerUtils;
import net.minecraft.class_1268;
import net.minecraft.class_243;
import net.minecraft.class_2824;
import net.minecraft.class_2824.class_5908;
import net.minecraft.class_304;
import net.minecraft.class_746;

/** The W tap of Argon. */
public final class SwordAutoWTap extends Module implements PacketSendListener, HudListener {
   private final MinMaxSetting delay = new MinMaxSetting(EncryptedString.of("Delay"), 0.0, 1000.0, 1.0, 230.0, 270.0)
      .setDescription(EncryptedString.of("How long W stays up after a hit, in milliseconds"));
   private final BooleanSetting inAir = new BooleanSetting(EncryptedString.of("In Air"), false)
      .setDescription(EncryptedString.of("Whether it should W tap in air"));
   private final TimerUtils timer = new TimerUtils();
   private volatile boolean hit;
   private boolean up;
   private int currentDelay;
   private boolean jumpedWhileHitting;

   public SwordAutoWTap() {
      super(EncryptedString.of("AutoWTap"), EncryptedString.of("Automatically W Taps for you so the opponent takes more knockback"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.delay, this.inAir});
   }

   @Override
   public void onEnable() {
      this.hit = false;
      this.up = false;
      this.jumpedWhileHitting = false;
      this.currentDelay = this.delay.getRandomValueInt();
      this.eventManager.add(PacketSendListener.class, this);
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(PacketSendListener.class, this);
      this.eventManager.remove(HudListener.class, this);
      this.release();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.release();
   }

   /** W is his own again. */
   private void release() {
      this.hit = false;
      if (this.up) {
         this.up = false;
         class_304 forward = this.mc.field_1690.field_1894;
         forward.method_23481(this.mc.field_1755 == null && HitTap.physical(forward));
      }
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      class_746 me = this.mc.field_1724;
      if (me == null) {
         return;
      }

      if (this.mc.field_1755 != null || !HitTap.physical(this.mc.field_1690.field_1894)) {
         this.release();
         return;
      }

      if (!this.inAir.getValue()) {
         if (this.up && this.timer.delay(this.currentDelay)) {
            this.release();
         }

         if (!me.method_24828()) {
            return;
         }

         this.jumpedWhileHitting = false;
         if (HitTap.physical(this.mc.field_1690.field_1903)) {
            this.release();
            return;
         }
      }

      if (this.hit) {
         this.hit = false;
         this.up = true;
         this.mc.field_1690.field_1894.method_23481(false);
         this.timer.reset();
      } else if (this.up && this.timer.delay(this.currentDelay)) {
         this.release();
         this.currentDelay = this.delay.getRandomValueInt();
      }
   }

   private void attacked() {
      class_746 me = this.mc.field_1724;
      if (me == null) {
         return;
      }

      if (!this.inAir.getValue()) {
         if (HitTap.physical(this.mc.field_1690.field_1903)) {
            this.jumpedWhileHitting = true;
         }

         if (!me.method_24828() || this.jumpedWhileHitting) {
            return;
         }
      }

      if (this.mc.field_1690.field_1894.method_1434() && me.method_5624()) {
         this.hit = true;
      }
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent event) {
      if (event.packet instanceof class_2824 packet) {
         packet.method_34209(new class_5908() {
            public void method_34219(class_1268 hand) {
            }

            public void method_34220(class_1268 hand, class_243 at) {
            }

            public void method_34218() {
               SwordAutoWTap.this.attacked();
            }
         });
      }
   }
}
