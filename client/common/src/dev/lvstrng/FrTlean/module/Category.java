package dev.lvstrng.FrTlean.module;

import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.awt.Color;

public enum Category {
   COMBAT(EncryptedString.of("Combat"), new Color(167, 91, 245)),
   MISC(EncryptedString.of("Misc"), new Color(193, 107, 245)),
   RENDER(EncryptedString.of("Render"), new Color(217, 100, 245)),
   CLIENT(EncryptedString.of("Client"), new Color(240, 110, 230)),
   CEFOURED(EncryptedString.of("Cefoured"), new Color(255, 138, 209)),
   SWORD(EncryptedString.of("Combat"), new Color(255, 255, 255)),
   COSMETICS(EncryptedString.of("Cosmetics"), new Color(255, 255, 255)),
   KILL_EFFECTS(EncryptedString.of("Kill Effects"), new Color(255, 255, 255)),
   VFX(EncryptedString.of("VFX"), new Color(255, 255, 255)),
   SPEAR_MACE(EncryptedString.of("SpearMace"), new Color(255, 255, 255));

   public final CharSequence name;
   public final Color color;

   private Category(CharSequence nullxx, Color nullxxx) {
      this.name = nullxx;
      this.color = nullxxx;
   }
}
