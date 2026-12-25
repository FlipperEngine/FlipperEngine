package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.module.modules.misc.Lost;
import dev.lvstrng.FrTlean.utils.MathUtils;
import java.util.List;
import net.minecraft.class_340;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class DebugHudMixin {
   public static void onGetLeftText(class_340 cir, CallbackInfoReturnable var1) {
      Lost var2 = Lost.get();
      if (var2 != null && var2.isEnabled() && var2.isHidingCords()) {
         List<String> var3 = (List<String>)var1.getReturnValue();
         if (var3 != null) {
            var3.removeIf(
               string -> string != null
                  && (string.startsWith("XYZ") || string.startsWith("Block:") || string.startsWith("Chunk") || string.startsWith("Facing"))
            );
            var1.setReturnValue(var3);
         }
      }
   }

   public static void onGetRightText(class_340 cir, CallbackInfoReturnable var1) {
      Lost var2 = Lost.get();
      if (var2 != null && var2.isEnabled() && var2.isHidingPerfc()) {
         List<String> var3 = (List<String>)var1.getReturnValue();
         if (var3 != null) {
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

            var1.setReturnValue(var3);
         }
      }
   }
}
