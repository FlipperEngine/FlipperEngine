package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import flipperv2.rt.Mc;
import net.minecraft.class_765;

/** No more darkness. The game looks up how bright a place is in a small picture; this one is plain white. */
public final class Fullbright extends Module {
   private static Fullbright instance;
   private long painted;

   public Fullbright() {
      super(EncryptedString.of("Fullbright"), EncryptedString.of("Everything is as bright as day, also in caves and at night"), -1, Category.VFX);
      instance = this;
   }

   /** Asked every frame before the game works out its light. @return whether it should not */
   public static boolean covers(class_765 light) {
      if (instance == null || !instance.isEnabled()) {
         return false;
      }

      long now = System.nanoTime();
      if (now - instance.painted > 50_000_000L) {
         // Painted again and again, in case another mod has painted over it.
         instance.painted = now;
         Mc.lightAll(light);
      }

      return true;
   }

   @Override
   public void onEnable() {
      this.painted = 0L;
      super.onEnable();
   }
}
