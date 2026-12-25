package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.PacketReceiveListener;
import dev.lvstrng.FrTlean.gui.ClickGui;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.ClientKeyGuard;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import net.minecraft.class_3944;
import net.minecraft.class_490;

public final class ClickGUI extends Module implements PacketReceiveListener {
   public static final NumberSetting alphaWindow = new NumberSetting(EncryptedString.of("Window Alpha"), 0.0, 255.0, 170.0, 1.0);
   public static final BooleanSetting breathing = new BooleanSetting(EncryptedString.of("Breathing"), false)
      .setDescription(EncryptedString.of("Black & white color breathing effect"));
   public static final BooleanSetting background = new BooleanSetting(EncryptedString.of("Background"), true)
      .setDescription(EncryptedString.of("Renders the background of the Click Gui"));
   public static final BooleanSetting stars = new BooleanSetting(EncryptedString.of("Stars"), true)
      .setDescription(EncryptedString.of("Renders falling black stars on the FantaWhite background"));
   public static final BooleanSetting customFont = new BooleanSetting(EncryptedString.of("Custom Font"), true);
   private final BooleanSetting preventClose = new BooleanSetting(EncryptedString.of("Prevent Close"), true)
      .setDescription(EncryptedString.of("For servers with freeze plugins that don't let you open the GUI"));
   public static final NumberSetting roundQuads = new NumberSetting(EncryptedString.of("Roundness"), 1.0, 10.0, 5.0, 1.0);
   public static final ModeSetting<ClickGUI.AnimationMode> animationMode = new ModeSetting<>(
      EncryptedString.of("Animations"), ClickGUI.AnimationMode.Normal, ClickGUI.AnimationMode.class
   );
   public static final BooleanSetting antiAliasing = new BooleanSetting(EncryptedString.of("MSAA"), true)
      .setDescription(EncryptedString.of("Anti Aliasing | This can impact performance if you're using tracers but gives them a smoother look |"));
   public static final BooleanSetting logo = new BooleanSetting(EncryptedString.of("Logo"), true)
      .setDescription(EncryptedString.of("Shows the Brave logo in the Click GUI"));
   public static final BooleanSetting showDescription = new BooleanSetting(EncryptedString.of("Description"), true)
      .setDescription(EncryptedString.of("Show module description tooltips when hovering over a module button"));
   public static final NumberSetting scrollSpeed = new NumberSetting(EncryptedString.of("Scroll Speed"), 1.0, 100.0, 20.0, 1.0)
      .setDescription(EncryptedString.of("Controls how fast the Click GUI windows scroll"));
   public static final NumberSetting logoSize = new NumberSetting(EncryptedString.of("Logo Size"), 16.0, 512.0, 72.0, 1.0)
      .setDescription(EncryptedString.of("Size of the logo in the Click GUI"));
   public static final NumberSetting logoX = new NumberSetting(EncryptedString.of("Logo X"), 0.0, 1920.0, 16.0, 1.0)
      .setDescription(EncryptedString.of("Horizontal position of the logo"));
   public static final NumberSetting logoY = new NumberSetting(EncryptedString.of("Logo Y"), 0.0, 1080.0, 16.0, 1.0)
      .setDescription(EncryptedString.of("Vertical position of the logo"));
   public static final ModeSetting<ClickGUI.Theme> theme = new ModeSetting<>(EncryptedString.of("Theme"), ClickGUI.Theme.Default, ClickGUI.Theme.class);
   public static final ModeSetting<ClickGUI.AccentColor> accentColor = new ModeSetting<>(
      EncryptedString.of("Accent Color"), ClickGUI.AccentColor.White, ClickGUI.AccentColor.class
   );
   public static final NumberSetting accentRed = new NumberSetting(EncryptedString.of("Accent R"), 0.0, 255.0, 204.0, 1.0);
   public static final NumberSetting accentGreen = new NumberSetting(EncryptedString.of("Accent G"), 0.0, 255.0, 108.0, 1.0);
   public static final NumberSetting accentBlue = new NumberSetting(EncryptedString.of("Accent B"), 0.0, 255.0, 226.0, 1.0);

   public ClickGUI() {
      super(EncryptedString.of("Menu"), EncryptedString.of("The FlipperEngineV2 menu. Right Shift opens it"), 344, Category.CLIENT);
      this.addSettings(
         new Setting[]{
            animationMode, background, customFont, this.preventClose, showDescription, scrollSpeed, accentColor, breathing, accentRed, accentGreen, accentBlue
         }
      );
   }

   @Override
   public void onEnable() {
      if (!ClientKeyGuard.isDisabled()) {
         this.eventManager.add(PacketReceiveListener.class, this);
         FrTlean.INSTANCE.previousScreen = this.mc.field_1755;
         if (FrTlean.INSTANCE.clickGui != null) {
            // Not setScreenAndRender: that draws one frame without the world, a black flash.
            this.mc.method_1507(FrTlean.INSTANCE.clickGui);
         } else if (this.mc.field_1755 instanceof class_490) {
            FrTlean.INSTANCE.guiInitialized = true;
         }

         super.onEnable();
      }
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(PacketReceiveListener.class, this);
      if (this.mc.field_1755 instanceof ClickGui) {
         FrTlean.INSTANCE.clickGui.method_25419();
         this.mc.method_1507(FrTlean.INSTANCE.previousScreen);
         FrTlean.INSTANCE.clickGui.onGuiClose();
      } else if (this.mc.field_1755 instanceof class_490) {
         FrTlean.INSTANCE.guiInitialized = false;
      }

      super.onDisable();
   }

   @Override
   public void onPacketReceive(PacketReceiveListener.PacketReceiveEvent var1) {
      if (FrTlean.INSTANCE.guiInitialized && var1.packet instanceof class_3944 && this.preventClose.getValue()) {
         var1.cancel();
      }
   }

   public static enum AccentColor {
      Purple,
      Pink,
      Red,
      Orange,
      Yellow,
      Green,
      Cyan,
      Blue,
      White,
      Custom;
   }

   public static enum AnimationMode {
      Normal,
      Positive,
      Off;
   }

   public static enum Theme {
      Default,
      FantaWhite;
   }
}
