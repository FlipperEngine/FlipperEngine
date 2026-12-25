package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.HitTap;
import net.minecraft.class_1268;
import net.minecraft.class_243;
import net.minecraft.class_2824;
import net.minecraft.class_2824.class_5908;

public final class SwordAutoWTap extends Module implements PacketSendListener, HudListener {
   private final ModeSetting<HitTap.Mode> mode = new ModeSetting<>(EncryptedString.of("Mode"), HitTap.Mode.W_Tap, HitTap.Mode.class)
      .setDescription(
         EncryptedString.of(
            "W Tap: lets go of W for a moment after a hit, so the next hit is a fresh sprint hit and you don't run into them. S Tap: taps S after a hit, stops your run and gives more space (good against walls or laggy players). Smart: S when they are closer than S Tap Under or you are trading hits, W when you have room"
         )
      );
   private final MinMaxSetting delay = new MinMaxSetting(EncryptedString.of("W Release"), 20.0, 400.0, 1.0, 55.0, 95.0)
      .setDescription(
         EncryptedString.of(
            "How long W stays up for a W tap (ms, 1 tick = 50 ms). 55-95 = one or two ticks: a quick reset that keeps you in reach. Long releases let them walk out of reach"
         )
      );
   private final MinMaxSetting sDelay = new MinMaxSetting(EncryptedString.of("S Hold"), 40.0, 400.0, 1.0, 95.0, 130.0)
      .setDescription(
         EncryptedString.of(
            "How long S is held for an S tap (ms). 95-130 = about 2 ticks: stops your run. 200-250 = 4-5 ticks: a real step back out of their reach, but too long and they leave yours"
         )
      );
   private final BooleanSetting fullHits = new BooleanSetting(EncryptedString.of("Full Hits Only"), true)
      .setDescription(
         EncryptedString.of(
            "Only tap after a hit that gave sprint knockback: attack charged to 90% or more and the target not still red. Spam clicks and hits during their red time don't tap"
         )
      );
   private final NumberSetting sUnder = new NumberSetting(EncryptedString.of("S Tap Under"), 1.5, 3.0, 2.4, 0.1)
      .setDescription(
         EncryptedString.of("Smart: S tap when the target is closer than this many blocks after the hit (you would run into them), W tap when farther")
      );
   private final BooleanSetting inAir = new BooleanSetting(EncryptedString.of("In Air"), false);
   private final HitTap tap = new HitTap(() -> this.delay.getRandomValueInt(), () -> this.sDelay.getRandomValueInt());

   public SwordAutoWTap() {
      super(EncryptedString.of("AutoWTap"), EncryptedString.of("W tap or S tap right after you hit"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.mode, this.delay, this.sDelay, this.fullHits, this.sUnder, this.inAir});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(PacketSendListener.class, this);
      this.eventManager.add(HudListener.class, this);
      this.tap.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(PacketSendListener.class, this);
      this.eventManager.remove(HudListener.class, this);
      this.tap.release();
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent var1) {
      if (this.mc.field_1724 != null) {
         this.tap.frame(this.inAir.getValue() || this.mc.field_1724.method_24828());
      }
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent var1) {
      if (var1.packet instanceof class_2824 var2) {
         var2.method_34209(new class_5908() {
            public void method_34219(class_1268 var1) {
            }

            public void method_34220(class_1268 var1, class_243 var2x) {
            }

            public void method_34218() {
               SwordAutoWTap.this.tap.onHit(SwordAutoWTap.this.mode.getMode(), SwordAutoWTap.this.fullHits.getValue(), SwordAutoWTap.this.sUnder.getValue());
            }
         });
      }
   }
}
