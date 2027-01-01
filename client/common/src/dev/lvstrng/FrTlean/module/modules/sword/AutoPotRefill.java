package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.lang.reflect.Field;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_465;
import net.minecraft.class_490;
import net.minecraft.class_746;

/** The pot refill of Argon. */
public final class AutoPotRefill extends Module implements TickListener {
   private final ModeSetting<Mode> mode = new ModeSetting<>(EncryptedString.of("Mode"), Mode.Auto, Mode.class)
      .setDescription(EncryptedString.of("Auto: all by itself once your inventory is open. Hover: the potion your mouse is on"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 10.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("Ticks between two potions"));
   private static Field under;
   private int clock;

   public AutoPotRefill() {
      super(EncryptedString.of("Auto Pot Refill"), EncryptedString.of("Refills your hotbar with potions"), -1, Category.SWORD);
      this.addSettings(new Setting[]{this.mode, this.delay});
   }

   @Override
   public void onEnable() {
      this.clock = 0;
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
      if (me == null || !(this.mc.field_1755 instanceof class_490 screen)) {
         this.clock = 0;
         return;
      }

      int empty = -1;
      for (int i = 8; i >= 0; i--) {
         if (me.method_31548().method_5438(i).method_7960()) {
            empty = i;
         }
      }

      int from = -1;
      if (this.mode.isMode(Mode.Hover)) {
         class_1735 slot = hovered(screen);
         if (slot != null && slot.field_7874 >= 9 && slot.field_7874 < 36 && CombatsBot.heals(slot.method_7677())) {
            from = slot.field_7874;
         }
      } else {
         for (int i = 35; i >= 9; i--) {
            if (CombatsBot.heals(me.method_31548().method_5438(i))) {
               from = i;
            }
         }
      }

      if (empty < 0 || from < 0 || this.clock++ < this.delay.getValueInt()) {
         return;
      }

      this.mc.field_1761.method_2906(me.field_7498.field_7763, from, empty, class_1713.field_7791, me);
      this.clock = 0;
   }

   /** The slot the mouse is on. The game keeps it to itself. */
   private static class_1735 hovered(class_490 screen) {
      try {
         if (under == null) {
            under = class_465.class.getDeclaredField("field_2787");
            under.setAccessible(true);
         }

         return (class_1735)under.get(screen);
      } catch (ReflectiveOperationException e) {
         return null;
      }
   }

   public enum Mode {
      Auto,
      Hover;
   }
}
