package dev.lvstrng.FrTlean.module.modules.misc;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.event.events.ItemUseListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.MathUtils;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.TickDelay;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1802;
import org.lwjgl.glfw.GLFW;

public final class AutoXP extends Module implements TickListener, ItemUseListener {
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 20.0, 0.0, 0.1)
      .setDescription(EncryptedString.of("Ticks between two bottles. Decimals count: 1 = one tick (50ms), 0.1 = 5ms on average"));
   private final NumberSetting chance = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final TickDelay ticks = new TickDelay(this.delay::getValue);
   int clock;

   public AutoXP() {
      super(EncryptedString.of("Auto XP"), EncryptedString.of("Throws XP bottles while you hold right click, as real clicks"), -1, Category.MISC);
      this.addSettings(new Setting[]{this.delay, this.chance});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.clock = 0;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.field_1755 == null && this.mc.field_1724 != null) {
         boolean var1 = this.clock != 0;
         int var2 = MathUtils.randomInt(1, 100);
         if (this.mc.field_1724.method_6047().method_7909() == class_1802.field_8287 && GLFW.glfwGetMouseButton(this.mc.method_22683().method_4490(), 1) == 1) {
            if (var1) {
               this.clock--;
            }

            if (!var1 && var2 <= this.chance.getValueInt()) {
               MouseSimulation.mouseClick(1);
               class_1269 var3 = this.mc.field_1761.method_2919(this.mc.field_1724, class_1268.field_5808);
               if (var3.method_23665() && Mc.shouldSwing(var3)) {
                  this.mc.field_1724.method_6104(class_1268.field_5808);
               }

               this.clock = this.ticks.next() + Human.slipTicks(0.3);
            }
         }
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent var1) {
      if (this.mc.field_1724.method_6047().method_7909() == class_1802.field_8287) {
         var1.cancel();
      }
   }
}
