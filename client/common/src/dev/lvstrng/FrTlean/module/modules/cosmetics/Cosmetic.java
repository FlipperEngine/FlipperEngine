package dev.lvstrng.FrTlean.module.modules.cosmetics;

import dev.lvstrng.FrTlean.cosmetics.Doll;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;

/** Turns you into the doll. */
public final class Cosmetic extends Module {
   private static boolean on;

   public Cosmetic(String name, String about) {
      super(EncryptedString.of(name), EncryptedString.of(about), -1, Category.VFX);
   }

   public static boolean on() {
      return on;
   }

   /** Whether you are her already; she has to be read first. */
   public static boolean shown() {
      return on && Doll.ready();
   }

   @Override
   public void onEnable() {
      Doll.load();
      on = true;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      on = false;
      super.onDisable();
   }
}
