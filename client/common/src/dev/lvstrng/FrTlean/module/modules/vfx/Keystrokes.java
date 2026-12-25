package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.gui.KeystrokesHud;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import net.minecraft.class_332;

/** A white keyboard and mouse on the screen that move with what you press. Open the chat to put them where you want them. */
public final class Keystrokes extends Module implements HudListener, ButtonListener {
   public static final ModeSetting<Keystrokes.Layout> layout = new ModeSetting<>(
      EncryptedString.of("Layout"), Keystrokes.Layout.Keyboard, Keystrokes.Layout.class
   );
   public static final BooleanSetting mouse = new BooleanSetting(EncryptedString.of("Mouse"), true)
      .setDescription(EncryptedString.of("The mouse with the clicks per second of both buttons"));
   public static final BooleanSetting last = new BooleanSetting(EncryptedString.of("Pressed Keys"), true)
      .setDescription(EncryptedString.of("Writes what you pressed last above the keyboard"));
   public static final NumberSetting glow = new NumberSetting(EncryptedString.of("Glow"), 0.0, 10.0, 6.0, 1.0)
      .setDescription(EncryptedString.of("The light around the keys"));
   private static Keystrokes instance;
   private final KeystrokesHud hud = new KeystrokesHud();

   public Keystrokes() {
      super(
         EncryptedString.of("Keystrokes"), EncryptedString.of("A glowing white keyboard and mouse on your screen. Press T to move them and change their size"), -1, Category.VFX
      );
      this.addSettings(layout, mouse, last, glow, new ActionSetting(EncryptedString.of("Back to the first places"), this.hud::reset));
      instance = this;
   }

   @Override
   public void onEnable() {
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(ButtonListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(ButtonListener.class, this);
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      this.hud.draw(event.context);
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      this.hud.press(event.button, event.action);
   }

   /** Drawn over the open chat: frames to drag, and corners to pull. */
   public static void edit(class_332 context) {
      if (instance != null && instance.isEnabled()) {
         instance.hud.edit(context);
      }
   }

   public enum Layout {
      Keyboard,
      Movement
   }
}
