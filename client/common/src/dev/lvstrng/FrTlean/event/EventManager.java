package dev.lvstrng.FrTlean.event;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.utils.ClientKeyGuard;
import dev.lvstrng.FrTlean.utils.CtrlHold;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class EventManager {
   private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
   // Events fire many times per frame and from several threads, so a list is never changed once it is in here.
   private final Map<Class<?>, ArrayList<Entry>> entries = new ConcurrentHashMap<>();
   private final Map<Class<?>, ArrayList<Listener>> listeners = new ConcurrentHashMap<>();

   private record Entry(Listener listener, int priority) {
   }

   public static <L extends Listener, E extends Event<L>> void fire(E event) {
      FrTlean client = FrTlean.INSTANCE;
      EventManager manager = client == null ? null : client.getEventManager();
      if (manager != null) {
         manager.fireImpl(event);
      }
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private void fireImpl(Event event) {
      ArrayList<Listener> current = ClientKeyGuard.isDisabled() ? null : this.listeners.get(event.getListenerType());
      if (current != null) {
         if (CtrlHold.held()) {
            current = new ArrayList<>(current);
            current.removeIf(CtrlHold::covers);
         }

         try {
            event.fire(current);
         } catch (Throwable e) {
            StackTraceElement at = e.getStackTrace().length == 0 ? null : e.getStackTrace()[0];
            if (REPORTED.add(e.getClass().getName() + at)) {
               System.err.println("[FlipperEngineV2] Error in " + event.getListenerType().getSimpleName());
               e.printStackTrace();
            }
         }
      }
   }

   public <L extends Listener> void add(Class<L> type, L listener) {
      this.add(type, listener, 0);
   }

   public synchronized <L extends Listener> void add(Class<L> type, L listener, int priority) {
      ArrayList<Entry> next = new ArrayList<>(this.entries.getOrDefault(type, new ArrayList<>()));
      next.add(new Entry(listener, priority));
      next.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
      this.store(type, next);
   }

   public synchronized <L extends Listener> void remove(Class<L> type, L listener) {
      ArrayList<Entry> next = new ArrayList<>(this.entries.getOrDefault(type, new ArrayList<>()));
      if (next.removeIf(entry -> entry.listener().equals(listener))) {
         this.store(type, next);
      }
   }

   private void store(Class<?> type, ArrayList<Entry> next) {
      this.entries.put(type, next);
      if (next.isEmpty()) {
         this.listeners.remove(type);
         return;
      }

      ArrayList<Listener> sorted = new ArrayList<>(next.size());
      next.forEach(entry -> sorted.add(entry.listener()));
      this.listeners.put(type, sorted);
   }
}
