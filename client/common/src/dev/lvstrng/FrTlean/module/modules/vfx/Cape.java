package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import flipperv2.rt.Mc;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1664;
import net.minecraft.class_1802;
import net.minecraft.class_2960;
import net.minecraft.class_742;
import net.minecraft.class_8685;

/** A cape of your own. Only its picture is ours: the game draws and moves it, as it does with every other cape. Only you see it. */
public final class Cape extends Module {
   private static Cape instance;
   private final ModeSetting<Cape.Picture> picture = new ModeSetting<>(EncryptedString.of("Picture"), Cape.Picture.Sideways, Cape.Picture.class);
   private class_8685 plain;
   private class_2960 worn;
   private class_8685 caped;

   /** Sideways shows the whole picture, turned by a quarter; Upright shows the part of it that fits. */
   public enum Picture {
      Sideways, Upright;

      private final class_2960 large = id(1024);
      private final class_2960 small = id(512);

      private class_2960 id(int size) {
         return class_2960.method_60655("flipperv2", "textures/cosmetics/cape-" + this.name().toLowerCase(java.util.Locale.ROOT) + "-" + size + ".png");
      }
   }

   public Cape() {
      super(EncryptedString.of("Cape"), EncryptedString.of("The lily on your back. Seen from outside (F5), hidden while you wear an elytra"), -1, Category.VFX);
      this.addSettings(this.picture);
      instance = this;
   }

   /** The texture, laid out like the game's own capes, in the size that suits the window. */
   public class_2960 texture() {
      Cape.Picture chosen = this.picture.getMode();
      return FrTlean.mc.method_22683().method_4506() > 800 ? chosen.large : chosen.small;
   }

   private static boolean wears(class_1297 player) {
      return instance != null
         && instance.isEnabled()
         && player == FrTlean.mc.field_1724
         && player != null
         && Cosmetic.character() == null
         && ((class_742)player).method_6118(class_1304.field_6174).method_7909() != class_1802.field_8833;
   }

   /** Asked whenever the game looks up a player's skin, which the cape is a part of. */
   public static class_8685 skin(class_8685 skin, class_742 player) {
      if (skin == null || !wears(player)) {
         return skin;
      }

      Cape cape = instance;
      class_2960 texture = cape.texture();
      if (skin != cape.plain || texture != cape.worn) {
         cape.caped = Mc.withCape(skin, texture);
         cape.plain = skin;
         cape.worn = texture;
      }

      return cape.caped;
   }

   /** The game's skin options can hide the cape; this one is switched on and off here. */
   public static boolean shows(boolean shown, class_1297 player, class_1664 part) {
      return shown || part == class_1664.field_7559 && wears(player);
   }
}
