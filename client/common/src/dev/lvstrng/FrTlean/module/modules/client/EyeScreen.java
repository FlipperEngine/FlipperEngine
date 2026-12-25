package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.gui.EyeView;
import dev.lvstrng.FrTlean.gui.ServerEye;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;

public final class EyeScreen extends Module implements TickListener {
   private static volatile boolean on;

   public EyeScreen() {
      super(
         EncryptedString.of("Eye Screen"),
         EncryptedString.of("The eye takes over the title screen, the server list and server loading: shut while you join, open when you are in"),
         -1,
         Category.CLIENT
      );
   }

   public static boolean on() {
      return on;
   }

   @Override
   public void onEnable() {
      on = true;
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      on = false;
      ServerEye.stop();
      super.onDisable();
   }

   @Override
   public void onTick() {
      EyeView.releaseIfIdle();
      if (!on && !EyeView.isLoaded()) {
         this.eventManager.remove(TickListener.class, this);
      }
   }
}
