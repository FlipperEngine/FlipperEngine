package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.Event;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

/** Right after the game has handled a right click. */
public interface ItemUsedListener extends Listener {
   void onItemUsed();

   public static class ItemUsedEvent extends Event<ItemUsedListener> {
      @Override
      public void fire(ArrayList<ItemUsedListener> listeners) {
         listeners.forEach(ItemUsedListener::onItemUsed);
      }

      @Override
      public Class<ItemUsedListener> getListenerType() {
         return ItemUsedListener.class;
      }
   }
}
