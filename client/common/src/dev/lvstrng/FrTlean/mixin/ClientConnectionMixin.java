package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.PacketReceiveListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import net.minecraft.class_2535;
import net.minecraft.class_2547;
import net.minecraft.class_2596;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class ClientConnectionMixin {
   public static void onPacketReceive(class_2596 packet, class_2547 listener, CallbackInfo ci) {
      PacketReceiveListener.PacketReceiveEvent var3 = new PacketReceiveListener.PacketReceiveEvent(packet);
      EventManager.fire(var3);
      if (var3.isCancelled()) {
         ci.cancel();
      }
   }

   public static void onPacketSend(class_2535 packet, class_2596 ci, CallbackInfo var2) {
      PacketSendListener.PacketSendEvent var3 = new PacketSendListener.PacketSendEvent(ci);
      EventManager.fire(var3);
      if (var3.isCancelled()) {
         var2.cancel();
      }
   }
}
