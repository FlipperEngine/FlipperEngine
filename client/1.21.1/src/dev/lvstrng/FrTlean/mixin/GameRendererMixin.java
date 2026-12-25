package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import flipperv2.rt.Bridge;
import flipperv2.rt.Draw;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_4587;
import net.minecraft.class_757;

public class GameRendererMixin {
   private static final MethodHandle mh$b$0$field_18765 = Bridge.mh(
      GameRendererMixin.class,
      0,
      "net/minecraft/class_757",
      "field_18765",
      "Lnet/minecraft/class_4184;",
      "(Lnet/minecraft/class_757;)Lnet/minecraft/class_4184;"
   );
   private static final MethodHandle mh$b$1$method_3196 = Bridge.mh(
      GameRendererMixin.class,
      4,
      "net/minecraft/class_757",
      "method_3196",
      "(Lnet/minecraft/class_4184;FZ)D",
      "(Lnet/minecraft/class_757;Lnet/minecraft/class_4184;FZ)D"
   );

   /** The world is on the screen, hand and menus are not yet. */
   public static void onWorldRender() {
      class_757 renderer = FrTlean.mc.field_1773;
      float part = FrTlean.mc.method_60646().method_60637(true);
      double fov = b$1$method_3196(renderer, b$0$field_18765(renderer), part, true);
      class_4587 matrices = new class_4587();
      Draw.beginWorld(fov);
      EventManager.fire(new GameRenderListener.GameRenderEvent(matrices, part));
      Draw.endWorld();
   }

   private static net.minecraft.class_4184 b$0$field_18765(net.minecraft.class_757 a0) {
      try {
         return (net.minecraft.class_4184)mh$b$0$field_18765.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }

   private static double b$1$method_3196(net.minecraft.class_757 a0, net.minecraft.class_4184 a1, float a2, boolean a3) {
      try {
         return (double)mh$b$1$method_3196.invokeExact(a0, a1, a2, a3);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }
}
