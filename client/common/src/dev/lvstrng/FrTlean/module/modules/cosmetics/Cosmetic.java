package dev.lvstrng.FrTlean.module.modules.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.cosmetics.Doll;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;

public final class Cosmetic extends Module {
   private static final Cosmetic.Kind[] CHARACTERS = new Cosmetic.Kind[]{Cosmetic.Kind.MIKU, Cosmetic.Kind.TETO, Cosmetic.Kind.ALIEN, Cosmetic.Kind.DUCK, Cosmetic.Kind.DOLL};
   private static final boolean[] ON = new boolean[Cosmetic.Kind.values().length];
   private final Cosmetic.Kind kind;

   public static Cosmetic.Kind character() {
      for (Cosmetic.Kind var3 : CHARACTERS) {
         if (ON[var3.ordinal()] && (var3 != Cosmetic.Kind.DOLL || Doll.ready())) {
            return var3;
         }
      }

      return null;
   }

   private static boolean isCharacter(Cosmetic.Kind var0) {
      for (Cosmetic.Kind var4 : CHARACTERS) {
         if (var4 == var0) {
            return true;
         }
      }

      return false;
   }

   public Cosmetic(Cosmetic.Kind var1, String var2, String var3) {
      super(EncryptedString.of(var2), EncryptedString.of(var3), -1, Category.VFX);
      this.kind = var1;
   }

   public Cosmetic.Kind kind() {
      return this.kind;
   }

   public static boolean isOn(Cosmetic.Kind var0) {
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
      if (isCharacter(this.kind)) {
         for (Module var2 : FrTlean.INSTANCE.getModuleManager().getModules()) {
            if (var2 instanceof Cosmetic var3 && var3.kind != this.kind && isCharacter(var3.kind) && var3.isEnabled()) {
               var3.setEnabled(false);
            }
         }
      }

      if (this.kind == Cosmetic.Kind.DOLL) {
         Doll.load();
      }

      ON[this.kind.ordinal()] = true;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      ON[this.kind.ordinal()] = false;
      super.onDisable();
   }

   public static enum Kind {
      KORBLOX,
      RED_CROWN,
      TIX_HELM,
      STAR_CROWN,
      MIKU,
      TETO,
      CAPE,
      ALIEN,
      DUCK,
      DOLL;
   }
}
