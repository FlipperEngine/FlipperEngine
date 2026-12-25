package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.PlayerShare;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.class_3883;
import net.minecraft.class_3887;
import net.minecraft.class_572;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_742;
import net.minecraft.class_922;
import net.minecraft.class_970;

public final class CosmeticsRender {
   private static final Set<Object> HAS_FEATURE = Collections.newSetFromMap(new WeakHashMap<>());
   private static final Map<Object, List<class_572<?>>> ARMOR_MODELS = new WeakHashMap<>();
   private static Field featuresField;
   private static boolean doll;
   private static boolean replaced;

   private CosmeticsRender() {
   }

   /** Whether the player that is being drawn at this moment is the doll. */
   public static boolean dollNow() {
      return doll;
   }

   public static void before(Object var0, Object var1) {
      doll = Doll.is(var1);
      if (var0 instanceof class_922 var2) {
         try {
            ensureFeature(var2);
            if ((var1 != FrTlean.mc.field_1724 || Cosmetic.character() == null) && PlayerShare.skinFor(var1) == null) {
               if (var1 == FrTlean.mc.field_1724 && Cosmetic.isOn(Cosmetic.Kind.KORBLOX)) {
                  setRightLegHidden(var2, true);
               }
            } else {
               setAllHidden(var2, true);
               replaced = true;
            }
         } catch (Throwable var4) {
         }
      }
   }

   public static void after(Object var0) {
      doll = false;
      replaced = false;
      if (var0 instanceof class_922 var1) {
         try {
            setRightLegHidden(var1, false);
            setAllHidden(var1, false);
         } catch (Throwable var3) {
         }
      }
   }

   /** The game has just chosen which layers of the skin are shown. Mods that raise the outer ones only ask for that, so it has to say no as well. */
   public static void shown(class_591<?> model) {
      if (replaced) {
         for (class_630 part : new class_630[]{model.field_3394, model.field_3484, model.field_3486, model.field_3482, model.field_3479, model.field_3483}) {
            part.field_3665 = false;
         }
      }
   }

   private static List<class_3887<?, ?>> features(class_922<?, ?> var0) throws Exception {
      if (featuresField == null) {
         Field var1 = class_922.class.getDeclaredField("field_4738");
         var1.setAccessible(true);
         featuresField = var1;
      }

      return (List<class_3887<?, ?>>)featuresField.get(var0);
   }

   private static void ensureFeature(class_922<?, ?> var0) throws Exception {
      if (!HAS_FEATURE.contains(var0)) {
         HAS_FEATURE.add(var0);
         List<class_3887<?, ?>> var1 = features(var0);
         var1.add(new CosmeticsFeature((class_3883<class_742, class_591<class_742>>)(Object)var0));
         ArrayList<class_572<?>> var2 = new ArrayList<>();

         for (Object var4 : var1) {
            if (var4 instanceof class_970) {
               for (Field var8 : class_970.class.getDeclaredFields()) {
                  if (class_572.class.isAssignableFrom(var8.getType())) {
                     var8.setAccessible(true);
                     if (var8.get(var4) instanceof class_572 var10) {
                        var2.add(var10);
                     }
                  }
               }
            }
         }

         ARMOR_MODELS.put(var0, var2);
      }
   }

   private static void setRightLegHidden(class_922<?, ?> var0, boolean var1) {
      if (var0.method_4038() instanceof class_591 var3) {
         hide(var3.field_3392, var1);
         hide(var3.field_3479, var1);
      }

      List<class_572<?>> var6 = ARMOR_MODELS.get(var0);
      if (var6 != null) {
         for (class_572 var5 : var6) {
            hide(var5.field_3392, var1);
         }
      }
   }

   private static void setAllHidden(class_922<?, ?> var0, boolean var1) {
      if (var0.method_4038() instanceof class_591 var3) {
         for (class_630 var7 : new class_630[]{
            var3.field_3398,
            var3.field_3394,
            var3.field_3391,
            var3.field_3401,
            var3.field_27433,
            var3.field_3392,
            var3.field_3397,
            var3.field_3484,
            var3.field_3486,
            var3.field_3482,
            var3.field_3479,
            var3.field_3483
         }) {
            hide(var7, var1);
         }
      }

      List<class_572<?>> var10 = ARMOR_MODELS.get(var0);
      if (var10 != null) {
         for (class_572 var12 : var10) {
            for (class_630 var9 : new class_630[]{
               var12.field_3398, var12.field_3394, var12.field_3391, var12.field_3401, var12.field_27433, var12.field_3392, var12.field_3397
            }) {
               hide(var9, var1);
            }
         }
      }
   }

   private static void hide(class_630 var0, boolean var1) {
      if (var0 != null) {
         var0.field_38456 = var1;
      }
   }
}
