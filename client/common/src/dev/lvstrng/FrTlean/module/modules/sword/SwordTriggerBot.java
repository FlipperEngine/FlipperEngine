package dev.lvstrng.FrTlean.module.modules.sword;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Press;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3966;
import net.minecraft.class_746;
import net.minecraft.class_239.class_240;

public final class SwordTriggerBot extends Module implements TickListener {
   private final NumberSetting cooldown = new NumberSetting(EncryptedString.of("Cooldown"), 0.0, 1.0, 0.92, 0.01)
      .setDescription(EncryptedString.of("The cooldown threshold: hits once the attack bar is at least this full (1 = full)"));
   private final BooleanSetting attackInAir = new BooleanSetting(EncryptedString.of("Attack In Air"), true)
      .setDescription(EncryptedString.of("Whether or not to attack a player who is in mid air"));
   private final BooleanSetting attackOnJump = new BooleanSetting(EncryptedString.of("Attack On Jump"), true)
      .setDescription(EncryptedString.of("Whether or not to attack when you are going upwards"));
   private final MinMaxSetting hitRange = new MinMaxSetting(EncryptedString.of("Hit Range"), 0.0, 3.0, 0.05, 2.8, 3.0)
      .setDescription(EncryptedString.of("Only hits when they are this far (blocks from your eyes to their hitbox). 2.8-3 = the edge of reach. Closer: no hit"));
   private int wait;

   public SwordTriggerBot() {
      super(EncryptedString.of("TriggerBot"), EncryptedString.of("Automatically attacks players for you"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.cooldown, this.attackInAir, this.attackOnJump, this.hitRange});
   }

   public static double reachTo(class_746 var0, class_1297 var1) {
      class_243 var2 = var0.method_33571();
      class_238 var3 = var1.method_5829();
      double var4 = Math.max(var3.field_1323, Math.min(var3.field_1320, var2.field_1352));
      double var6 = Math.max(var3.field_1322, Math.min(var3.field_1325, var2.field_1351));
      double var8 = Math.max(var3.field_1321, Math.min(var3.field_1324, var2.field_1350));
      double var10 = var4 - var2.field_1352;
      double var12 = var6 - var2.field_1351;
      double var14 = var8 - var2.field_1350;
      return Math.sqrt(var10 * var10 + var12 * var12 + var14 * var14);
   }

   @Override
   public void onEnable() {
      this.wait = 0;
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
      if (this.mc.field_1724 != null && this.mc.field_1761 != null && this.mc.field_1755 == null) {
         if (this.wait > 0) {
            this.wait--;
         } else if (!this.mc.field_1724.method_6115()) {
            if (Mc.isSword(this.mc.field_1724.method_6047().method_7909())) {
               if (this.mc.field_1765 instanceof class_3966 var1 && this.mc.field_1765.method_17783() == class_240.field_1331) {
                  if (!(this.mc.field_1724.method_7261(0.5F) < this.cooldown.getValue())) {
                     class_1297 var5 = var1.method_17782();
                     if (var5 instanceof class_1657) {
                        double var3 = reachTo(this.mc.field_1724, var5);
                        if (!(var3 < this.hitRange.getMinValue()) && !(var3 > this.hitRange.getMaxValue())) {
                           if (var5.method_24828() || this.attackInAir.getValue()) {
                              if (!(this.mc.field_1724.method_23318() > this.mc.field_1724.field_6036) || this.attackOnJump.getValue()) {
                                 Press.key(this.mc.field_1690.field_1886);
                                 this.wait = 1;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
