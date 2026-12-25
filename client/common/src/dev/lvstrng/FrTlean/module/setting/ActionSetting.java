package dev.lvstrng.FrTlean.module.setting;

public class ActionSetting extends ButtonSetting {
   private final Runnable action;
   public long pressedAt;

   public ActionSetting(CharSequence var1, Runnable var2) {
      super(var1);
      this.action = var2;
   }

   public void press() {
      this.pressedAt = System.currentTimeMillis();
      this.action.run();
   }
}
