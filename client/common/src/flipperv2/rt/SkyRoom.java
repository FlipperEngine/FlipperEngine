package flipperv2.rt;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.boost.Shaders;
import dev.lvstrng.FrTlean.cosmetics.Lights;
import net.minecraft.class_1294;
import net.minecraft.class_1937;
import net.minecraft.class_4597.class_4598;
import net.minecraft.class_5636;
import net.minecraft.class_746;

/** When the client may paint over the game's sky. Under water, in lava, in the Nether and blinded there is none. */
final class SkyRoom {
   private static boolean broken;

   private SkyRoom() {
   }

   static boolean open() {
      class_746 me = FrTlean.mc.field_1724;
      return !broken
         && me != null
         && FrTlean.mc.field_1687 != null
         && FrTlean.mc.field_1687.method_27983() != class_1937.field_25180
         && FrTlean.mc.field_1773.method_19418().method_19334() == class_5636.field_27888
         && !me.method_6059(class_1294.field_5919)
         && !me.method_6059(class_1294.field_38092)
         && !Shaders.on();
   }

   static void draw(class_4598 own) {
      try {
         Lights.sky(own);
      } catch (Throwable error) {
         failed(error);
      }
   }

   static int haze() {
      try {
         return open() ? Lights.haze() : -1;
      } catch (Throwable error) {
         failed(error);
         return -1;
      }
   }

   /** Once is enough: a sky that cannot be drawn must never cost the player his game. */
   static void failed(Throwable error) {
      broken = true;
      // Silent: broken flag is set, no sky is drawn
   }
}
