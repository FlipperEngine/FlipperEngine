package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.gui.SoundCard;
import dev.lvstrng.FrTlean.media.Media;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import net.minecraft.class_332;
import net.minecraft.class_408;
import net.minecraft.class_433;

/** Shows the song or the video that plays on this computer, and lets you stop it, start it and skip without leaving the game. */
public final class SoundHud extends Module implements HudListener, ButtonListener {
   public static final BooleanSetting colors = new BooleanSetting(EncryptedString.of("Colors from the cover"), true)
      .setDescription(EncryptedString.of("The card takes the colors of the song's or the video's picture"));
   public static final BooleanSetting hides = new BooleanSetting(EncryptedString.of("Hide when paused"), false)
      .setDescription(EncryptedString.of("Only shows the card while something plays"));
   private static SoundHud instance;
   private final KeybindSetting toggle = new KeybindSetting(EncryptedString.of("Play or pause"), -1, false)
      .setDescription(EncryptedString.of("Stops and starts what plays, while you are in the game"));
   private final KeybindSetting next = new KeybindSetting(EncryptedString.of("Next"), -1, false).setDescription(EncryptedString.of("Goes to the next song or video"));
   private final KeybindSetting previous = new KeybindSetting(EncryptedString.of("Previous"), -1, false)
      .setDescription(EncryptedString.of("Goes back to the song or video before"));
   private final SoundCard card = new SoundCard();

   public SoundHud() {
      super(
         EncryptedString.of("Sound HUD"),
         EncryptedString.of("The song or video that plays on your computer, with its picture. Press T or Esc to use its buttons, and T to move it and change its size"), -1, Category.VFX
      );
      this.addSettings(colors, hides, this.toggle, this.next, this.previous, new ActionSetting(EncryptedString.of("Back to the first place"), this.card::reset));
      instance = this;
   }

   @Override
   public void onEnable() {
      Media.start();
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(ButtonListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(ButtonListener.class, this);
      Media.stop();
      this.card.clear();
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      this.card.follow();
      if (FrTlean.mc.field_1755 == null || FrTlean.mc.field_1755 instanceof class_408) {
         this.card.draw(event.context);
      }
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (event.action != 1 || FrTlean.mc.field_1755 != null || event.button < 0) {
         return;
      }

      if (event.button == this.toggle.getKey()) {
         Media.order(Media.Order.TOGGLE, 0L);
      } else if (event.button == this.next.getKey()) {
         Media.order(Media.Order.NEXT, 0L);
      } else if (event.button == this.previous.getKey()) {
         Media.order(Media.Order.PREVIOUS, 0L);
      }
   }

   private static boolean on() {
      return instance != null && instance.isEnabled();
   }

   /** Whether the card took the click, so that nothing behind it gets it. */
   public static boolean takes(int button, int action) {
      return on() && instance.card.click(button, action == 1);
   }

   /** Over an open screen: the frame to drag in the chat, the card itself in the pause menu. */
   public static void over(class_332 context) {
      if (on()) {
         if (FrTlean.mc.field_1755 instanceof class_408) {
            instance.card.edit(context);
         } else if (FrTlean.mc.field_1755 instanceof class_433 && FrTlean.mc.field_1687 != null) {
            instance.card.draw(context);
         }
      }
   }
}
