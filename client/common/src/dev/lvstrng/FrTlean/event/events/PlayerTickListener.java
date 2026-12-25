package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.Event;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

public interface PlayerTickListener extends Listener {
   void onPlayerTick();

   public static class PlayerTickEvent extends Event<PlayerTickListener> {
      @Override
      public void fire(ArrayList<PlayerTickListener> listeners) {
         listeners.forEach(PlayerTickListener::onPlayerTick);
      }

      @Override
      public Class<PlayerTickListener> getListenerType() {
         return PlayerTickListener.class;
      }
   }
}
