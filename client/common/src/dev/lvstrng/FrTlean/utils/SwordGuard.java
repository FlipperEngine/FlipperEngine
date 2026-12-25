package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.module.setting.ModeSetting;

public final class SwordGuard {
   public static ModeSetting<SwordExclude> triggerExclude;
   public static ModeSetting<SwordExclude> aimExclude;

   private SwordGuard() {
   }

   public static boolean isExcludedTrigger(Object var0) {
      return isExcluded(var0, triggerExclude);
   }

   public static boolean isExcludedAim(Object var0) {
      return isExcluded(var0, aimExclude);
   }

   private static boolean isExcluded(Object var0, ModeSetting<SwordExclude> var1) {
      try {
         if (var0 != null && var1 != null) {
            SwordExclude var2 = (SwordExclude)var1.getMode();
            if (var2 != null && var2 != SwordExclude.NONE) {
               Object var3 = var0.getClass().getMethod("method_7909").invoke(var0);
               if (var3 == null) {
                  return false;
               } else {
                  String var4 = (String)var3.getClass().getMethod("method_7876").invoke(var3);
                  if (var4 == null) {
                     return false;
                  } else {
                     switch (var2) {
                        case WOODEN:
                           return "item.minecraft.wooden_sword".equals(var4);
                        case STONE:
                           return "item.minecraft.stone_sword".equals(var4);
                        case IRON:
                           return "item.minecraft.iron_sword".equals(var4);
                        case GOLDEN:
                           return "item.minecraft.golden_sword".equals(var4);
                        case DIAMOND:
                           return "item.minecraft.diamond_sword".equals(var4);
                        case NETHERITE:
                           return "item.minecraft.netherite_sword".equals(var4);
                        default:
                           return false;
                     }
                  }
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } catch (Throwable var5) {
         return false;
      }
   }
}
