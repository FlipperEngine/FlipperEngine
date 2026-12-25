package dev.lvstrng.FrTlean;

import dev.lvstrng.FrTlean.module.modules.client.ConfigShare;
import dev.lvstrng.FrTlean.module.modules.client.EyeScreen;
import dev.lvstrng.FrTlean.module.modules.client.FpsBoost;
import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.gui.ClickGui;
import dev.lvstrng.FrTlean.managers.FriendManager;
import dev.lvstrng.FrTlean.module.ModuleManager;
import dev.lvstrng.FrTlean.utils.rotation.RotatorManager;
import java.io.IOException;
import net.minecraft.class_310;
import net.minecraft.class_437;

public final class FrTlean {
   public RotatorManager rotatorManager;
   public ModuleManager moduleManager;
   public EventManager eventManager;
   public FriendManager friendManager;
   public static class_310 mc;
   public String version = " b1.3";
   public static boolean BETA;
   public static FrTlean INSTANCE;
   public boolean guiInitialized;
   public ClickGui clickGui;
   public class_437 previousScreen = null;

   public FrTlean() throws InterruptedException, IOException {
      INSTANCE = this;
      this.eventManager = new EventManager();
      this.moduleManager = new ModuleManager();
      this.clickGui = new ClickGui();
      this.rotatorManager = new RotatorManager();
      this.friendManager = new FriendManager();
      this.guiInitialized = false;
      mc = class_310.method_1551();
      // Nothing is kept between games: every start uses these defaults.
      ConfigShare.snapshotDefaults();
      this.moduleManager.getModule(EyeScreen.class).setEnabled(true);
      this.moduleManager.getModule(FpsBoost.class).setEnabled(true);
   }

   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   public FriendManager getFriendManager() {
      return this.friendManager;
   }

   public EventManager getEventManager() {
      return this.eventManager;
   }

   public ClickGui getClickGui() {
      return this.clickGui;
   }

   public String getVersion() {
      return this.version;
   }
}
