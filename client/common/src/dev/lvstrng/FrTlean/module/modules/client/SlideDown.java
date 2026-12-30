package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;

/** The menu as columns that slide down side by side, every section at once. Off: the ring around the eye. */
public final class SlideDown extends Module {
   private static SlideDown instance;

   public SlideDown() {
      super(EncryptedString.of("SlideDown"), EncryptedString.of("Every section at once, in columns that slide down from under the eye. Settings open inside the column. Off: the ring"), -1, Category.CLIENT);
      instance = this;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }
}
