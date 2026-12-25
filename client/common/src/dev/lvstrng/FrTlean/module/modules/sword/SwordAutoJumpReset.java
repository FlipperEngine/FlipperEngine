package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.MathUtils;

public final class SwordAutoJumpReset extends Module implements TickListener {
   private int jumpAt = 9;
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
            if (this.mc.field_1724.field_6235 != 0 && this.mc.field_1724.field_6235 != this.mc.field_1724.field_6254) {
               if (!this.rolled) {
                  this.rolled = true;
                  double var1 = Human.uniform(0.0, 1.0);
                  this.jumpAt = var1 < 0.7 ? 9 : (var1 < 0.94 ? 8 : -1);
               }

               if (this.mc.field_1724.method_24828()) {
                  if (this.mc.field_1724.field_6235 == this.jumpAt && MathUtils.randomInt(1, 101) <= this.chance.getValueInt()) {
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
