package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;

/** The menu as a sheet that hangs in space and leans towards the mouse. */
public final class Gui3D extends Module {
   public static final NumberSetting tilt = new NumberSetting(EncryptedString.of("Tilt"), 0.0, 25.0, 11.0, 0.5)
      .setDescription(EncryptedString.of("How far the menu leans when you move the mouse"));
   public static final NumberSetting angle = new NumberSetting(EncryptedString.of("Side Angle"), -30.0, 30.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("Turns the whole menu to one side"));
   public static final NumberSetting depth = new NumberSetting(EncryptedString.of("Depth"), 0.0, 80.0, 38.0, 1.0)
      .setDescription(EncryptedString.of("How far the card under the mouse comes out"));
   public static final NumberSetting smooth = new NumberSetting(EncryptedString.of("Smoothness"), 1.0, 10.0, 5.0, 0.5)
      .setDescription(EncryptedString.of("High: it follows slowly and softly"));
   public static final BooleanSetting drift = new BooleanSetting(EncryptedString.of("Floating"), true)
      .setDescription(EncryptedString.of("It sways a little on its own"));
   private static Gui3D instance;

   public Gui3D() {
      super(EncryptedString.of("3D GUI"), EncryptedString.of("The menu hangs in space and follows your mouse"), -1, Category.CLIENT);
      this.addSettings(tilt, angle, depth, smooth, drift);
      instance = this;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }
}
