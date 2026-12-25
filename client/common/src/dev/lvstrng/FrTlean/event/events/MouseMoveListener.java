package dev.lvstrng.FrTlean.event.events;

import dev.lvstrng.FrTlean.event.CancellableEvent;
import dev.lvstrng.FrTlean.event.Listener;
import java.util.ArrayList;

public interface MouseMoveListener extends Listener {
   void onMouseMove(MouseMoveListener.MouseMoveEvent var1);

   public static class MouseMoveEvent extends CancellableEvent<MouseMoveListener> {
      public long windowHandle;
      public double x;
      public double y;

      public MouseMoveEvent(long windowHandle, double x, double y) {
         this.windowHandle = windowHandle;
         this.x = x;
         this.y = y;
      }

      @Override
      public void fire(ArrayList<MouseMoveListener> listeners) {
         listeners.forEach(e -> e.onMouseMove(this));
      }

      @Override
      public Class<MouseMoveListener> getListenerType() {
         return MouseMoveListener.class;
      }
   }
}
