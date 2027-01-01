package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.MathUtils;
import net.minecraft.class_1657;
import net.minecraft.class_3966;

public final class SwordAutoJumpReset extends Module implements TickListener {
   private boolean rolled;
   private final NumberSetting chance = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("How many of their hits it jumps on, in percent"));
   private final BooleanSetting players = new BooleanSetting(EncryptedString.of("Only Players"), true)
      .setDescription(EncryptedString.of("Jumps only while a player is near enough to have hit you, not from fire, falls or poison"));
   private final BooleanSetting forward = new BooleanSetting(EncryptedString.of("Moving Forward"), true)
      .setDescription(EncryptedString.of("Only while you hold W: the jump carries you into the hit. Standing or walking back it only throws you further"));
   private final BooleanSetting aimed = new BooleanSetting(EncryptedString.of("Require Aim"), false)
      .setDescription(EncryptedString.of("Only while your crosshair is on a player"));

   public SwordAutoJumpReset() {
      super(EncryptedString.of("AutoJumpReset"), EncryptedString.of("Jumps the moment you get hit to take less knockback"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.chance, this.players, this.forward, this.aimed});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.field_1724 != null) {
         if (this.mc.field_1755 == null && !this.mc.field_1724.method_6115()) {
            if (this.mc.field_1724.field_6235 != 0) {
               // Only in the tick the hit arrives: one later it has thrown him off the ground, and there is nothing left to jump from.
               if (!this.rolled) {
                  this.rolled = true;
                  if (this.mc.field_1724.method_24828() && MathUtils.randomInt(1, 101) <= this.chance.getValueInt() && this.fits()) {
                     this.mc.field_1724.method_6043();
                  }
               }
            } else {
               this.rolled = false;
            }
         }
      }
   }

   private boolean fits() {
      if (this.forward.getValue() && !this.mc.field_1690.field_1894.method_1434()) {
         return false;
      }

      if (this.aimed.getValue() && !(this.mc.field_1765 instanceof class_3966 hit && hit.method_17782() instanceof class_1657)) {
         return false;
      }

      return !this.players.getValue()
         || this.mc.field_1687.method_18456().stream().anyMatch(player -> player != this.mc.field_1724 && player.method_5805() && !player.method_7325() && player.method_5739(this.mc.field_1724) < 6.0F);
   }
}
