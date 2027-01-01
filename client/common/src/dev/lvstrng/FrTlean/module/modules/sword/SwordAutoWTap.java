package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.FrTlean;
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
import dev.lvstrng.FrTlean.utils.Human;
import net.minecraft.class_746;
import net.minecraft.class_304;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1268;
import net.minecraft.class_243;
import net.minecraft.class_2824;
import net.minecraft.class_2824.class_5908;

public final class SwordAutoWTap extends Module implements PacketSendListener, HudListener {
   private final ModeSetting<HitTap.Mode> mode = new ModeSetting<>(EncryptedString.of("Mode"), HitTap.Mode.Smart, HitTap.Mode.class)
      .setDescription(
         EncryptedString.of(
            "W Tap: lets go of W for a moment after a hit, so the next hit is a fresh sprint hit and you don't run into them. S Tap: taps S after a hit, stops your run and gives more space (good against walls or laggy players). Smart: S tap while they are closer than S Tap Under, W tap when farther away, and only a single tick for somebody you would not catch otherwise. Uppercut: W tap, and it jumps just before your sword is ready, but only while they cannot hit back, so the next hit lands on your way up and follows them into the air. Quick: W is up for a single tick, so your run goes on; best against somebody who runs away. No Stop: W stays down, only the sprint is off for one tick, so you lose no speed. Delay: W stays down and the sprint is off for the W Release time"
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
   private final NumberSetting sUnder = new NumberSetting(EncryptedString.of("S Tap Under"), 1.5, 4.5, 3.7, 0.1)
      .setDescription(
         EncryptedString.of("Smart: S tap when the target is closer than this many blocks as you hit, W tap when farther")
      );
   private final BooleanSetting inAir = new BooleanSetting(EncryptedString.of("In Air"), false)
      .setDescription(EncryptedString.of("Also taps after hits you give in the air"));
   private final NumberSetting chance = new NumberSetting(EncryptedString.of("Chance"), 1.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("How many of your hits it taps after, in percent"));
   private static final long COMBO = 1500L;
   private class_1297 struck;
   private long struckAt;
   /** When they last swung: until their sword is loaded again a jump costs nothing. */
   private long swungAt;
   private boolean leaping;
   private final HitTap tap = new HitTap(() -> this.delay.getRandomValueInt(), () -> this.sDelay.getRandomValueInt());

   public SwordAutoWTap() {
      super(EncryptedString.of("AutoWTap"), EncryptedString.of("W tap, S tap or uppercut right after you hit"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.mode, this.delay, this.sDelay, this.fullHits, this.sUnder, this.inAir, this.chance});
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
      this.land();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.tap.release();
      this.land();
   }

   /** Whether the hit is meant for the way up, so nobody waits for the fall. */
   public static boolean uppercuts() {
      SwordAutoWTap module = FrTlean.INSTANCE.getModuleManager().getModule(SwordAutoWTap.class);
      return module.isEnabled() && module.mode.isMode(HitTap.Mode.Uppercut) && module.combo();
   }

   private boolean combo() {
      return this.struck != null && this.struck.method_5805() && System.currentTimeMillis() - this.struckAt < COMBO;
   }

   private void land() {
      if (this.leaping) {
         this.leaping = false;
         class_304 jump = this.mc.field_1690.field_1903;
         jump.method_23481(HitTap.physical(jump));
      }
   }

   private void leap(class_746 me) {
      if (this.struck instanceof class_1309 them && them.field_6252 && them.field_6279 == 0) {
         this.swungAt = System.currentTimeMillis();
      }

      if (this.leaping) {
         if (!me.method_24828()) {
            this.land();
         }
      } else if (this.combo()
         && this.mc.field_1755 == null
         && this.tap.isIdle()
         && me.method_24828()
         && this.mc.field_1690.field_1894.method_1434()
         && Playbook.leaps(me, this.struck, 11.5 - (System.currentTimeMillis() - this.swungAt) / 50.0)) {
         this.mc.field_1690.field_1903.method_23481(true);
         this.leaping = true;
      }
   }

   @Override
   public void onRenderHud(HudListener.HudEvent var1) {
      if (this.mc.field_1724 != null) {
         this.tap.frame(this.inAir.getValue() || this.mc.field_1724.method_24828());
         if (this.mode.isMode(HitTap.Mode.Uppercut)) {
            this.leap(this.mc.field_1724);
         } else {
            this.land();
         }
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
               SwordAutoWTap.this.struck = SwordAutoWTap.this.mc.field_1692;
               SwordAutoWTap.this.struckAt = System.currentTimeMillis();
               if (Human.chance(SwordAutoWTap.this.chance.getValue() / 100.0)) {
                  SwordAutoWTap.this.tap.onHit(SwordAutoWTap.this.mode.getMode(), SwordAutoWTap.this.fullHits.getValue(), SwordAutoWTap.this.sUnder.getValue());
               }
            }
         });
      }
   }
}
