package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.PlayerShare;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.class_1007;
import net.minecraft.class_10055;
import net.minecraft.class_1297;
import net.minecraft.class_3883;
import net.minecraft.class_3887;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_922;

public final class CosmeticsRender {
   private static final Set<Object> HAS_FEATURE = Collections.newSetFromMap(new WeakHashMap<>());
   private static Field layers;

   private CosmeticsRender() {
   }

   static class_1297 entity(class_10055 state) {
      return FrTlean.mc.field_1687 == null ? null : FrTlean.mc.field_1687.method_8469(state.field_53528);
   }

   public static boolean doll(class_10055 state) {
      return Doll.is(entity(state));
   }

   public static boolean hidden(class_10055 state) {
      return KillEffects.hide(entity(state));
   }

   @SuppressWarnings("unchecked")
   public static void addTo(class_1007<?> renderer) {
      if (!HAS_FEATURE.add(renderer)) {
         return;
      }

      try {
         if (layers == null) {
            layers = class_922.class.getDeclaredField("field_4738");
            layers.setAccessible(true);
         }

         ((List<class_3887<?, ?>>)layers.get(renderer)).add(new CosmeticsFeature((class_3883<class_10055, class_591>)(Object)renderer));
      } catch (ReflectiveOperationException e) {
         System.err.println("[FlipperEngineV2] Cosmetics are off: " + e);
      }
   }

   /**
    * The game draws queued player models after the whole frame is collected and poses the shared model right before each draw, so parts are hidden
    * at that moment. Armor uses the same model class and is covered too.
    */
   public static void posed(class_591 model, class_10055 state) {
      class_1297 player = entity(state);
      boolean own = player != null && player == FrTlean.mc.field_1724;
      boolean all = own && Cosmetic.character() != null || player != null && PlayerShare.skinFor(player) != null;
      boolean leg = all || own && Cosmetic.isOn(Cosmetic.Kind.KORBLOX);

      for (class_630 part : new class_630[]{
         model.field_3398, model.field_3394, model.field_3391, model.field_3401, model.field_27433, model.field_3397,
         model.field_3484, model.field_3486, model.field_3482, model.field_3483
      }) {
         part.field_38456 = all;
      }

      if (all) {
         // Mods that raise the outer layer of the skin only ask whether it is shown
         for (class_630 part : new class_630[]{model.field_3394, model.field_3484, model.field_3486, model.field_3482, model.field_3479, model.field_3483}) {
            part.field_3665 = false;
         }
      }

      model.field_3392.field_38456 = leg;
      model.field_3479.field_38456 = leg;
   }
}
