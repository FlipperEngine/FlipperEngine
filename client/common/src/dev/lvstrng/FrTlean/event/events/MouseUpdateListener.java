package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.Event;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

public interface MouseUpdateListener extends Listener {
   void onMouseUpdate();

   public static class MouseUpdateEvent extends Event<MouseUpdateListener> {
      @Override
      public void fire(ArrayList<MouseUpdateListener> listeners) {
         listeners.forEach(MouseUpdateListener::onMouseUpdate);
      }

      @Override
      public Class<MouseUpdateListener> getListenerType() {
         return MouseUpdateListener.class;
      }
   }
}
