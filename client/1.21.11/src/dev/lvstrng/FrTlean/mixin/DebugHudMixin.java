package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.module.modules.misc.Lost;
import dev.lvstrng.FrTlean.utils.MathUtils;
import java.util.List;
import net.minecraft.class_332;
import net.minecraft.class_340;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class DebugHudMixin {
   public static void onLines(class_340 hud, class_332 context, List<String> var3, boolean left, CallbackInfo ci) {
      Lost lost = Lost.get();
      if (lost != null && lost.isEnabled()) {
         if (lost.isHidingCords()) {
            var3.removeIf(
               string -> string != null
                  && (string.startsWith("XYZ") || string.startsWith("Block:") || string.startsWith("Chunk") || string.startsWith("Facing"))
            );
         }

         if (lost.isHidingPerfc()) {
            for (int var4 = 0; var4 < var3.size(); var4++) {
               String var5 = (String)var3.get(var4);
               if (var5 != null && var5.indexOf(58) > 0) {
                  String var6 = var5.substring(0, var5.indexOf(58));
                  if (var6.equals("Mem")
                     || var6.equals("Allocated")
                     || var6.equals("Allocation rate")
                     || var6.equals("CPU")
                     || var6.equals("Display")
                     || var6.equals("Java")) {
                     var3.set(var4, var6 + ": " + MathUtils.randomInt(1, 999));
                  }
               }
            }
         }
      }
   }
}
