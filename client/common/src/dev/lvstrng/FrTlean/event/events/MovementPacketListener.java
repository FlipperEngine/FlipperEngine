package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.Event;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

public interface MovementPacketListener extends Listener {
   void onSendMovementPackets();

   public static class MovementPacketEvent extends Event<MovementPacketListener> {
      @Override
      public void fire(ArrayList<MovementPacketListener> listeners) {
         listeners.forEach(MovementPacketListener::onSendMovementPackets);
      }

      @Override
      public Class<MovementPacketListener> getListenerType() {
         return MovementPacketListener.class;
      }
   }
}
