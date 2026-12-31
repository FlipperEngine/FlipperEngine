package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.MathUtils;

public final class SwordAutoJumpReset extends Module implements TickListener {
   private boolean rolled;
   private final NumberSetting chance = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 100.0, 1.0);

   public SwordAutoJumpReset() {
      super(EncryptedString.of("AutoJumpReset"), EncryptedString.of("Jumps the moment you get hit to take less knockback"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.chance});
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
      if (this.mc.field_1724 != null && MathUtils.randomInt(1, 100) <= this.chance.getValueInt()) {
         if (this.mc.field_1755 == null && !this.mc.field_1724.method_6115()) {
            if (this.mc.field_1724.field_6235 != 0) {
               // Only in the tick the hit arrives: one later it has thrown him off the ground, and there is nothing left to jump from.
               if (!this.rolled) {
                  this.rolled = true;
                  if (this.mc.field_1724.method_24828()) {
                     this.mc.field_1724.method_6043();
                  }
               }
            } else {
               this.rolled = false;
            }
         }
      }
   }
}
