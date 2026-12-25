package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.CancellableEvent;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

public interface ItemUseListener extends Listener {
   void onItemUse(ItemUseListener.ItemUseEvent var1);

   public static class ItemUseEvent extends CancellableEvent<ItemUseListener> {
      @Override
      public void fire(ArrayList<ItemUseListener> listeners) {
         listeners.forEach(e -> e.onItemUse(this));
      }

      @Override
      public Class<ItemUseListener> getListenerType() {
         return ItemUseListener.class;
      }
   }
}
