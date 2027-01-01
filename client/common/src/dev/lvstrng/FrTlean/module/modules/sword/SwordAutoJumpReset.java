package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import net.minecraft.class_746;

/** The jump reset of Argon. */
public final class SwordAutoJumpReset extends Module implements TickListener {
   private final NumberSetting chance = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("How many of their hits it jumps on, in percent"));
   private int hurt;

   public SwordAutoJumpReset() {
      super(EncryptedString.of("AutoJumpReset"), EncryptedString.of("Automatically jumps for you when you get hit so you take less knockback (not good for crystal pvp)"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.chance});
   }

   @Override
   public void onEnable() {
      this.hurt = 0;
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
      class_746 me = this.mc.field_1724;
      if (me != null) {
         boolean fresh = me.field_6235 > this.hurt;
         this.hurt = me.field_6235;
         // In the tick the hit arrives: one later it has thrown him off the ground, and there is nothing left to jump from.
         if (fresh && resets(me) && this.mc.field_1755 == null && Human.chance(this.chance.getValue() / 100.0)) {
            me.method_6043();
         }
      }
   }

   private static boolean resets(class_746 me) {
      return me.method_24828() && !me.method_6115();
   }
}
