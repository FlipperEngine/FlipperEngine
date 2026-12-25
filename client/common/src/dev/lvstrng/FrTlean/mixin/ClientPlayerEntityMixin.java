package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.MovementPacketListener;
import dev.lvstrng.FrTlean.event.events.PlayerTickListener;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class ClientPlayerEntityMixin {
   public static void onSendMovementPackets(class_746 ci, CallbackInfo var1) {
      EventManager.fire(new MovementPacketListener.MovementPacketEvent());
   }

   public static void onPlayerTick(class_746 ci, CallbackInfo var1) {
      EventManager.fire(new PlayerTickListener.PlayerTickEvent());
   }
}
