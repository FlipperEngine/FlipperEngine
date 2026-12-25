package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.CancellableEvent;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

public interface BlockBreakingListener extends Listener {
   void onBlockBreaking(BlockBreakingListener.BlockBreakingEvent var1);

   public static class BlockBreakingEvent extends CancellableEvent<BlockBreakingListener> {
      @Override
      public void fire(ArrayList<BlockBreakingListener> listeners) {
         listeners.forEach(e -> e.onBlockBreaking(this));
      }

      @Override
      public Class<BlockBreakingListener> getListenerType() {
         return BlockBreakingListener.class;
      }
   }
}
