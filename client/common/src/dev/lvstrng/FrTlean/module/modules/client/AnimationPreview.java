package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;

/** Your own player holding on to the menu. */
public final class AnimationPreview extends Module {
   public static final ModeSetting<AnimationPreview.Pose> pose = new ModeSetting<>(
      EncryptedString.of("Animation"), AnimationPreview.Pose.Two_Hands, AnimationPreview.Pose.class
   );
   private static AnimationPreview instance;

   public AnimationPreview() {
      super(EncryptedString.of("Animation Preview"), EncryptedString.of("Your player hangs from the menu. Click on them to give them a push"), -1, Category.CLIENT);
      this.addSettings(pose);
      instance = this;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public enum Pose {
      Two_Hands,
      One_Hand,
      Swing,
      Upside_Down,
      Rope_Climb,
      Tangled
   }
}
