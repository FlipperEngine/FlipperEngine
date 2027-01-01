package dev.lvstrng.FrTlean.module.modules.misc;

import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.gui.DiscordChatHud;
import dev.lvstrng.FrTlean.media.DiscordNotes;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import net.minecraft.class_332;

/** Direct messages from Discord on the screen, like the chat of a stream. It reads the notifications of this computer and needs no account, token or id. */
public final class DiscordChat extends Module implements HudListener, ButtonListener {
   private static DiscordChat instance;
   private final NumberSetting stays = new NumberSetting(EncryptedString.of("Stays For"), 0.0, 120.0, 30.0, 1.0)
      .setDescription(EncryptedString.of("Seconds a message is shown for. 0 = always. With the chat open you see the last ones again"));
   private final BooleanSetting ground = new BooleanSetting(EncryptedString.of("Background"), true)
      .setDescription(EncryptedString.of("A dark ground behind the messages"));
   private final DiscordChatHud hud = new DiscordChatHud();
   private final DiscordNotes notes = new DiscordNotes(this.hud::add);

   public DiscordChat() {
      super(
         EncryptedString.of("Discord Chat"),
         EncryptedString.of("Your direct messages from Discord, like a stream chat. Needs the notifications of Discord turned on, and no login. Press T to move it and change its size. Whoever sees your screen can read them"),
         -1, Category.MISC
      );
      this.addSettings(this.stays, this.ground, new ActionSetting(EncryptedString.of("Back to the first place"), this.hud::reset));
      instance = this;
   }

   @Override
   public void onEnable() {
      this.notes.start();
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(ButtonListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(ButtonListener.class, this);
      this.notes.stop();
      this.hud.clear();
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      this.hud.draw(event.context, this.stays.getValue(), this.ground.getValue(), this.notes.problem());
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      this.hud.press(event.button, event.action);
   }

   /** Drawn over the open chat: the frame to drag and the corner to pull. */
   public static void edit(class_332 context) {
      if (instance != null && instance.isEnabled()) {
         instance.hud.edit(context);
      }
   }
}
