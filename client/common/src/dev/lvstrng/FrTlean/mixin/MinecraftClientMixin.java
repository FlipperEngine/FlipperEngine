package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.boost.Ground;
import dev.lvstrng.FrTlean.module.modules.client.FpsBoost;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.AttackListener;
import dev.lvstrng.FrTlean.event.events.BlockBreakingListener;
import dev.lvstrng.FrTlean.event.events.ItemUseListener;
import dev.lvstrng.FrTlean.event.events.ItemUsedListener;
import dev.lvstrng.FrTlean.event.events.ResolutionListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.utils.ClientKeyGuard;
import dev.lvstrng.FrTlean.utils.CtrlHold;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class MinecraftClientMixin {
   private static final MethodHandle mh$b$0$field_1687 = Bridge.mh(
      MinecraftClientMixin.class,
      0,
      "net/minecraft/class_310",
      "field_1687",
      "Lnet/minecraft/class_638;",
      "(Lnet/minecraft/class_310;)Lnet/minecraft/class_638;"
   );
   private static final MethodHandle mh$b$1$field_1704 = Bridge.mh(
      MinecraftClientMixin.class,
      0,
      "net/minecraft/class_310",
      "field_1704",
      "Lnet/minecraft/class_1041;",
      "(Lnet/minecraft/class_310;)Lnet/minecraft/class_1041;"
   );

   public static void onTick(class_310 ci, CallbackInfo var1) {
      ClientKeyGuard.tick();
      CtrlHold.update();
      SlotGuard.tick();
      if (b$0$field_1687(ci) == null) {
         Ground.clear();
      }
      if (b$0$field_1687(ci) != null) {
         TickListener.TickEvent var2 = new TickListener.TickEvent();
         EventManager.fire(var2);
      }
   }

   public static void onResolutionChanged(class_310 ci, CallbackInfo var1) {
      EventManager.fire(new ResolutionListener.ResolutionEvent(b$1$field_1704(ci)));
   }

   public static void onItemUse(class_310 ci, CallbackInfo var1) {
      ItemUseListener.ItemUseEvent var2 = new ItemUseListener.ItemUseEvent();
      EventManager.fire(var2);
      if (var2.isCancelled()) {
         var1.cancel();
      }

      if (MouseSimulation.isMouseButtonPressed(1)) {
         MouseSimulation.mouseButtons.put(1, false);
         var1.cancel();
      }
   }

   public static void afterItemUse() {
      EventManager.fire(new ItemUsedListener.ItemUsedEvent());
   }

   public static void onAttack(class_310 cir, CallbackInfoReturnable var1) {
      AttackListener.AttackEvent var2 = new AttackListener.AttackEvent();
      EventManager.fire(var2);
      if (var2.isCancelled()) {
         var1.setReturnValue(false);
      }

      if (MouseSimulation.isMouseButtonPressed(0)) {
         MouseSimulation.mouseButtons.put(0, false);
         var1.setReturnValue(false);
      }
   }

   public static void onBlockBreaking(class_310 breaking, boolean ci, CallbackInfo var2) {
      BlockBreakingListener.BlockBreakingEvent var3 = new BlockBreakingListener.BlockBreakingEvent();
      EventManager.fire(var3);
      if (var3.isCancelled()) {
         var2.cancel();
      }

      if (MouseSimulation.isMouseButtonPressed(0)) {
         MouseSimulation.mouseButtons.put(0, false);
         var2.cancel();
      }
   }

   public static void onClose(class_310 ci, CallbackInfo var1) {
      FpsBoost.onGameClose();
   }

   private static net.minecraft.class_638 b$0$field_1687(net.minecraft.class_310 a0) {
      try {
         return (net.minecraft.class_638)mh$b$0$field_1687.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }

   private static net.minecraft.class_1041 b$1$field_1704(net.minecraft.class_310 a0) {
      try {
         return (net.minecraft.class_1041)mh$b$1$field_1704.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }
}
