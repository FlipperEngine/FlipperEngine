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
   public static final BooleanSetting background = new BooleanSetting(EncryptedString.of("Frosted Blur"), true)
      .setDescription(EncryptedString.of("Blurs the game behind the menu"));
   public static final BooleanSetting stars = new BooleanSetting(EncryptedString.of("Stars"), true)
      .setDescription(EncryptedString.of("Stars behind the menu"));
   private final BooleanSetting preventClose = new BooleanSetting(EncryptedString.of("Prevent Close"), true)
      .setDescription(EncryptedString.of("For servers with freeze plugins that don't let you open the GUI"));
   public static final ModeSetting<ClickGUI.AnimationMode> animationMode = new ModeSetting<>(
         EncryptedString.of("Animations"), ClickGUI.AnimationMode.Normal, ClickGUI.AnimationMode.class
      )
      .setDescription(EncryptedString.of("How fast the menu moves"));
   public static final BooleanSetting showDescription = new BooleanSetting(EncryptedString.of("Description"), true)
      .setDescription(EncryptedString.of("Show what a module does on its card"));
   public static final NumberSetting scrollSpeed = new NumberSetting(EncryptedString.of("Scroll Speed"), 1.0, 100.0, 20.0, 1.0)
      .setDescription(EncryptedString.of("Controls how fast the menu scrolls"));

   public static final ModeSetting<ClickGUI.GuiStyle> guiStyle = new ModeSetting<>(
         EncryptedString.of("GUI Style"), ClickGUI.GuiStyle.Eye_Bloob, ClickGUI.GuiStyle.class
      )
      .setDescription(EncryptedString.of("Eye Bloob: one large eye, settings open in its pupil. Eye Phone: a phone for a pupil, sections are apps. Eye Book: a book that turns its pages. Normal: the ring and the cards. Slide Down: every section at once, in columns"));

   public ClickGUI() {
      super(EncryptedString.of("Menu"), EncryptedString.of("The FlipperEngineV2 menu. Right Shift opens it"), 344, Category.CLIENT);
      this.addSettings(new Setting[]{showDescription, scrollSpeed, this.preventClose, guiStyle});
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

   public enum GuiStyle {
      Slide_Down,
      Normal,
      Eye_Bloob,
      Eye_Phone,
      Eye_Book
   }

   public static enum AnimationMode {
      Normal,
      Fast,
      Off;
   }
}
