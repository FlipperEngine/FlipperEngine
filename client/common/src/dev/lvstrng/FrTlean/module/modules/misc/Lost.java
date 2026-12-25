package dev.lvstrng.FrTlean.module.modules.misc;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;

public final class Lost extends Module {
   private final BooleanSetting hideCords = new BooleanSetting(EncryptedString.of("Hide Cords too"), false)
      .setDescription(EncryptedString.of("Removes the coordinate lines from the F3 screen"));
   private final BooleanSetting hideFps = new BooleanSetting(EncryptedString.of("hide fps"), true)
      .setDescription(EncryptedString.of("Makes the client report 0 FPS on the debug screen and HUD"));
   private final BooleanSetting hidePcPerfc = new BooleanSetting(EncryptedString.of("hide pc perfc"), true)
      .setDescription(EncryptedString.of("Replaces your PC specs with random values on the F3 screen"));

   public Lost() {
      super(EncryptedString.of("Lost"), EncryptedString.of("Hides or fakes what the debug screen reveals about you"), -1, Category.MISC);
      this.addSettings(new Setting[]{this.hideCords, this.hideFps, this.hidePcPerfc});
   }

   public static Lost get() {
      return FrTlean.INSTANCE == null ? null : FrTlean.INSTANCE.getModuleManager().getModule(Lost.class);
   }

   public boolean isHidingCords() {
      return this.hideCords.getValue();
   }

   public boolean isHidingFps() {
      return this.hideFps.getValue();
   }

   public boolean isHidingPerfc() {
      return this.hidePcPerfc.getValue();
   }
}
