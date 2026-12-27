package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;

/** Other looks for the menu. While this is off the menu keeps its chrome eye. */
public final class MenuPreview extends Module {
   public static final ModeSetting<MenuPreview.Style> style = new ModeSetting<>(
      EncryptedString.of("Style"), MenuPreview.Style.White_Eye, MenuPreview.Style.class
   );
   private static MenuPreview instance;

   public MenuPreview() {
      super(EncryptedString.of("Menu Preview"), EncryptedString.of("Another look for this menu, the title screen and the server list. Off: the chrome eye. With Theme on, every look wears your colors"), -1, Category.CLIENT);
      this.addSettings(style);
      instance = this;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public enum Style {
      Anime_Flowers,
      White_Eye,
      White_Lily,
      Behind_Glass,
      Late_Night
   }
}
