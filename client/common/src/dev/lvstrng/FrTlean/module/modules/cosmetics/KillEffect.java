package dev.lvstrng.FrTlean.module.modules.cosmetics;

import dev.lvstrng.FrTlean.cosmetics.KillEffects;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;

public final class KillEffect extends Module {
   private static final boolean[] ON = new boolean[KillEffect.Kind.values().length];
   private final KillEffect.Kind kind;

   public KillEffect(KillEffect.Kind var1, String var2, String var3) {
      super(EncryptedString.of(var2), EncryptedString.of(var3), -1, Category.KILL_EFFECTS);
      this.kind = var1;
      ActionSetting var4 = (ActionSetting)new ActionSetting(EncryptedString.of("Preview"), () -> KillEffects.preview(var1))
         .setDescription(EncryptedString.of("Plays it in front of you with your own skin (press F5 to watch)"));
      this.addSettings(new Setting[]{var4});
   }

   public static boolean isOn(KillEffect.Kind var0) {
      return ON[var0.ordinal()];
   }

   public static boolean anyOn() {
      for (boolean var3 : ON) {
         if (var3) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void onEnable() {
      ON[this.kind.ordinal()] = true;
      KillEffects.ensure();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      ON[this.kind.ordinal()] = false;
      super.onDisable();
   }

   public static enum Kind {
      WASHING_MACHINE,
      LIMB_BURST,
      LIGHTNING,
      ROCKET,
      BLACK_HOLE,
      ICE_SHATTER,
      BALLOONS,
      GRAVE,
      ANVIL;
   }
}
