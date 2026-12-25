package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.Event;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

public interface TickListener extends Listener {
   void onTick();

   public static class TickEvent extends Event<TickListener> {
      @Override
      public void fire(ArrayList<TickListener> listeners) {
         listeners.forEach(TickListener::onTick);
      }

      @Override
      public Class<TickListener> getListenerType() {
         return TickListener.class;
      }
   }
}
