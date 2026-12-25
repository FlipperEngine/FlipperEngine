package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;

/** Snow, a string of lights and a Santa hat for whatever look the menu has. The Christmas look itself always wears them. */
public final class Christmas extends Module {
   private static final BooleanSetting snow = new BooleanSetting(EncryptedString.of("Snow"), true)
      .setDescription(EncryptedString.of("Snow falls behind the menu and the title screen"));
   private static final BooleanSetting lights = new BooleanSetting(EncryptedString.of("Lights"), true)
      .setDescription(EncryptedString.of("A string of coloured lights along the top"));
   private static final BooleanSetting hat = new BooleanSetting(EncryptedString.of("Santa Hat"), true)
      .setDescription(EncryptedString.of("The eye wears a Santa hat"));
   private static Christmas instance;

   public Christmas() {
      super(EncryptedString.of("Christmas"), EncryptedString.of("Snow, lights and a Santa hat for the menu look you have now"), -1, Category.CLIENT);
      this.addSettings(snow, lights, hat);
      instance = this;
   }

   private static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public static boolean snows() {
      return active() && snow.getValue();
   }

   public static boolean shines() {
      return active() && lights.getValue();
   }

   public static boolean dresses() {
      return active() && hat.getValue();
   }
}
