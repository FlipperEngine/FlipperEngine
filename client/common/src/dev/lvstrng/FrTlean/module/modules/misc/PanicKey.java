package dev.lvstrng.FrTlean.module.modules.misc;

import dev.lvstrng.FrTlean.gui.ClickGui;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;

public final class PanicKey extends Module {
   public static volatile boolean hidden;

   public PanicKey() {
      super(
         EncryptedString.of("PanicKey"),
         EncryptedString.of("Its key hides the menu completely (it can't be opened) while your hacks keep running. Press again to bring it back"),
         -1,
         Category.MISC
      );
   }

   @Override
   public void onEnable() {
      hidden = true;
      if (this.mc != null && this.mc.field_1755 instanceof ClickGui) {
         this.mc.method_1507(null);
      }

      super.onEnable();
   }

   @Override
   public void onDisable() {
      hidden = false;
      super.onDisable();
   }
}
